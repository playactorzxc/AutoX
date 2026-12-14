package com.stardust.autojs.engine.module;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Script;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.commonjs.module.ModuleScope;
import org.mozilla.javascript.commonjs.module.ModuleScript;
import org.mozilla.javascript.commonjs.module.ModuleScriptProvider;

import java.io.File;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

public class ScopeRequire extends BaseFunction {

    private final Scriptable nativeScope;
    private final ModuleScriptProvider moduleScriptProvider;
    private final Script preExec;
    private final Script postExec;
    private final boolean sandboxed;

    private Scriptable paths = null;

    private final Map<String, Object> moduleCache = new LinkedHashMap<>();
    private final Map<String, Object> loadingModules = new LinkedHashMap<>();

    private Object mainExports = null;
    private String mainModuleId = null;

    public ScopeRequire(Context cx, Scriptable nativeScope, ModuleScriptProvider moduleScriptProvider,
                        Script preExec, Script postExec, boolean sandboxed) {
        this.nativeScope = nativeScope;
        this.moduleScriptProvider = moduleScriptProvider;
        this.preExec = preExec;
        this.postExec = postExec;
        this.sandboxed = sandboxed;
        setPrototype(ScriptableObject.getFunctionPrototype(nativeScope));
        if (!sandboxed) {
            paths = cx.newArray(nativeScope, 0);
            defineReadOnlyProperty(this, "paths", paths);
        } else {
            paths = null;
        }
    }

    public ScopeRequire(Context cx, Scriptable nativeScope,
                        ModuleScriptProvider moduleScriptProvider) {
        this(cx, nativeScope, moduleScriptProvider, null, null, false);
    }

    private synchronized ModuleScript loadModule(Context cx, String require, ModuleScope currentModule) {
    URI uri = currentModule != null ? currentModule.getUri() : null;
    URI base = currentModule != null ? currentModule.getBase() : null;
    if (require.startsWith("./") || require.startsWith("../")) {
        URI resDir = uri;
        if (resDir == null) {
            if (mainModuleId == null) {
                return null;
            }
            resDir = URI.create(mainModuleId);
        }
        URI newUri = resDir.resolve(require);
        return getModule(cx, newUri.toString(), newUri, base);
    } else {
        return getModule(cx, require, null, null);
    }
}

    public Object requireMain(Context cx, String mainModuleId) {
        if (mainExports != null) {
            throw new IllegalStateException("Main module already set to " + this.mainModuleId);
        }

        ModuleScript moduleScript;
        try {
            moduleScript = moduleScriptProvider.getModuleScript(cx, mainModuleId, null, null, paths);
        } catch (RuntimeException x) {
            throw x;
        } catch (Exception x) {
            throw new RuntimeException(x);
        }
        if (moduleScript == null) {
            throw ScriptRuntime.throwError(cx, nativeScope,
                    "Module \"" + mainModuleId + "\" not found.");
        }

        mainExports = getExportedModuleInterface(cx, mainModuleId, moduleScript, true);
        this.mainModuleId = uriToId(moduleScript.getUri());
        return mainExports;
    }

    private String uriToId(URI uri) {
        return "file".equals(uri.getScheme()) ? uri.getPath() : uri.toString();
    }

    public void install(Scriptable scope) {
        ScriptableObject.putProperty(scope, "require", this);
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
        if (args == null || args.length == 0) {
            throw ScriptRuntime.throwError(cx, scope, "require() needs one argument");
        }
        String require = Context.toString(args[0]);
        ModuleScope moduleRef = thisObj instanceof ModuleScope ? (ModuleScope) thisObj : null;
        ModuleScript moduleScript = loadModule(cx, require, moduleRef);
        if (moduleScript == null) {
            throw ScriptRuntime.throwError(cx, scope,
                    "Can't resolve relative module ID \"" + require
                            + "\" when require() is used outside of a module");
        }
        String id = uriToId(moduleScript.getUri());
//        println("加载结束：$require, exports = ${e?.javaClass}")
        return getExportedModuleInterface(cx, id, moduleScript, false);
    }

    @Override
    public Scriptable construct(Context cx, Scriptable scope, Object[] args) {
        throw ScriptRuntime.throwError(cx, scope,
                "require() can not be invoked as a constructor");
    }

    private synchronized Object getExportedModuleInterface(Context cx, String id, ModuleScript moduleScript,
                                          boolean isMain) {
    // Check if the requested module is already completely loaded
    Object exports = moduleCache.get(id);
    if (exports == null) {
        exports = loadingModules.get(id);
    }
    if (exports != null) {
//            println("导出缓存：$id")
        if (isMain) {
            throw new IllegalStateException("Attempt to set main module after it was loaded");
        }
        return exports;
    }
    if (sandboxed && !moduleScript.isSandboxed()) {
        throw ScriptRuntime.throwError(cx, nativeScope,
                "Module \"" + id + "\" is not contained in sandbox.");
    }
    Scriptable pExports = cx.newObject(nativeScope);
    loadingModules.put(id, pExports);
    try {
        Object newExports = executeModuleScript(cx, id, pExports, moduleScript, isMain);
        moduleCache.put(id, newExports);
        return newExports;
    } catch (RuntimeException e) {
        throw e;
    } finally {
        loadingModules.remove(id);
    }
}

    private Object executeModuleScript(Context cx, String id, Scriptable exports,
                                       ModuleScript moduleScript, boolean isMain) {
        ScriptableObject moduleObject = (ScriptableObject) cx.newObject(nativeScope);
        URI uri = moduleScript.getUri();
        URI base = moduleScript.getBase();
        defineReadOnlyProperty(moduleObject, "id", id);
        if (!sandboxed) {
            defineReadOnlyProperty(moduleObject, "uri", uri.toString());
        }
        Scriptable executionScope = new ModuleScope(nativeScope, uri, base);
        executionScope.put("__filename", executionScope, new File(uri.getPath()).getPath());
        executionScope.put("__dirname", executionScope, new File(uri.getPath()).getParent());
        executionScope.put("exports", executionScope, exports);
        executionScope.put("module", executionScope, moduleObject);
        moduleObject.put("exports", moduleObject, exports);
        install(executionScope);
        if (isMain) {
            defineReadOnlyProperty(this, "main", moduleObject);
        }
        //创建新作用域
        Scriptable funScope = cx.newObject(executionScope);
        funScope.setParentScope(executionScope);

        executeOptionalScript(preExec, cx, funScope);
        moduleScript.getScript().exec(cx, funScope);
        executeOptionalScript(postExec, cx, funScope);
        return ScriptableObject.getProperty(moduleObject, "exports");
    }

    private synchronized ModuleScript getModule(Context cx, String id, URI uri, URI base) {
    try {
        ModuleScript moduleScript = moduleScriptProvider.getModuleScript(cx, id, uri, base, paths);
        if (moduleScript == null) {
            throw ScriptRuntime.throwError(cx, nativeScope, "Module \"" + id + "\" not found.");
        }
        return moduleScript;
    } catch (RuntimeException e) {
        throw e;
    } catch (Exception e) {
        throw Context.throwAsScriptRuntimeEx(e);
    }
}

    @Override
    public String getFunctionName() {
        return "require";
    }

    @Override
    public int getArity() {
        return 1;
    }

    @Override
    public int getLength() {
        return 1;
    }

    public String getMainModuleId() {
        return mainModuleId;
    }

    public void setMainModuleId(String mainModuleId) {
        this.mainModuleId = mainModuleId;
    }

    private static void executeOptionalScript(Script script, Context cx, Scriptable executionScope) {
        if (script != null) {
            script.exec(cx, executionScope);
        }
    }

    private static void defineReadOnlyProperty(ScriptableObject obj, String name, Object value) {
        ScriptableObject.putProperty(obj, name, value);
        obj.setAttributes(name, ScriptableObject.READONLY | ScriptableObject.PERMANENT);
    }
}

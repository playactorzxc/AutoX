package com.stardust.autojs.engine;

import android.util.Log;
import android.view.View;

import com.stardust.autojs.core.ui.ViewExtras;
import com.stardust.autojs.engine.module.AssetAndUrlModuleSourceProvider;
import com.stardust.autojs.engine.module.ScopeRequire;
import com.stardust.autojs.execution.ExecutionConfig;
import com.stardust.autojs.project.ScriptConfig;
import com.stardust.autojs.rhino.AndroidContextFactory;
import com.stardust.autojs.rhino.AutoJsContext;
import com.stardust.autojs.rhino.RhinoAndroidHelper;
import com.stardust.autojs.rhino.TopLevelScope;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.script.JavaScriptSource;
import com.stardust.pio.UncheckedIOException;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.Script;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.commonjs.module.provider.SoftCachingModuleScriptProvider;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.Arrays;

/**
 * Created by Stardust on 2017/4/2.
 */
public class RhinoJavaScriptEngine extends JavaScriptEngine {

    public static final String SOURCE_NAME_INIT = "<init>";

    private static final String LOG_TAG = "RhinoJavaScriptEngine";

    private final android.content.Context mAndroidContext;

    private final WrapFactory wrapFactory = new WrapFactory();

    private final Context context;

    private final TopLevelScope mScriptable;

    private Thread thread;

    private Script initScript;

    public RhinoJavaScriptEngine(android.content.Context mAndroidContext) {
        this.mAndroidContext = mAndroidContext;
        this.context = enterContext();
        this.mScriptable = createScope(this.context);
    }

    public Context getContext() {
        return context;
    }

    public Scriptable getScriptable() {
        return mScriptable;
    }

    public Thread getThread() {
        return thread;
    }

    private void setThread(Thread thread) {
        this.thread = thread;
    }

    private synchronized Script getInitScript() {
        if (initScript == null) {
            try (InputStream is = mAndroidContext.getAssets().open("init.js");
                 InputStreamReader reader = new InputStreamReader(is)) {
                initScript = context.compileReader(reader, SOURCE_NAME_INIT, 1, null);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return initScript;
    }

    @Override
    public void put(String name, Object value) {
        ScriptableObject.putProperty(mScriptable, name, Context.javaToJS(value, mScriptable));
    }

    @Override
    public void setRuntime(ScriptRuntime runtime) {
        super.setRuntime(runtime);
        runtime.bridges.setup(this);
        runtime.setTopLevelScope(mScriptable);
    }

    @Override
    public Object doExecution(JavaScriptSource source) {
        Reader reader = source.getNonNullScriptReader();
        try {
            Script script = context.compileReader(reader, source.toString(), 1, null);
            return hasFeature(ScriptConfig.FEATURE_CONTINUATION)
                    ? context.executeScriptWithContinuations(script, mScriptable)
                    : script.exec(context, mScriptable);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public boolean hasFeature(String feature) {
        Object tag = getTag(ExecutionConfig.getTag());
        ExecutionConfig config = tag instanceof ExecutionConfig ? (ExecutionConfig) tag : null;
        return config != null && config.getScriptConfig().hasFeature(feature);
    }

    @Override
    public void forceStop() {
        Log.d(LOG_TAG, "forceStop: interrupt Thread: " + thread);
        thread.interrupt();
    }

    @Override
    public synchronized void destroy() {
        super.destroy();
        Log.d(LOG_TAG, "on destroy");
        Context.exit();
    }

    @Override
    public void init() {
        setThread(Thread.currentThread());
        ScriptableObject.putProperty(mScriptable, "__engine__", this);
        initRequireBuilder(context, mScriptable);
        try {
            context.executeScriptWithContinuations(getInitScript(), mScriptable);
        } catch (IllegalArgumentException e) {
            if ("Script argument was not a script or was not created by interpreted mode "
                    .equals(e.getMessage())) {
                getInitScript().exec(context, mScriptable);
            } else {
                throw e;
            }
        }
    }

    private void initRequireBuilder(Context context, Scriptable scope) {
        AssetAndUrlModuleSourceProvider provider = new AssetAndUrlModuleSourceProvider(
                mAndroidContext,
                Arrays.asList(
                        AssetAndUrlModuleSourceProvider.getMODULE_DIR(),
                        AssetAndUrlModuleSourceProvider.getNPM_MODULE_DIR()
                )
        );
        ScopeRequire require = new ScopeRequire(
                context, scope, new SoftCachingModuleScriptProvider(provider),
                null, null, false
        );
        require.install(scope);
    }

    private TopLevelScope createScope(Context context) {
        TopLevelScope topLevelScope = new TopLevelScope();
        topLevelScope.initStandardObjects(context, false);
        return topLevelScope;
    }

    public Context enterContext() {
        Context context = new RhinoAndroidHelper(mAndroidContext).enterContext();
        setupContext(context);
        return context;
    }

    public void setupContext(Context context) {
        context.setWrapFactory(wrapFactory);
        if (context instanceof AutoJsContext) {
            ((AutoJsContext) context).setRhinoJavaScriptEngine(this);
        }
    }

    private class WrapFactory extends AndroidContextFactory.WrapFactory {

        @Override
        public Scriptable wrapAsJavaObject(Context cx, Scriptable scope, Object javaObject,
                                             Class<?> staticType) {
            //Log.d(LOG_TAG, "wrapAsJavaObject: java = " + javaObject + ", result = " + result + ", scope = " + scope);
            if (javaObject instanceof View) {
                return ViewExtras.getNativeView(scope, (View) javaObject, staticType, getRuntime());
            }
            return super.wrapAsJavaObject(cx, scope, javaObject, staticType);
        }
    }
}

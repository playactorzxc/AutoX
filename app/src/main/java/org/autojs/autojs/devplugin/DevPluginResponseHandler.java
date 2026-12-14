package org.autojs.autojs.devplugin;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.engine.ScriptEngine;
import com.stardust.autojs.execution.ScriptExecution;
import com.stardust.autojs.project.ProjectLauncher;
import com.stardust.autojs.script.StringScriptSource;
import com.stardust.io.Zip;
import com.stardust.pio.PFiles;
import com.stardust.util.MD5;

import org.autojs.autojs.Pref;
import org.autojs.autojs.autojs.AutoJs;
import org.autojs.autojs.model.script.Scripts;
import org.autojs.autoxjs.R;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.CoroutineStart;
import kotlinx.coroutines.Dispatchers;
import kotlin.Unit;

/**
 * Created by Stardust on 2017/5/11.
 *
 * <p>由 Kotlin {@code class DevPluginResponseHandler(private val cacheDir: File) : Handler} 转换而来。</p>
 */
public class DevPluginResponseHandler implements Handler {

    public static final String TAG = DevPluginResponseHandler.class.getSimpleName();

    /**
     * 保留 Kotlin {@code companion object} 结构，成员以 static 暴露。
     */
    public static final class Companion {

        private Companion() {
        }

        public static final String TAG = DevPluginResponseHandler.TAG;
    }

    public static final Companion Companion = new Companion();

    private final File cacheDir;

    private final Router router;

    private final Map<String, ScriptExecution> mScriptExecutions = new HashMap<>();

    public DevPluginResponseHandler(final File cacheDir) {
        this.cacheDir = cacheDir;
        this.router = new Router.RootRouter("type")
                .handler("command", new Router("command")
                        .handler("run", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                String script = data.get("script").getAsString();
                                String name = nameOrEmpty(data);
                                String id = data.get("id").getAsString();
                                runScript(id, name, script);
                                return true;
                            }
                        })
                        .handler("stop", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                String id = data.get("id").getAsString();
                                stopScript(id);
                                return true;
                            }
                        })
                        .handler("save", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                String script = data.get("script").getAsString();
                                String name = nameOrEmpty(data);
                                saveScript(name, script);
                                return true;
                            }
                        })
                        .handler("rerun", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                String id = data.get("id").getAsString();
                                String script = data.get("script").getAsString();
                                String name = nameOrEmpty(data);
                                try {
                                    stopScript(id);
                                } catch (Exception e) {
                                    // ignore
                                }
                                runScript(id, name, script);
                                return true;
                            }
                        })
                        .handler("stopAll", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                AutoJs.getInstance().getScriptEngineService().stopAllAndToast();
                                return true;
                            }
                        }))
                .handler("bytes_command", new Router("command")
                        .handler("run_project", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                launchProject(data.get("dir").getAsString());
                                return true;
                            }
                        })
                        .handler("save_project", new Handler() {
                            @Override
                            public boolean handle(JsonObject data) {
                                saveProject(data.get("name").getAsString(), data.get("dir").getAsString());
                                return true;
                            }
                        }));

        // 等价于 Kotlin 类体末尾的 init 块（位于属性初始化之后执行）
        if (cacheDir.exists()) {
            if (cacheDir.isDirectory()) {
                PFiles.deleteFilesOfDir(cacheDir);
            } else {
                cacheDir.delete();
                cacheDir.mkdirs();
            }
        }
    }

    @Override
    public boolean handle(JsonObject data) {
        return router.handle(data);
    }

    /**
     * 等价于 Kotlin {@code suspend fun handleBytes1(data: JsonObject, bytes: Bytes): File
     * = withContext(Dispatchers.IO) { ... }}。
     *
     * <p>按转换规约 §3-A / §6（{@code withContext(Dispatchers.IO)} → 同步执行）改为阻塞实现，
     * 调用点位于 WebSocket 读循环线程上。</p>
     */
    public File handleBytes1(JsonObject data, Bytes bytes) {
        String id = data.getAsJsonObject("data").get("id").getAsString();
        String projectDir = MD5.md5(id);
        File dir = new File(cacheDir, projectDir);
        Zip.unzip(new ByteArrayInputStream(bytes.getBytes()), dir);
        return dir;
    }

    private void runScript(String viewId, String name, String script) {
        String name1 = name.isEmpty() ? "[" + viewId + "]" : PFiles.getNameWithoutExtension(name);
        mScriptExecutions.put(viewId, Scripts.INSTANCE.run(new StringScriptSource("[remote]" + name1, script)));
    }

    private void launchProject(String dir) {
        try {
            new ProjectLauncher(dir).launch(AutoJs.getInstance().getScriptEngineService());
        } catch (Exception e) {
            e.printStackTrace();
            GlobalAppContext.toast(R.string.text_invalid_project);
        }
    }

    private void stopScript(String viewId) {
        ScriptExecution execution = mScriptExecutions.get(viewId);
        if (execution != null) {
            ScriptEngine engine = execution.getEngine();
            if (engine != null) {
                engine.forceStop();
            }
        }
        mScriptExecutions.remove(viewId);
    }

    private String getName(JsonObject data) {
        JsonElement element = data.get("name");
        if (element instanceof JsonNull) {
            return null;
        }
        return element.getAsString();
    }

    /**
     * 等价于 Kotlin {@code getName(data) ?: ""}。
     */
    private String nameOrEmpty(JsonObject data) {
        String name = getName(data);
        return name != null ? name : "";
    }

    private void saveScript(String name, String script) {
        String name1 = name.isEmpty() ? "untitled" : PFiles.getName(name);
        //PFiles.getNameWithoutExtension(name);
//        if (!name1.endsWith(".js")) {
//            name = name + ".js";
//        }
        File file = new File(Pref.getScriptDirPath(), name1);
        PFiles.ensureDir(file.getPath());
        PFiles.write(file, script);
        GlobalAppContext.toast(R.string.text_script_save_successfully);
    }

    private void saveProject(String name, String dir) {
        String name1 = name.isEmpty() ? "untitled" : PFiles.getNameWithoutExtension(name);
        final File toDir = new File(Pref.getScriptDirPath(), name1);
        final File fromDir = new File(dir);
        // 等价于 Kotlin: CoroutineScope(Dispatchers.IO).launch { flow { copyDir(...); emit(...) } ... }
        CoroutineScope scope = CoroutineScopeKt.CoroutineScope(Dispatchers.getIO());
        BuildersKt.launch(scope, Dispatchers.getIO(), CoroutineStart.DEFAULT, (coroutineScope, cont) -> {
            try {
                copyDir(fromDir, toDir);
                GlobalAppContext.toast(R.string.text_project_save_success, toDir.getPath());
            } catch (Exception e) {
                GlobalAppContext.toast(R.string.text_project_save_error, e.getMessage());
            }
            return Unit.INSTANCE;
        });
    }

    private void copyDir(File fromDir, File toDir) throws IOException {
        toDir.mkdirs();
        File[] files = fromDir.listFiles();
        if (files == null || files.length == 0) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                copyDir(file, new File(toDir, file.getName()));
            } else {
                FileOutputStream fos = new FileOutputStream(new File(toDir, file.getName()));
                PFiles.write(new FileInputStream(file), fos, true);
            }
        }
    }
}

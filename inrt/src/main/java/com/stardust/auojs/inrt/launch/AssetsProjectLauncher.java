package com.stardust.auojs.inrt.launch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import com.stardust.auojs.inrt.LogActivity;
import com.stardust.auojs.inrt.Pref;
import com.stardust.auojs.inrt.autojs.AutoJs;
import com.stardust.autojs.engine.encryption.ScriptEncryption;
import com.stardust.autojs.execution.ExecutionConfig;
import com.stardust.autojs.execution.ScriptExecution;
import com.stardust.autojs.project.ProjectConfig;
import com.stardust.autojs.project.ScriptConfig;
import com.stardust.autojs.script.JavaScriptFileSource;
import com.stardust.autojs.script.JavaScriptSource;
import com.stardust.pio.PFiles;
import com.stardust.pio.UncheckedIOException;
import com.stardust.util.MD5;

import org.autojs.autoxjs.inrt.BuildConfig;

import java.io.File;
import java.io.IOException;

/**
 * Created by Stardust on 2018/1/24.
 * <p>
 * 由 Kotlin {@code open class AssetsProjectLauncher(assetsProjectDir: String, context: Context)} 转换而来。
 * 密钥推导（{@link #initKey}）与工程准备（{@link #prepare}）逻辑与原 Kotlin 逐行一致。
 */
public class AssetsProjectLauncher {

    private final String assetsProjectDir;
    private final Context context;

    private final String mProjectDir;
    private final ProjectConfig mProjectConfig;
    private final File mMainScriptFile;
    private final Handler mHandler;
    private ScriptExecution mScriptExecution;

    public AssetsProjectLauncher(String assetsProjectDir, Context context) {
        this.assetsProjectDir = assetsProjectDir;
        this.context = context;
        this.mProjectDir = new File(context.getFilesDir(), "project/").getPath();
        this.mProjectConfig = ProjectConfig.fromAssets(context, ProjectConfig.configFileOfDir(assetsProjectDir));
        this.mMainScriptFile = new File(mProjectDir, mProjectConfig.getMainScript());
        this.mHandler = new Handler(Looper.getMainLooper());
        // 原 Kotlin init { } 块
        prepare();
    }

    public void launch(Activity activity) {
        if (Pref.istHideLogs()) {
            Log.d(TAG, "launch: Launch Activity: Hide Logs");
            //隐藏日志---直接运行
            runScript(activity);
            return;
        }
        //不隐藏日志，
        Log.d(TAG, "launch: Launch Activity: Show Logs");
        if (!(activity instanceof LogActivity)) {
            //且当前不是日志
            mHandler.post(() -> {
                activity.startActivity(new Intent(context, LogActivity.class)
                        .putExtra(LogActivity.EXTRA_LAUNCH_SCRIPT, true));
                activity.finish();
            });
        } else {
            runScript(null);
        }
    }

    public void stop() {
        // 原 Kotlin: if (mScriptExecution?.engine?.isDestroyed != true) { mScriptExecution?.engine?.forceStop() }
        boolean needsStop = mScriptExecution == null
                || mScriptExecution.getEngine() == null
                || !mScriptExecution.getEngine().isDestroyed();
        if (needsStop && mScriptExecution != null && mScriptExecution.getEngine() != null) {
            mScriptExecution.getEngine().forceStop();
        }
    }

    private void runScript(Activity activity) {
        if (mScriptExecution != null && mScriptExecution.getEngine() != null
                && !mScriptExecution.getEngine().isDestroyed()) {
            stop();
        }
        try {
            JavaScriptFileSource source = new JavaScriptFileSource("main", mMainScriptFile);
            // 原 Kotlin: ExecutionConfig(workingDirectory = mProjectDir)，其余参数取默认值
            ExecutionConfig config = new ExecutionConfig(mProjectDir, new String[0], 0, 0L, 0L, 1,
                    new ScriptConfig());
            if ((source.getExecutionMode() & JavaScriptSource.EXECUTION_MODE_UI) != 0) {
                config.setIntentFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_TASK_ON_HOME);
            } else if (activity != null) {
                activity.finish();
            }
            mScriptExecution = AutoJs.getInstance().getScriptEngineService().execute(source, config);
        } catch (Exception e) {
            AutoJs.getInstance().getGlobalConsole().error(e);
        }
    }

    private void prepare() {
        String projectConfigPath = PFiles.join(mProjectDir, ProjectConfig.CONFIG_FILE_NAME);
        ProjectConfig projectConfig = ProjectConfig.fromProject(new File(projectConfigPath));
        if (!BuildConfig.DEBUG && projectConfig != null
                && TextUtils.equals(projectConfig.getBuildInfo().getBuildId(),
                mProjectConfig.getBuildInfo().getBuildId())) {
            initKey(projectConfig);
            return;
        }
        initKey(mProjectConfig);
        PFiles.deleteRecursively(new File(mProjectDir));
        try {
            PFiles.copyAssetDir(context.getAssets(), assetsProjectDir, mProjectDir, null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void initKey(ProjectConfig projectConfig) {
        String key = MD5.md5(projectConfig.getPackageName()
                + projectConfig.getVersionName()
                + projectConfig.getMainScript());
        String vec = MD5.md5(projectConfig.getBuildInfo().getBuildId()
                + projectConfig.getName()).substring(0, 16);
        ScriptEncryption.INSTANCE.setMKey(key);
        ScriptEncryption.INSTANCE.setMInitVector(vec);
    }

    public static final String TAG = AssetsProjectLauncher.class.getSimpleName();
}

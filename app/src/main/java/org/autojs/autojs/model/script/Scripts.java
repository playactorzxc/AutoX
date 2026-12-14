package org.autojs.autojs.model.script;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.execution.ExecutionConfig;
import com.stardust.autojs.execution.ScriptExecution;
import com.stardust.autojs.execution.SimpleScriptExecutionListener;
import com.stardust.autojs.project.ScriptConfig;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;
import com.stardust.autojs.script.ScriptSource;
import com.stardust.util.IntentUtil;

import org.autojs.autojs.Pref;
import org.autojs.autojs.autojs.AutoJs;
import org.autojs.autojs.external.ScriptIntents;
import org.autojs.autojs.external.fileprovider.AppFileProvider;
import org.autojs.autojs.external.shortcut.Shortcut;
import org.autojs.autojs.external.shortcut.ShortcutActivity;
import org.autojs.autojs.ui.edit.EditActivity;
import org.autojs.autoxjs.R;
import org.mozilla.javascript.RhinoException;

import java.io.File;
import java.io.FileFilter;

/**
 * Created by Stardust on 2017/5/3.
 */
public final class Scripts {

    public static final String ACTION_ON_EXECUTION_FINISHED = "ACTION_ON_EXECUTION_FINISHED";
    public static final String EXTRA_EXCEPTION_MESSAGE = "message";
    public static final String EXTRA_EXCEPTION_LINE_NUMBER = "lineNumber";
    public static final String EXTRA_EXCEPTION_COLUMN_NUMBER = "columnNumber";

    public static final Scripts INSTANCE = new Scripts();

    private final FileFilter FILE_FILTER = new FileFilter() {
        @Override
        public boolean accept(File file) {
            return file.isDirectory() || file.getName().endsWith(".js")
                    || file.getName().endsWith(".auto");
        }
    };

    private final SimpleScriptExecutionListener BROADCAST_SENDER_SCRIPT_EXECUTION_LISTENER =
            new SimpleScriptExecutionListener() {

                @Override
                public void onSuccess(ScriptExecution execution, Object result) {
                    GlobalAppContext.get().sendBroadcast(new Intent(ACTION_ON_EXECUTION_FINISHED));
                }

                @Override
                public void onException(ScriptExecution execution, Throwable e) {
                    RhinoException rhinoException = getRhinoException(e);
                    int line = -1;
                    int col = 0;
                    if (rhinoException != null) {
                        line = rhinoException.lineNumber();
                        col = rhinoException.columnNumber();
                    }
                    if (ScriptInterruptedException.causedByInterrupted(e)) {
                        GlobalAppContext.get().sendBroadcast(
                                new Intent(ACTION_ON_EXECUTION_FINISHED)
                                        .putExtra(EXTRA_EXCEPTION_LINE_NUMBER, line)
                                        .putExtra(EXTRA_EXCEPTION_COLUMN_NUMBER, col)
                        );
                    } else {
                        GlobalAppContext.get().sendBroadcast(
                                new Intent(ACTION_ON_EXECUTION_FINISHED)
                                        .putExtra(EXTRA_EXCEPTION_MESSAGE, e.getMessage())
                                        .putExtra(EXTRA_EXCEPTION_LINE_NUMBER, line)
                                        .putExtra(EXTRA_EXCEPTION_COLUMN_NUMBER, col)
                        );
                    }
                }

            };

    private Scripts() {
    }

    public FileFilter getFILE_FILTER() {
        return FILE_FILTER;
    }

    public void openByOtherApps(Uri uri) {
        IntentUtil.viewFile(GlobalAppContext.get(), uri, "text/plain", AppFileProvider.AUTHORITY);
    }

    public void openByOtherApps(File file) {
        openByOtherApps(Uri.fromFile(file));
    }

    public void createShortcut(ScriptFile scriptFile) {
        new Shortcut(GlobalAppContext.get()).name(scriptFile.getSimplifiedName())
                .targetClass(ShortcutActivity.class)
                .iconRes(R.drawable.ic_node_js_black)
                .extras(new Intent().putExtra(ScriptIntents.EXTRA_KEY_PATH, scriptFile.getPath()))
                .send();
    }

    public void edit(Context context, ScriptFile file) {
        EditActivity.editFile(context, file.getSimplifiedName(), file.getPath(), false);
    }

    public void edit(Context context, String path) {
        edit(context, new ScriptFile(path));
    }

    public ScriptExecution run(ScriptFile file) {
        try {
            return AutoJs.getInstance().getScriptEngineService().execute(
                    file.toSource(),
                    newExecutionConfig(file.getParent(), 0L, 0L, 1)
            );
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(GlobalAppContext.get(), e.getMessage(), Toast.LENGTH_LONG).show();
            return null;
        }

    }

    public ScriptExecution run(ScriptSource source) {
        try {
            return AutoJs.getInstance().getScriptEngineService().execute(
                    source,
                    newExecutionConfig(Pref.getScriptDirPath(), 0L, 0L, 1)
            );
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(GlobalAppContext.get(), e.getMessage(), Toast.LENGTH_LONG).show();
            return null;
        }

    }

    public ScriptExecution runWithBroadcastSender(File file) {
        return AutoJs.getInstance().getScriptEngineService().execute(
                new ScriptFile(file).toSource(), BROADCAST_SENDER_SCRIPT_EXECUTION_LISTENER,
                newExecutionConfig(file.getParent(), 0L, 0L, 1)
        );
    }

    public ScriptExecution runRepeatedly(
            ScriptFile scriptFile,
            int loopTimes,
            long delay,
            long interval
    ) {
        ScriptSource source = scriptFile.toSource();
        String directoryPath = scriptFile.getParent();
        return AutoJs.getInstance().getScriptEngineService().execute(
                source, newExecutionConfig(directoryPath, delay, interval, loopTimes)
        );
    }

    /**
     * 等价于 Kotlin 的具名参数调用 {@code ExecutionConfig(workingDirectory = ..., delay = ...,
     * loopTimes = ..., interval = ...)}。
     */
    private static ExecutionConfig newExecutionConfig(
            String workingDirectory,
            long delay,
            long interval,
            int loopTimes
    ) {
        return new ExecutionConfig(workingDirectory, new String[0], 0, delay, interval, loopTimes,
                new ScriptConfig());
    }

    @Nullable
    public RhinoException getRhinoException(Throwable throwable) {
        Throwable e = throwable;
        while (e != null) {
            if (e instanceof RhinoException) {
                return (RhinoException) e;
            }
            e = e.getCause();
        }
        return null;
    }

    public void send(ScriptFile file) {
        Context context = GlobalAppContext.get();
        context.startActivity(
                Intent.createChooser(
                        new Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(
                                        Intent.EXTRA_STREAM,
                                        IntentUtil.getUriOfFile(context, file.getPath(), AppFileProvider.AUTHORITY)
                                ),
                        GlobalAppContext.getString(R.string.text_send)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        );

    }
}

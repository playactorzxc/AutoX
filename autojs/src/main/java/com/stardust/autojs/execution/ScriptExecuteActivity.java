package com.stardust.autojs.execution;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.stardust.autojs.ScriptEngineService;
import com.stardust.autojs.core.eventloop.EventEmitter;
import com.stardust.autojs.core.eventloop.SimpleEvent;
import com.stardust.autojs.engine.JavaScriptEngine;
import com.stardust.autojs.engine.LoopBasedJavaScriptEngine;
import com.stardust.autojs.engine.LoopBasedJavaScriptEngine.ExecuteCallback;
import com.stardust.autojs.engine.ScriptEngine;
import com.stardust.autojs.engine.ScriptEngineManager;
import com.stardust.autojs.execution.ScriptExecution.AbstractScriptExecution;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.script.ScriptSource;

import org.mozilla.javascript.ContinuationPending;

/**
 * Created by Stardust on 2017/2/5.
 */
public class ScriptExecuteActivity extends AppCompatActivity {

    private static final String LOG_TAG = "ScriptExecuteActivity";
    private static final String EXTRA_EXECUTION_ID =
            ScriptExecuteActivity.class.getName() + ".execution_id";

    private Object mResult = null;
    private ScriptEngine<?> mScriptEngine;
    private ScriptExecutionListener mExecutionListener = null;
    private ScriptSource mScriptSource = null;
    private ActivityScriptExecution mScriptExecution;
    private ScriptRuntime mRuntime;
    private EventEmitter eventEmitter;

    // FIXME: 2018/3/16 如果Activity被回收则得不到改进
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int executionId = getIntent().getIntExtra(EXTRA_EXECUTION_ID, ScriptExecution.NO_ID);
        if (executionId == ScriptExecution.NO_ID) {
            super.finish();
            return;
        }
        ScriptExecution execution = ScriptEngineService.getInstance() != null
                ? ScriptEngineService.getInstance().getScriptExecution(executionId) : null;
        if (execution == null || !(execution instanceof ActivityScriptExecution)) {
            Toast.makeText(this, "脚本环境异常", Toast.LENGTH_SHORT).show();
            super.finish();
            return;
        }
        mScriptExecution = (ActivityScriptExecution) execution;
        mScriptSource = mScriptExecution.getSource();
        mScriptEngine = mScriptExecution.createEngine(this);
        mExecutionListener = mScriptExecution.getListener();
        mRuntime = ((JavaScriptEngine) mScriptEngine).getRuntime();
        eventEmitter = new EventEmitter(mRuntime.bridges);
        runScript();
        emit("create", savedInstanceState);
    }

    private void runScript() {
        try {
            prepare();
            doExecution();
        } catch (ContinuationPending pending) {
            pending.printStackTrace();
        } catch (Exception e) {
            onException(e);
        }
    }

    private void onException(Throwable e) {
        mExecutionListener.onException(mScriptExecution, e);
        super.finish();
    }

    private void doExecution() {
        mScriptEngine.setTag(ScriptEngine.TAG_SOURCE, mScriptSource);
        mExecutionListener.onStart(mScriptExecution);
        ((LoopBasedJavaScriptEngine) mScriptEngine).execute(
                mScriptSource,
                new ExecuteCallback() {
                    @Override
                    public void onResult(Object r) {
                        mResult = r;
                    }

                    @Override
                    public void onException(Exception e) {
                        ScriptExecuteActivity.this.onException(e);
                    }
                });
    }

    private void prepare() {
        mScriptEngine.put("activity", this);
        mScriptEngine.setTag("activity", this);
        mScriptEngine.setTag(ScriptEngine.TAG_ENV_PATH, mScriptExecution.getConfig().getPath());
        mScriptEngine.setTag(
                ScriptEngine.TAG_WORKING_DIRECTORY,
                mScriptExecution.getConfig().getWorkingDirectory()
        );
        mScriptEngine.init();
    }

    @Override
    public void finish() {
        if (mExecutionListener == null) {
            super.finish();
            return;
        }
        Throwable exception = mScriptEngine.getUncaughtException();
        if (exception != null) {
            onException(exception);
        } else {
            mExecutionListener.onSuccess(mScriptExecution, mResult);
        }
        super.finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(LOG_TAG, "onDestroy");
        if (mScriptEngine != null) {
            mScriptEngine.put("activity", null);
            mScriptEngine.setTag("activity", null);
            mScriptEngine.destroy();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(EXTRA_EXECUTION_ID, mScriptExecution.getId());
        emit("save_instance_state", outState);
    }

    @Deprecated
    @Override
    public void onBackPressed() {
        SimpleEvent event = new SimpleEvent();
        emit("back_pressed", event);
        if (!event.consumed) {
            super.onBackPressed();
        }
    }

    @Override
    protected void onPause() {
        emit("pause");
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        emit("resume");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        emit("restore_instance_state", savedInstanceState);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        SimpleEvent e = new SimpleEvent();
        emit("key_down", keyCode, event, e);
        return e.consumed || super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent event) {
        SimpleEvent e = new SimpleEvent();
        emit("generic_motion_event", event, e);
        return super.onGenericMotionEvent(event);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        emit("activity_result", requestCode, resultCode, data);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        emit("create_options_menu", menu);
        return menu.size() > 0;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        SimpleEvent e = new SimpleEvent();
        emit("options_item_selected", e, item);
        return e.consumed || super.onOptionsItemSelected(item);
    }

    public void emit(String event, Object... args) {
        try {
            eventEmitter.emit(event, args);
        } catch (Exception e) {
            mRuntime.exit(e);
        }
    }

    public EventEmitter getEventEmitter() {
        return eventEmitter;
    }

    public static class ActivityScriptExecution extends AbstractScriptExecution {

        private final ScriptEngineManager mScriptEngineManager;

        private ScriptEngine<?> mScriptEngine = null;

        public ActivityScriptExecution(ScriptEngineManager mScriptEngineManager,
                                       ScriptExecutionTask task) {
            super(task);
            this.mScriptEngineManager = mScriptEngineManager;
        }

        public ScriptEngine<?> createEngine(Activity activity) {
            if (mScriptEngine != null) {
                mScriptEngine.forceStop();
            }
            mScriptEngine = mScriptEngineManager.createEngineOfSourceOrThrow(getSource(), getId());
            mScriptEngine.setTag(ExecutionConfig.getTag(), getConfig());
            return mScriptEngine;
        }

        @Override
        public ScriptEngine<?> getEngine() {
            return mScriptEngine;
        }
    }

    public static ActivityScriptExecution execute(Context context, ScriptEngineManager manager,
                                ScriptExecutionTask task) {
        ActivityScriptExecution execution = new ActivityScriptExecution(manager, task);
        Intent i = new Intent(context, ScriptExecuteActivity.class)
                .putExtra(EXTRA_EXECUTION_ID, execution.getId())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(task.getConfig().getIntentFlags());
        context.startActivity(i);
        return execution;
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static ActivityScriptExecution execute(Context context, ScriptEngineManager manager,
                                                       ScriptExecutionTask task) {
            return ScriptExecuteActivity.execute(context, manager, task);
        }
    }
}

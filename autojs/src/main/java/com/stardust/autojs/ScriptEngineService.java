package com.stardust.autojs;

import android.content.Context;

import com.stardust.autojs.engine.JavaScriptEngine;
import com.stardust.autojs.engine.ScriptEngine;
import com.stardust.autojs.engine.ScriptEngineManager;
import com.stardust.autojs.engine.ScriptEngineManager.EngineLifecycleCallback;
import com.stardust.autojs.execution.ExecutionConfig;
import com.stardust.autojs.execution.LoopedBasedJavaScriptExecution;
import com.stardust.autojs.execution.RunnableScriptExecution;
import com.stardust.autojs.execution.ScriptExecuteActivity;
import com.stardust.autojs.execution.ScriptExecution;
import com.stardust.autojs.execution.ScriptExecutionListener;
import com.stardust.autojs.execution.ScriptExecutionObserver;
import com.stardust.autojs.execution.ScriptExecutionTask;
import com.stardust.autojs.execution.SimpleScriptExecutionListener;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.api.Console;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;
import com.stardust.autojs.script.JavaScriptSource;
import com.stardust.autojs.script.ScriptSource;
import com.stardust.lang.ThreadCompat;
import com.stardust.util.UiHandler;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Created by Stardust on 2017/1/23.
 */
public class ScriptEngineService {

    private static final String LOG_TAG = "ScriptEngineService";

    private static final EventBus EVENT_BUS = new EventBus();

    private static final ScriptExecutionListener GLOBAL_LISTENER = new SimpleScriptExecutionListener() {

        @Override
        public void onStart(ScriptExecution execution) {
            if (execution.getEngine() instanceof JavaScriptEngine) {
                ((JavaScriptEngine) execution.getEngine()).getRuntime().console.setTitle(
                        execution.getSource().getName(),
                        "#ffffffff",
                        -1
                );
            }
            EVENT_BUS.post(
                    new ScriptExecutionEvent(
                            ScriptExecutionEvent.ON_START,
                            execution.getSource().toString()
                    )
            );
        }

        @Override
        public void onSuccess(ScriptExecution execution, Object result) {
            onFinish(execution);
        }

        private void onFinish(ScriptExecution execution) {
        }

        @Override
        public void onException(ScriptExecution execution, Throwable e) {
            e.printStackTrace();
            onFinish(execution);
            String message = null;
            ScriptEngine engine = execution.getEngine();
            if (!ScriptInterruptedException.causedByInterrupted(e)) {
                message = e.getMessage();
                if (engine instanceof JavaScriptEngine) {
                    ((JavaScriptEngine) engine).getRuntime().console.error(e);
                }
            }
            if (engine instanceof JavaScriptEngine) {
                Throwable uncaughtException = ((JavaScriptEngine) engine).getUncaughtException();
                if (uncaughtException != null) {
                    ((JavaScriptEngine) engine).getRuntime().console.error(uncaughtException);
                    message = uncaughtException.getMessage();
                }
            }
            if (message != null) {
                EVENT_BUS.post(
                        new ScriptExecutionEvent(
                                ScriptExecutionEvent.ON_EXCEPTION,
                                message
                        )
                );
            }
        }
    };

    private static ScriptEngineService sInstance = null;

    private final UiHandler mUiHandler;
    private final Context mContext;
    private final Console globalConsole;
    private final ScriptEngineManager mScriptEngineManager;

    private final EngineLifecycleObserver mEngineLifecycleObserver = new EngineLifecycleObserver() {
        @Override
        public void onEngineRemove(ScriptEngine engine) {
            mScriptExecutions.remove(engine.getId());
            super.onEngineRemove(engine);
        }
    };

    private final ScriptExecutionObserver mScriptExecutionObserver = new ScriptExecutionObserver();
    private final Map<Integer, ScriptExecution> mScriptExecutions = new LinkedHashMap<>();

    public ScriptEngineService(ScriptEngineServiceBuilder builder) {
        this.mUiHandler = builder.mUiHandler;
        this.mContext = mUiHandler.getContext();
        this.globalConsole = builder.mGlobalConsole;
        this.mScriptEngineManager = builder.mScriptEngineManager;

        mScriptEngineManager.setEngineLifecycleCallback(mEngineLifecycleObserver);
        mScriptExecutionObserver.registerScriptExecutionListener(GLOBAL_LISTENER);
        EVENT_BUS.register(this);
        mScriptEngineManager.putGlobal("context", mUiHandler.getContext());
        ScriptRuntime.setApplicationContext(builder.mUiHandler.getContext().getApplicationContext());
    }

    public Console getGlobalConsole() {
        return globalConsole;
    }

    public void registerEngineLifecycleCallback(EngineLifecycleCallback engineLifecycleCallback) {
        mEngineLifecycleObserver.registerCallback(engineLifecycleCallback);
    }

    public void unregisterEngineLifecycleCallback(EngineLifecycleCallback engineLifecycleCallback) {
        mEngineLifecycleObserver.unregisterCallback(engineLifecycleCallback);
    }

    public boolean registerGlobalScriptExecutionListener(ScriptExecutionListener listener) {
        return mScriptExecutionObserver.registerScriptExecutionListener(listener);
    }

    public boolean unregisterGlobalScriptExecutionListener(ScriptExecutionListener listener) {
        return mScriptExecutionObserver.removeScriptExecutionListener(listener);
    }

    public ScriptExecution execute(ScriptExecutionTask task) {
        ScriptExecution execution = executeInternal(task);
        mScriptExecutions.put(execution.getId(), execution);
        return execution;
    }

    //脚本启动入口
    private ScriptExecution executeInternal(ScriptExecutionTask task) {
        if (task.getListener() != null) {
            task.setExecutionListener(
                    new ScriptExecutionObserver.Wrapper(
                            mScriptExecutionObserver,
                            task.getListener()
                    )
            );
        } else {
            task.setExecutionListener(mScriptExecutionObserver);
        }
        ScriptSource source = task.getSource();
        if (source instanceof JavaScriptSource) {
            int mode = ((JavaScriptSource) source).getExecutionMode();
            if ((mode & JavaScriptSource.EXECUTION_MODE_UI) != 0) {
                return ScriptExecuteActivity.execute(mContext, mScriptEngineManager, task);
            }
        }
        RunnableScriptExecution r;
        if (source instanceof JavaScriptSource) {
            r = new LoopedBasedJavaScriptExecution(mScriptEngineManager, task);
        } else {
            r = new RunnableScriptExecution(mScriptEngineManager, task);
        }
        new ThreadCompat(r).start();
        return r;
    }

    public ScriptExecution execute(ScriptSource source, ScriptExecutionListener listener,
                                   ExecutionConfig config) {
        return execute(new ScriptExecutionTask(source, listener, config));
    }

    public ScriptExecution execute(ScriptSource source, ExecutionConfig config) {
        return execute(new ScriptExecutionTask(source, null, config));
    }

    @Subscribe
    public void onScriptExecution(ScriptExecutionEvent event) {
        if (event.getCode() == ScriptExecutionEvent.ON_START) {
            globalConsole.verbose(mContext.getString(R.string.text_start_running) + "[" + event.getMessage() + "]");
        } else if (event.getCode() == ScriptExecutionEvent.ON_EXCEPTION) {
            mUiHandler.toast(mContext.getString(R.string.text_error) + ": " + event.getMessage());
        }
    }

    public int stopAll() {
        return mScriptEngineManager.stopAll();
    }

    public void stopAllAndToast() {
        int n = stopAll();
        if (n > 0) mUiHandler.toast(
                String.format(
                        mContext.getString(R.string.text_already_stop_n_scripts),
                        n
                )
        );
    }

    public Set<ScriptEngine> getEngines() {
        return mScriptEngineManager.getEngines();
    }

    public Collection<ScriptExecution> getScriptExecutions() {
        return mScriptExecutions.values();
    }

    public ScriptExecution getScriptExecution(int id) {
        if (id == ScriptExecution.NO_ID) {
            return null;
        }
        return mScriptExecutions.get(id);
    }

    private static class EngineLifecycleObserver implements EngineLifecycleCallback {

        private final Set<EngineLifecycleCallback> mEngineLifecycleCallbacks = new LinkedHashSet<>();

        @Override
        public void onEngineCreate(ScriptEngine engine) {
            synchronized (mEngineLifecycleCallbacks) {
                for (EngineLifecycleCallback callback : mEngineLifecycleCallbacks) {
                    callback.onEngineCreate(engine);
                }
            }
        }

        @Override
        public void onEngineRemove(ScriptEngine engine) {
            synchronized (mEngineLifecycleCallbacks) {
                for (EngineLifecycleCallback callback : mEngineLifecycleCallbacks) {
                    callback.onEngineRemove(engine);
                }
            }
        }

        public void registerCallback(EngineLifecycleCallback callback) {
            synchronized (mEngineLifecycleCallbacks) {
                mEngineLifecycleCallbacks.add(callback);
            }
        }

        public void unregisterCallback(EngineLifecycleCallback callback) {
            synchronized (mEngineLifecycleCallbacks) {
                mEngineLifecycleCallbacks.remove(callback);
            }
        }
    }

    public static class ScriptExecutionEvent {

        public static final int ON_START = 1001;
        public static final int ON_SUCCESS = 1002;
        public static final int ON_EXCEPTION = 1003;

        private final int code;
        private final String message;

        public ScriptExecutionEvent(int code, String message) {
            this.code = code;
            this.message = message;
        }

        public int getCode() {
            return code;
        }

        public String getMessage() {
            return message;
        }

        public static final class Companion {

            public static final Companion Companion = new Companion();

            private Companion() {
            }

            public static int getON_START() {
                return ON_START;
            }

            public static int getON_SUCCESS() {
                return ON_SUCCESS;
            }

            public static int getON_EXCEPTION() {
                return ON_EXCEPTION;
            }
        }
    }

    public static ScriptEngineService getInstance() {
        return sInstance;
    }

    public static void setInstance(ScriptEngineService service) {
        if (sInstance != null) {
            throw new IllegalStateException("sInstance is already set");
        }
        sInstance = service;
    }
}

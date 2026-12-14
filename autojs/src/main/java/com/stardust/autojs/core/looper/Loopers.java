package com.stardust.autojs.core.looper;

import android.os.Looper;
import android.os.MessageQueue;
import android.util.Log;

import com.stardust.autojs.rhino.AutoJsContext;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.lang.ThreadCompat;

import org.mozilla.javascript.Context;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Created by Stardust on 2017/7/29.
 * <p>
 * update by aiselp on 2023/6/4
 * 调整内容：
 * 使此类只负责单loop线程生命周期管理，移除繁琐的调用链
 * 调整timer由此类创建
 * 通过向此类添加AsyncTask以监听线程退出事件
 */
public class Loopers {

    private static final String LOG_TAG = "Loopers";

    private static final Runnable EMPTY_RUNNABLE = new Runnable() {
        @Override
        public void run() {
        }
    };

    private final ScriptRuntime runtime;

    /**
     * @deprecated 使用AsyncTask代替
     */
    @Deprecated
    public interface LooperQuitHandler {
        boolean shouldQuit();
    }

    public static class AsyncTask {

        private final String describe;
        private final ConcurrentLinkedQueue<Loopers> allBind = new ConcurrentLinkedQueue<>();
        private boolean isEnd = false;

        public AsyncTask(String describe) {
            this.describe = describe;
        }

        public boolean isEnd() {
            return isEnd;
        }

        private void setEnd(boolean end) {
            this.isEnd = end;
        }

        public void end() {
            setEnd(true);
        }

        //线程正在退出，这里应该结束任务的执行，回收资源
        public void onStop(Loopers loopers) {
        }

        @Override
        public String toString() {
            return "AsyncTask: " + describe;
        }
    }

    private final boolean isUiLooper;

    private volatile Looper mServantLooper = null;
    private LooperQuitHandler mMainLooperQuitHandler = null;
    private final ConcurrentLinkedQueue<AsyncTask> allTasks = new ConcurrentLinkedQueue<>();

    private final Timer mTimer;
    private final Looper myLooper;

    private volatile boolean available = true;

    public Loopers(ScriptRuntime runtime) {
        this.runtime = runtime;
        this.isUiLooper = Looper.myLooper() == Looper.getMainLooper();
        prepare();
        this.myLooper = Looper.myLooper();
        this.mTimer = new Timer(runtime, this.myLooper);
    }

    public ScriptRuntime getRuntime() {
        return runtime;
    }

    public Timer getMTimer() {
        return mTimer;
    }

    public Looper getMyLooper() {
        return myLooper;
    }

    public boolean getAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public AsyncTask createAndAddAsyncTask(String describe) {
        AsyncTask task = new AsyncTask(describe);
        allTasks.add(task);
        return task;
    }

    public void addAsyncTask(AsyncTask task) {
        synchronized (myLooper) {
            Log.i(LOG_TAG, "addAsyncTask " + task);
            if (!allTasks.contains(task)) allTasks.add(task);
        }
    }

    public void removeAsyncTask(AsyncTask task) {
        synchronized (myLooper) {
            allTasks.remove(task);
            if (available) mTimer.post(EMPTY_RUNNABLE);
        }
    }

    private boolean checkTask() {
        Set<AsyncTask> ended = new HashSet<>();
        for (AsyncTask task : allTasks) {
            if (task.isEnd()) ended.add(task);
        }
        allTasks.removeAll(ended);
        return !allTasks.isEmpty();
    }

    private boolean shouldQuitLooper() {
        synchronized (myLooper) {
            if (Thread.currentThread().isInterrupted()) return true;
            if (mTimer.hasPendingCallbacks()) return false;
            //检查是否有运行中的线程
            if (checkTask()) return false;
            return !((AutoJsContext) Context.getCurrentContext()).hasPendingContinuation();
        }
    }

    /**
     * 原 Kotlin 实现使用 {@code runBlocking + CompletableDeferred} 等待 servant looper 就绪，
     * 这里按阻塞等价实现（CountDownLatch + AtomicReference）。
     */
    public synchronized Looper getServantLooper() {
    if (mServantLooper != null) {
        return mServantLooper;
    }
    final CountDownLatch latch = new CountDownLatch(1);
    final AtomicReference<Looper> looperRef = new AtomicReference<>();
    Thread thread = new ThreadCompat(new Runnable() {
        @Override
        public void run() {
            Looper.prepare();
            looperRef.set(Looper.myLooper());
            latch.countDown();
            Looper.loop();
        }
    });
    thread.setUncaughtExceptionHandler((t, e) -> {
        mServantLooper = null;
        Log.e(LOG_TAG, "servantLooper exception", e);
        t.interrupt();
    });
    thread.start();
    try {
        latch.await();
    } catch (InterruptedException e) {
        throw new RuntimeException(e);
    }
    mServantLooper = looperRef.get();
    return mServantLooper;
}

    public void recycle() {
        Log.d(LOG_TAG, "recycle");
        setAvailable(false);
        for (AsyncTask task : new java.util.ArrayList<>(allTasks)) {
            if (task.isEnd()) continue;
            try {
                task.onStop(this);
            } catch (Exception e) {
                Log.w(LOG_TAG, e);
            }
        }
        if (mServantLooper != null) mServantLooper.quit();
    }

    /**
     * @deprecated 使用AsyncTask代替
     */
    @Deprecated
    public void setMainLooperQuitHandler(LooperQuitHandler mainLooperQuitHandler) {
        this.mMainLooperQuitHandler = mainLooperQuitHandler;
    }

    private void prepare() {
        if (isUiLooper) return;
        if (Looper.myLooper() == null) Looper.prepare();
        Looper.myQueue().addIdleHandler(new MessageQueue.IdleHandler() {
            @Override
            public boolean queueIdle() {
                if (Loopers.this == runtime.loopers) {
                    Log.d(LOG_TAG, "main looper queueIdle");
                    LooperQuitHandler handler = mMainLooperQuitHandler;
                    if (shouldQuitLooper() && handler != null && handler.shouldQuit()) {
                        Log.d(LOG_TAG, "main looper quit");
                        Looper.myLooper().quitSafely();
                    }
                } else {
                    Log.d(LOG_TAG, "looper queueIdle " + this);
                    if (shouldQuitLooper()) {
                        Log.d(LOG_TAG, "looper quit " + this);
                        Looper.myLooper().quitSafely();
                    }
                }
                return true;
            }
        });
    }

    public void notifyThreadExit(TimerThread thread) {
        Log.d(LOG_TAG, "notifyThreadExit: " + thread);
        //当子线程退成时，主线程需要检查自身是否退出（主线程在所有子线程执行完成后才能退出，如果主线程已经执行完任务仍然要等待所有子线程），
        //此时通过向主线程发送一个空的Runnable，主线程执行完这个Runnable后会触发IdleHandler，从而检查自身是否退出
        //mHandler.post(EMPTY_RUNNABLE)
    }
}

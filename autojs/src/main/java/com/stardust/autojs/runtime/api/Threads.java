package com.stardust.autojs.runtime.api;

import android.os.Build;

import androidx.annotation.RequiresApi;

import com.stardust.autojs.core.looper.Loopers;
import com.stardust.autojs.core.looper.MainThreadProxy;
import com.stardust.autojs.core.looper.TimerThread;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;
import com.stardust.concurrent.VolatileDispose;

import org.mozilla.javascript.BaseFunction;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Created by Stardust on 2017/12/3.
 */
public class Threads {

    private final ScriptRuntime mRuntime;

    private final Set<Thread> mThreads = new HashSet<>();

    private final Thread mainThread = Thread.currentThread();

    private final MainThreadProxy mMainThreadProxy;

    private int mSpawnCount = 0;    private AtomicLong mTaskCount = new AtomicLong(0);
    private boolean mExit = false;

    private final Loopers.AsyncTask looperTask = new Loopers.AsyncTask("AsyncTaskThreadPool");

    /**
     * 原 Kotlin 使用 {@code CoroutineScope(Dispatchers.Default + CoroutineName("AsyncThread"))}，
     * 这里用等价的线程池实现。
     */
    private final ExecutorService coroutineScope = Executors.newCachedThreadPool();

    public Threads(ScriptRuntime mRuntime) {
        this.mRuntime = mRuntime;
        this.mMainThreadProxy = new MainThreadProxy(Thread.currentThread(), mRuntime);
    }

    public Thread getMainThread() {
        return mainThread;
    }

    public Object currentThread() {
        Thread thread = Thread.currentThread();
        return thread == mainThread ? mMainThreadProxy : thread;
    }

    @RequiresApi(Build.VERSION_CODES.N)
    public void runTaskForThreadPool(BaseFunction runnable) {
        coroutineScope.execute(() -> {
            if (mTaskCount.addAndGet(1) == 1L) mRuntime.loopers.addAsyncTask(looperTask);
            try {
                mRuntime.bridges.callFunction(runnable, null, new Object[0]);
            } catch (Throwable e) {
                if (!ScriptInterruptedException.causedByInterrupted(e)) {
                    mRuntime.console.error(this + ": ", e);
                }
            } finally {
                delay(10);
                if (mTaskCount.addAndGet(-1) == 0L) {
                    mRuntime.loopers.removeAsyncTask(looperTask);
                }
            }
        });
    }

    public TimerThread start(Runnable runnable) {
        TimerThread thread = createThread(runnable);
        synchronized (mThreads) {
            if (mExit) {
                throw new IllegalStateException("script exiting");
            }
            mThreads.add(thread);
            thread.setName(mainThread.getName() + " (Spawn-" + mSpawnCount + ")");
            mSpawnCount++;
            thread.start();
        }
        return thread;
    }

    private TimerThread createThread(Runnable runnable) {
        return new TimerThread(mRuntime, runnable) {
            @Override
            protected void onExit() {
                synchronized (mThreads) {
                    mThreads.remove(Thread.currentThread());
                }
                super.onExit();
            }
        };
    }

    public VolatileDispose<?> disposable() {
        return new VolatileDispose<Object>();
    }

    public AtomicLong atomic(long value) {
        return new AtomicLong(value);
    }

    public AtomicLong atomic() {
        return new AtomicLong();
    }

    public ReentrantLock lock() {
        return new ReentrantLock();
    }

    public void shutDownAll() {
        coroutineScope.shutdownNow();
        synchronized (mThreads) {
            for (Thread thread : mThreads) {
                thread.interrupt();
            }
            mThreads.clear();
        }
    }

    public void exit() {
        synchronized (mThreads) {
            shutDownAll();
            mExit = true;
        }
    }

    public boolean hasRunningThreads() {
        synchronized (mThreads) {
            return !mThreads.isEmpty();
        }
    }

    /**
     * 原 Kotlin 使用 {@code kotlinx.coroutines.delay(10)}，这里用阻塞等价实现。
     */
    private static void delay(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

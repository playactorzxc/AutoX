package com.stardust.autojs.core.looper;

import android.os.Looper;

import androidx.annotation.CallSuper;

import com.stardust.autojs.engine.RhinoJavaScriptEngine;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;
import com.stardust.lang.ThreadCompat;

import org.mozilla.javascript.Context;

import java.util.Arrays;

/**
 * Created by Stardust on 2017/12/27.
 */
public class TimerThread extends ThreadCompat {

    private final ScriptRuntime mRuntime;
    private final Runnable mTarget;

    private Timer mTimer = null;
    private boolean mRunning = false;
    private final Object mRunningLock = new Object();
    private final Loopers.AsyncTask mAsyncTask = new Loopers.AsyncTask("TimerThread");

    private Loopers loopers = null;

    public TimerThread(ScriptRuntime mRuntime, Runnable mTarget) {
        super(mTarget);
        this.mRuntime = mRuntime;
        this.mTarget = mTarget;
        mRuntime.loopers.addAsyncTask(mAsyncTask);
    }

    public Loopers getLoopers() {
        return loopers;
    }

    public void setLoopers(Loopers loopers) {
        this.loopers = loopers;
    }

    @Override
    public void run() {
        setLoopers(new Loopers(mRuntime));
        setTimer(getLoopers().getMTimer());
        ((RhinoJavaScriptEngine) mRuntime.engines.myEngine()).enterContext();
        notifyRunning();
        getTimer().post(mTarget);
        try {
            Looper.loop();
        } catch (Throwable e) {
            if (!ScriptInterruptedException.causedByInterrupted(e)) {
                mRuntime.console.error(Thread.currentThread().toString() + ": ", e);
            }
        } finally {
            //mRuntime.console.log("TimerThread exit");
            onExit();
            setTimer(null);
            Context.exit();
        }
    }

    private void setTimer(Timer timer) {
        this.mTimer = timer;
    }

    private void notifyRunning() {
        synchronized (mRunningLock) {
            mRunning = true;
            mRunningLock.notifyAll();
        }
    }

    @CallSuper
    protected void onExit() {
        mRuntime.loopers.removeAsyncTask(mAsyncTask);
        mRuntime.loopers.notifyThreadExit(this);
    }

    public int setTimeout(Object... args) {
        Object listener = elementAtOrNull(args, 0);
        if (listener == null) {
            throw new IllegalStateException("callback cannot be null");
        }
        long delay = toDelay(elementAtOrNull(args, 1));
        return getTimer().setTimeout(listener, delay, drop(args, 2));
    }

    public int setImmediate(Object... args) {
        Object listener = elementAtOrNull(args, 0);
        if (listener == null) {
            throw new IllegalStateException("callback cannot be null");
        }
        return getTimer().setImmediate(listener, drop(args, 1));
    }

    public int setInterval(Object... args) {
        Object listener = elementAtOrNull(args, 0);
        if (listener == null) {
            throw new IllegalStateException("callback cannot be null");
        }
        long delay = toDelay(elementAtOrNull(args, 1));
        return getTimer().setInterval(listener, delay, drop(args, 2));
    }

    public Timer getTimer() {
        Timer timer = mTimer;
        if (timer == null) {
            throw new IllegalStateException("thread is not alive");
        }
        return timer;
    }

    public boolean clearTimeout(int id) {
        return getTimer().clearTimeout(id);
    }

    public boolean clearInterval(int id) {
        return getTimer().clearInterval(id);
    }

    public boolean clearImmediate(int id) {
        return getTimer().clearImmediate(id);
    }

    @SuppressWarnings("squid:S1162")
    public void waitFor() throws InterruptedException {
        synchronized (mRunningLock) {
            if (mRunning) return;
            mRunningLock.wait();
        }
    }

    @Override
    public String toString() {
        return "Thread[" + getName() + "," + getPriority() + "]";
    }

    private static Object elementAtOrNull(Object[] args, int index) {
        return args != null && index < args.length ? args[index] : null;
    }

    private static long toDelay(Object value) {
        if (value instanceof Double) {
            return ((Double) value).longValue();
        }
        return 1L;
    }

    private static Object[] drop(Object[] args, int from) {
        if (args == null || args.length <= from) {
            return new Object[0];
        }
        return Arrays.copyOfRange(args, from, args.length);
    }
}

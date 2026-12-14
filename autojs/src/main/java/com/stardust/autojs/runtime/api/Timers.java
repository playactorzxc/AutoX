package com.stardust.autojs.runtime.api;

import android.os.Looper;

import com.stardust.autojs.core.looper.Timer;
import com.stardust.autojs.core.looper.TimerThread;
import com.stardust.autojs.runtime.ScriptRuntime;

import java.util.Arrays;

/**
 * Created by Stardust on 2017/7/21.
 */
public class Timers {

    private final ScriptRuntime mRuntime;
    private final Threads mThreads;
    private final Timer uiTimer;

    public Timers(ScriptRuntime mRuntime) {
        this.mRuntime = mRuntime;
        this.mThreads = mRuntime.threads;
        this.uiTimer = new Timer(mRuntime, Looper.getMainLooper());
    }

    public Timer getUiTimer() {
        return uiTimer;
    }

    public Timer getMainTimer() {
        return mRuntime.loopers.getMTimer();
    }

    public Timer getTimerForCurrentThread() {
        return getTimerForThread(Thread.currentThread());
    }

    public Timer getTimerForThread(Thread thread) {
        if (thread == mThreads.getMainThread()) {
            return mRuntime.loopers.getMTimer();
        } else if (thread instanceof TimerThread) {
            return ((TimerThread) thread).getTimer();
        } else if (thread == Looper.getMainLooper().getThread()) {
            // 原 Kotlin 实现此处仅有表达式没有 return，最终仍然返回 mainTimer
            uiTimer.getClass();
        }
        return getMainTimer();
    }

    public int setTimeout(Object... args) {
        Object listener = elementAtOrNull(args, 0);
        if (listener == null) {
            throw new IllegalStateException("callback cannot be null");
        }
        long delay = toDelay(elementAtOrNull(args, 1));
        return getTimerForCurrentThread().setTimeout(listener, delay, drop(args, 2));
    }

    public int setImmediate(Object... args) {
        Object listener = elementAtOrNull(args, 0);
        if (listener == null) {
            throw new IllegalStateException("callback cannot be null");
        }
        return getTimerForCurrentThread().setImmediate(listener, drop(args, 1));
    }

    public int setInterval(Object... args) {
        Object listener = elementAtOrNull(args, 0);
        if (listener == null) {
            throw new IllegalStateException("callback cannot be null");
        }
        long delay = toDelay(elementAtOrNull(args, 1));
        return getTimerForCurrentThread().setInterval(listener, delay, drop(args, 2));
    }

    public boolean clearTimeout(int id) {
        return getTimerForCurrentThread().clearTimeout(id);
    }

    public boolean clearInterval(int id) {
        return getTimerForCurrentThread().clearInterval(id);
    }

    public boolean clearImmediate(int id) {
        return getTimerForCurrentThread().clearImmediate(id);
    }

    public void recycle() {
        getMainTimer().removeAllCallbacks();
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

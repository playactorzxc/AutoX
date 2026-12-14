package com.stardust.autojs.core.looper;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.stardust.autojs.runtime.ScriptRuntime;

import org.mozilla.javascript.Context;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Created by Stardust on 2017/12/27.
 */
public class Timer {

    private static final String LOG_TAG = "Timer";

    private static final Runnable EMPTY_RUNNABLE = new Runnable() {
        @Override
        public void run() {
        }
    };

    private final Looper myLooper;
    private final ConcurrentHashMap<Integer, Runnable> mHandlerCallbacks = new ConcurrentHashMap<>();
    private final ScriptRuntime mRuntime;
    private final Handler mHandler;
    private final boolean isUiLoop;

    private Context context;

    public Timer(ScriptRuntime runtime, Looper looper) {
        this.mRuntime = runtime;
        this.myLooper = looper;
        this.mHandler = new Handler(looper);
        this.isUiLoop = looper == Looper.getMainLooper();
    }

    public Timer(ScriptRuntime runtime) {
        this(runtime, Looper.myLooper());
    }

    public int setTimeout(Object callback, long delay, Object... args) {
        final int id = createTimerId();
        Runnable r = new Runnable() {
            @Override
            public void run() {
                callFunction(callback, null, args);
                mHandlerCallbacks.remove(id);
            }
        };
        mHandlerCallbacks.put(id, r);
        postDelayed(r, delay);
        return id;
    }

    private void callFunction(Object callback, Object thiz, Object[] args) {
        try {
            mRuntime.bridges.callFunction(callback, thiz, args);
        } catch (Exception e) {
            if (isUiLoop) {
                mRuntime.exit(e);
            } else throw e;
        }
    }

    private synchronized int createTimerId() {
    int id;
    do {
        id = ThreadLocalRandom.current().nextInt();
    } while (mHandlerCallbacks.containsKey(id));
    mHandlerCallbacks.put(id, EMPTY_RUNNABLE);
    return id;
}

    public int setInterval(Object listener, long interval, Object... args) {
        final int id = createTimerId();
        Runnable r = new Runnable() {
            @Override
            public void run() {
                if (mHandlerCallbacks.get(id) == null) return;
                callFunction(listener, null, args);
                postDelayed(this, interval);
            }
        };
        mHandlerCallbacks.put(id, r);
        postDelayed(r, interval);
        return id;
    }

    public void postDelayed(Runnable r, long interval) {
        synchronized (myLooper) {
            long uptime = SystemClock.uptimeMillis() + interval;
            mHandler.postAtTime(r, uptime);
        }
    }

    public void post(Runnable r) {
        synchronized (myLooper) {
            mHandler.post(r);
        }
    }

    public boolean clearInterval(int id) {
        return clearCallback(id);
    }

    public boolean clearImmediate(int id) {
        return clearCallback(id);
    }

    public boolean clearTimeout(int id) {
        return clearCallback(id);
    }

    public int setImmediate(Object listener, Object... args) {
        final int id = createTimerId();
        Runnable r = new Runnable() {
            @Override
            public void run() {
                callFunction(listener, null, args);
                mHandlerCallbacks.remove(id);
            }
        };
        mHandlerCallbacks.put(id, r);
        post(r);
        return id;
    }

    private boolean clearCallback(int id) {
        Runnable callback = mHandlerCallbacks.get(id);
        if (callback != null) {
            mHandler.removeCallbacks(callback);
            mHandlerCallbacks.remove(id);
            if (mHandlerCallbacks.isEmpty()) mHandler.post(EMPTY_RUNNABLE);
            return true;
        }
        return false;
    }

    public boolean hasPendingCallbacks() {
        return mHandlerCallbacks.size() > 0;
    }

    public void removeAllCallbacks() {
        mHandler.removeCallbacksAndMessages(null);
    }
}

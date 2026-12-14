package com.stardust.autojs.core.graphics;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.SurfaceTexture;
import android.os.SystemClock;
import android.util.Log;
import android.view.TextureView;
import android.view.View;

import com.stardust.autojs.core.eventloop.EventEmitter;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by Stardust on 2018/3/16.
 */
@SuppressLint("ViewConstructor")
public class ScriptCanvasView extends TextureView implements TextureView.SurfaceTextureListener {

    private static final String LOG_TAG = "ScriptCanvasView";

    private volatile boolean mDrawing = true;

    private final EventEmitter mEventEmitter;

    private ExecutorService mDrawingThreadPool = null;

    private volatile long mTimePerDraw = (1000 / 30);

    private final ScriptRuntime mScriptRuntime;

    public ScriptCanvasView(Context context, ScriptRuntime mScriptRuntime) {
        super(context);
        this.mScriptRuntime = mScriptRuntime;
        this.mEventEmitter = new EventEmitter(mScriptRuntime.bridges);
        setSurfaceTextureListener(this);
    }

    public int getMaxListeners() {
        return mEventEmitter.getMaxListeners();
    }

    public void setMaxFps(int maxFps) {
        mTimePerDraw = maxFps <= 0 ? 0 : (1000 / maxFps);
    }

    private synchronized void performDraw() {
    if (mDrawingThreadPool == null) {
        mDrawingThreadPool = Executors.newCachedThreadPool();
    }
    mDrawingThreadPool.execute(() -> {
        Canvas canvas = null;
        long time = SystemClock.uptimeMillis();
        ScriptCanvas scriptCanvas = new ScriptCanvas();
        try {
            while (mDrawing) {
                canvas = lockCanvas();
                scriptCanvas.setCanvas(canvas);
                emit("draw", scriptCanvas, this);
                if (canvas != null) {
                    unlockCanvasAndPost(canvas);
                }
                canvas = null;
                long dt = mTimePerDraw - (SystemClock.uptimeMillis() - time);
                if (dt > 0) {
                    sleep(dt);
                }
                time = SystemClock.uptimeMillis();
            }
        } catch (Exception e) {
            mScriptRuntime.exit(e);
            mDrawing = false;
        } finally {
            if (canvas != null) {
                unlockCanvasAndPost(canvas);
            }
        }
    });
}

    private void sleep(long dt) {
        try {
            Thread.sleep(dt);
        } catch (InterruptedException e) {
            throw new ScriptInterruptedException(e);
        }
    }

    @Override
    public void onWindowVisibilityChanged(int visibility) {
        Log.d(LOG_TAG, "onWindowVisibilityChanged: " + this + ": visibility=" + visibility
                + ", mDrawingThreadPool=" + mDrawingThreadPool);
        boolean oldDrawing = mDrawing;
        mDrawing = visibility == View.VISIBLE;
        if (!oldDrawing && mDrawing) {
            performDraw();
        }
        super.onWindowVisibilityChanged(visibility);
    }

    public EventEmitter once(String eventName, Object listener) {
        return mEventEmitter.once(eventName, listener);
    }

    public EventEmitter on(String eventName, Object listener) {
        return mEventEmitter.on(eventName, listener);
    }

    public EventEmitter addListener(String eventName, Object listener) {
        return mEventEmitter.addListener(eventName, listener);
    }

    public boolean emit(String eventName, Object... args) {
        return mEventEmitter.emit(eventName, args);
    }

    public String[] eventNames() {
        return mEventEmitter.eventNames();
    }

    public int listenerCount(String eventName) {
        return mEventEmitter.listenerCount(eventName);
    }

    public Object[] listeners(String eventName) {
        return mEventEmitter.listeners(eventName);
    }

    public EventEmitter prependListener(String eventName, Object listener) {
        return mEventEmitter.prependListener(eventName, listener);
    }

    public EventEmitter prependOnceListener(String eventName, Object listener) {
        return mEventEmitter.prependOnceListener(eventName, listener);
    }

    public EventEmitter removeAllListeners() {
        return mEventEmitter.removeAllListeners();
    }

    public EventEmitter removeAllListeners(String eventName) {
        return mEventEmitter.removeAllListeners(eventName);
    }

    public EventEmitter removeListener(String eventName, Object listener) {
        return mEventEmitter.removeListener(eventName, listener);
    }

    public EventEmitter setMaxListeners(int n) {
        return mEventEmitter.setMaxListeners(n);
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
        performDraw();
        Log.d(LOG_TAG, "onSurfaceTextureAvailable: " + this + ", width = " + width + ", height = " + height);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
        mDrawing = false;
        if (mDrawingThreadPool != null) mDrawingThreadPool.shutdown();
        Log.d(LOG_TAG, "onSurfaceTextureDestroyed: " + this);
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surface) {

    }

    public static int defaultMaxListeners() {
        return EventEmitter.defaultMaxListeners();
    }
}

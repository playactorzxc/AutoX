package com.stardust.autojs.core.image.capture;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.stardust.autojs.core.image.ImageWrapper;
import com.stardust.util.ScreenMetrics;

import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Created by Stardust on 2017/5/17.
 * Improvedd by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 */
public class ScreenCapturer {

    public static final int ORIENTATION_AUTO = Configuration.ORIENTATION_UNDEFINED;
    public static final int ORIENTATION_LANDSCAPE = Configuration.ORIENTATION_LANDSCAPE;
    public static final int ORIENTATION_PORTRAIT = Configuration.ORIENTATION_PORTRAIT;

    private static final String LOG_TAG = "ScreenCapturer";

    private final MediaProjection mediaProjection;
    private final int screenDensity;

    private VirtualDisplay mVirtualDisplay;
    private ImageReader mImageReader;

    private final AtomicReference<Image> mCachedImage = new AtomicReference<>();
    private final AtomicReference<ImageWrapper> mCachedImageWrapper = new AtomicReference<>();

    private volatile boolean available = true;

    private int mDetectedOrientation = 0;

    public ScreenCapturer(MediaProjection mediaProjection) {
        this(mediaProjection, 0, ScreenMetrics.getDeviceScreenDensity(),
                new Handler(Looper.getMainLooper()));
    }

    public ScreenCapturer(MediaProjection mediaProjection, int orientation) {
        this(mediaProjection, orientation, ScreenMetrics.getDeviceScreenDensity(),
                new Handler(Looper.getMainLooper()));
    }

    public ScreenCapturer(MediaProjection mediaProjection, int orientation, int screenDensity) {
        this(mediaProjection, orientation, screenDensity, new Handler(Looper.getMainLooper()));
    }

    public ScreenCapturer(MediaProjection mediaProjection, int orientation, int screenDensity,
                          Handler mHandler) {
        this.mediaProjection = mediaProjection;
        this.screenDensity = screenDensity;
        int screenHeight = ScreenMetrics.getOrientationAwareScreenHeight(orientation);
        int screenWidth = ScreenMetrics.getOrientationAwareScreenWidth(orientation);
        mImageReader = createImageReader(screenWidth, screenHeight);
        mediaProjection.registerCallback(new MediaProjection.Callback() {
            @Override
            public void onStop() {
                setAvailable(false);
                release();
            }
        }, mHandler);
        mVirtualDisplay = createVirtualDisplay(screenWidth, screenHeight, screenDensity);
    }

    public boolean getAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    private ImageReader createImageReader(int width, int height) {
        return ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3);
    }

    private VirtualDisplay createVirtualDisplay(int width, int height, int screenDensity) {
        return mediaProjection.createVirtualDisplay(
                LOG_TAG,
                width, height, screenDensity, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mImageReader.getSurface(), null, null
        );
    }

    public void setOrientation(int orientation, Context context) {
        mDetectedOrientation = context.getResources().getConfiguration().orientation;
        refreshVirtualDisplay(orientation == ORIENTATION_AUTO ? mDetectedOrientation : orientation);
    }

    private void refreshVirtualDisplay(int orientation) {
        synchronized (this) {
            mImageReader.close();
            mCachedImage.set(null);
            mCachedImageWrapper.set(null);
            int screenHeight = ScreenMetrics.getOrientationAwareScreenHeight(orientation);
            int screenWidth = ScreenMetrics.getOrientationAwareScreenWidth(orientation);
            mImageReader = createImageReader(screenWidth, screenHeight);
            mVirtualDisplay.setSurface(mImageReader.getSurface());
            mVirtualDisplay.resize(screenWidth, screenHeight, screenDensity);
        }
    }

    public Image capture() {
        synchronized (this) {
            if (!getAvailable()) {
                ScreenCapturer.<RuntimeException>sneakyThrow(
                        new Exception("ScreenCapturer is not available"));
            }
            Image newImage = mImageReader.acquireLatestImage();
            if (newImage != null) {
                Image old = mCachedImage.getAndSet(newImage);
                if (old != null) old.close();
            }
            return newImage;
        }
    }

    /**
     * 原 Kotlin 实现为 {@code suspend fun}，内部使用
     * {@code withTimeout(2000) + delay(200) + yield}。
     * 这里按规约 §3-B 转换为阻塞等价实现。
     */
    public ImageWrapper captureImageWrapper() {
        Image image = capture();
        ImageWrapper imageWrapper = mCachedImageWrapper.get();
        if (image == null && imageWrapper != null) {
            Log.i(LOG_TAG, "Using cached image");
            return imageWrapper;
        }
        //在缓存图像均不可用的情况下等待2秒取得截图，否则抛出错误
        Image newImage = image;
        if (newImage == null) {
            try {
                long deadline = System.currentTimeMillis() + 2000;
                while (newImage == null) {
                    Thread.sleep(200);
                    if (System.currentTimeMillis() > deadline) {
                        throw new TimeoutException("ScreenCapturer timeout");
                    }
                    newImage = capture();
                }
            } catch (Exception e) {
                e.printStackTrace();
                setAvailable(false);
                ScreenCapturer.<RuntimeException>sneakyThrow(
                        new Exception("ScreenCapturer timeout"));
            }
        }
        ImageWrapper newImageWrapper = ImageWrapper.ofImage(newImage);
        mCachedImageWrapper.set(newImageWrapper);
        if (newImageWrapper == null) {
            ScreenCapturer.<RuntimeException>sneakyThrow(
                    new Exception("Not available yet ImageWrapper"));
        }
        return newImageWrapper;
    }

    public void release() {
        synchronized (this) {
            setAvailable(false);
            mVirtualDisplay.release();
            mImageReader.close();
            Image old = mCachedImage.getAndSet(null);
            if (old != null) old.close();
        }
    }

    /**
     * 保持与 Kotlin 一致：原始的 {@code Exception}（受检）原样向上抛出，
     * 但方法签名不声明受检异常（与 Kotlin 编译产物一致）。
     */
    @SuppressWarnings("unchecked")
    private static <E extends Throwable> RuntimeException sneakyThrow(Throwable e) throws E {
        throw (E) e;
    }

    @Override
    @SuppressWarnings({"deprecation", "removal"})
    protected void finalize() throws Throwable {
        release();
        super.finalize();
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static int getORIENTATION_AUTO() {
            return ORIENTATION_AUTO;
        }

        public static int getORIENTATION_LANDSCAPE() {
            return ORIENTATION_LANDSCAPE;
        }

        public static int getORIENTATION_PORTRAIT() {
            return ORIENTATION_PORTRAIT;
        }
    }

    public static int getORIENTATION_AUTO() {
        return Companion.getORIENTATION_AUTO();
    }

    public static int getORIENTATION_LANDSCAPE() {
        return Companion.getORIENTATION_LANDSCAPE();
    }

    public static int getORIENTATION_PORTRAIT() {
        return Companion.getORIENTATION_PORTRAIT();
    }
}

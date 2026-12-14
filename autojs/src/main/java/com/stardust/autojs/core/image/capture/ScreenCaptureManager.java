package com.stardust.autojs.core.image.capture;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;

import com.stardust.app.OnActivityResultDelegate;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

public class ScreenCaptureManager implements ScreenCaptureRequester {

    private volatile ScreenCapturer screenCapture = null;
    private MediaProjection mediaProjection = null;

    @Override
    public ScreenCapturer getScreenCapture() {
        return screenCapture;
    }

    @Override
    public void setScreenCapture(ScreenCapturer screenCapture) {
        this.screenCapture = screenCapture;
    }

    @Override
    public void requestScreenCapture(Context context, int orientation) {
        ScreenCapturer capture = screenCapture;
        if (capture != null && capture.getAvailable()) {
            capture.setOrientation(orientation, context);
            return;
        }
        Intent result;
        if (context instanceof OnActivityResultDelegate.DelegateHost && context instanceof Activity) {
            result = new ScreenCaptureRequester.ActivityScreenCaptureRequester(
                    ((OnActivityResultDelegate.DelegateHost) context)
                            .getOnActivityResultDelegateMediator(),
                    (Activity) context
            ).request();
        } else {
            result = requestViaRequestActivity(context);
        }
        context.startService(new Intent(context, CaptureForegroundService.class));
        sleep(50);
        mediaProjection =
                ((MediaProjectionManager) context.getSystemService(Context.MEDIA_PROJECTION_SERVICE))
                        .getMediaProjection(
                                Activity.RESULT_OK,
                                result
                        );
        CaptureForegroundService.setMediaProjection(mediaProjection);
        screenCapture = new ScreenCapturer(mediaProjection, orientation);
    }

    /**
     * 原 Kotlin 实现使用 {@code CompletableDeferred} + {@code await()}，
     * 这里按规约 §3-B 使用 CountDownLatch 阻塞等待。
     */
    private Intent requestViaRequestActivity(Context context) {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<Intent> result = new AtomicReference<>();
        final AtomicReference<Throwable> error = new AtomicReference<>();
        ScreenCaptureRequestActivity.request(context, new ScreenCaptureRequestActivity.Callback() {
            @Override
            public void onResult(Intent data) {
                if (data != null) {
                    result.set(data);
                } else {
                    error.set(new CancellationException("data is null"));
                }
                latch.countDown();
            }
        });
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        Throwable e = error.get();
        if (e != null) {
            if (e instanceof CancellationException) {
                throw (CancellationException) e;
            }
            if (e instanceof RuntimeException) {
                throw (RuntimeException) e;
            }
            throw new RuntimeException(e);
        }
        return result.get();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    @Override
    public void recycle() {
        ScreenCapturer capture = screenCapture;
        if (capture != null) capture.release();
        screenCapture = null;
        if (mediaProjection != null) mediaProjection.stop();
        mediaProjection = null;
    }
}

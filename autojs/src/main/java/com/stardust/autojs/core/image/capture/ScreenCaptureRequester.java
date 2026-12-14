package com.stardust.autojs.core.image.capture;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;

import com.stardust.app.OnActivityResultDelegate;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Created by Stardust on 2017/5/17.
 */
public interface ScreenCaptureRequester {

    ScreenCapturer getScreenCapture();

    void setScreenCapture(ScreenCapturer screenCapture);

    /**
     * 原 Kotlin 实现为 {@code suspend fun requestScreenCapture(Context, Int)}，
     * 按规约 §3-B 转换为阻塞的普通方法。
     */
    void requestScreenCapture(Context context, int orientation);

    void recycle();

    class ActivityScreenCaptureRequester implements OnActivityResultDelegate {

        private static final int REQUEST_CODE_MEDIA_PROJECTION = 17777;

        private final OnActivityResultDelegate.Mediator mMediator;
        private final Activity mActivity;

        private final CountDownLatch mLatch = new CountDownLatch(1);
        private final AtomicReference<Intent> mResult = new AtomicReference<>();
        private final AtomicReference<Throwable> mError = new AtomicReference<>();

        public ActivityScreenCaptureRequester(OnActivityResultDelegate.Mediator mMediator,
                                              Activity mActivity) {
            this.mMediator = mMediator;
            this.mActivity = mActivity;
            mMediator.addDelegate(REQUEST_CODE_MEDIA_PROJECTION, this);
        }

        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            mMediator.removeDelegate(this);
            if (resultCode == Activity.RESULT_OK) {
                if (data == null) {
                    NullPointerException npe = new NullPointerException("data");
                    mError.set(npe);
                    mLatch.countDown();
                    throw npe;
                }
                mResult.set(data);
                mLatch.countDown();
            } else {
                mError.set(new CancellationException("user cancel"));
                mLatch.countDown();
            }
        }

        public void cancel() {
            recycle();
            mError.set(new CancellationException("cancelled"));
            mLatch.countDown();
        }

        /**
         * 原 Kotlin 实现为 {@code suspend fun request(): Intent}，
         * 按规约 §3-B 使用 CountDownLatch 阻塞等待结果。
         */
        public Intent request() {
            mActivity.startActivityForResult(
                    ((MediaProjectionManager) mActivity
                            .getSystemService(Context.MEDIA_PROJECTION_SERVICE))
                            .createScreenCaptureIntent(),
                    REQUEST_CODE_MEDIA_PROJECTION
            );
            try {
                mLatch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
            Throwable error = mError.get();
            if (error != null) {
                if (error instanceof CancellationException) {
                    throw (CancellationException) error;
                }
                if (error instanceof RuntimeException) {
                    throw (RuntimeException) error;
                }
                throw new RuntimeException(error);
            }
            Intent intent = mResult.get();
            recycle();
            return intent;
        }

        public void recycle() {
            mMediator.removeDelegate(this);
        }

        public static final class Companion {

            public static final Companion Companion = new Companion();

            private Companion() {
            }

            public static int getREQUEST_CODE_MEDIA_PROJECTION() {
                return REQUEST_CODE_MEDIA_PROJECTION;
            }
        }
    }
}

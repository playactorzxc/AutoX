package com.stardust.autojs.core.image.capture;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.stardust.app.OnActivityResultDelegate;
import com.stardust.util.IntentExtras;

/**
 * Created by Stardust on 2017/5/22.
 */
public class ScreenCaptureRequestActivity extends Activity {

    public interface Callback {
        void onResult(Intent data);
    }

    private final OnActivityResultDelegate.Mediator mOnActivityResultDelegateMediator =
            new OnActivityResultDelegate.Mediator();

    private Callback mCallback = null;
    private int extraId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        IntentExtras extras = IntentExtras.fromIntentAndRelease(getIntent());
        if (extras == null) {
            finish();
            return;
        }
        extraId = extras.getId();
        mCallback = extras.get("callback");
        if (mCallback == null) {
            finish();
            return;
        }

        // 原实现使用 MainScope().launch {}，这里改为普通线程执行
        new Thread(() -> {
            ScreenCaptureRequester.ActivityScreenCaptureRequester screenCaptureRequester =
                    new ScreenCaptureRequester.ActivityScreenCaptureRequester(
                            mOnActivityResultDelegateMediator,
                            this
                    );
            Intent intent;
            try {
                intent = screenCaptureRequester.request();
            } catch (Exception e) {
                intent = null;
            }
            Callback callback = mCallback;
            if (callback != null) callback.onResult(intent);
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        IntentExtras.fromIdAndRelease(extraId);
        mCallback = null;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        mOnActivityResultDelegateMediator.onActivityResult(requestCode, resultCode, data);
        IntentExtras.fromIdAndRelease(extraId);
        finish();
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static void request(Context context, Callback callback) {
            Intent intent = new Intent(context, ScreenCaptureRequestActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            IntentExtras.newExtras()
                    .put("callback", callback)
                    .putInIntent(intent);
            context.startActivity(intent);
        }
    }

    public static void request(Context context, Callback callback) {
        Companion.request(context, callback);
    }
}

package com.stardust;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.StringRes;

import java.lang.ref.WeakReference;

/**
 * 由 Kotlin 顶层文件 {@code toast.kt} 转换而来。
 * <p>
 * Kotlin 顶层函数编译后位于文件类 {@code com.stardust.ToastKt} 中，此处保持同名同形态。
 */
public final class ToastKt {

    private static WeakReference<Toast> toast = null;

    private ToastKt() {
    }

    public static void toast(Context context, @StringRes int resId) {
        toast(context, context.getString(resId), false);
    }

    public static void toast(Context context, @StringRes int resId, boolean isLongToast) {
        toast(context, context.getString(resId), isLongToast);
    }

    public static void toast(Context context, String text) {
        toast(context, text, false);
    }

    public static void toast(Context context, String text, boolean isLongToast) {
        Log.d("toast: ", "toast is null: " + (toast == null || toast.get() == null));
        if (toast != null && toast.get() != null) {
            toast.get().cancel();//
        }
        toast = new WeakReference<>(
                Toast.makeText(
                        context.getApplicationContext(),
                        text,
                        isLongToast ? Toast.LENGTH_LONG : Toast.LENGTH_SHORT
                )
        );
        if (toast != null && toast.get() != null) {
            toast.get().show();
        }
    }
}

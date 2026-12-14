package com.stardust.util;

import android.content.Context;
import android.content.Intent;

/**
 * 由 Kotlin {@code object IntentUtilKt} 转换而来。
 * <p>
 * 保留 {@code public static final IntentUtilKt INSTANCE}，
 * 以便 {@code IntentUtilKt.INSTANCE.launchQQ(...)} 形式的既有 Java 调用点零改动。
 */
public final class IntentUtilKt {

    public static final IntentUtilKt INSTANCE = new IntentUtilKt();

    private IntentUtilKt() {
    }

    public boolean launchQQ(Context context) {
        try {
            Intent intent = context.getPackageManager().getLaunchIntentForPackage("com.tencent.mobileqq");
            context.startActivity(intent);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}

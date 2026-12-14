package com.stardust.app;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

/**
 * 由 Kotlin 顶层文件 {@code AppOps.kt} 转换而来。
 * <p>
 * Kotlin 顶层扩展函数 {@code fun Context.isOpPermissionGranted(permission: String): Boolean}
 * 编译后位于文件类 {@code com.stardust.app.AppOpsKt} 中，接收者作为第一个参数。
 */
public final class AppOpsKt {

    private AppOpsKt() {
    }

    public static boolean isOpPermissionGranted(Context context, String permission) {
        AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(permission, android.os.Process.myUid(), context.getPackageName());

        if (mode == AppOpsManager.MODE_DEFAULT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            return mode == AppOpsManager.MODE_ALLOWED;
        }
    }
}

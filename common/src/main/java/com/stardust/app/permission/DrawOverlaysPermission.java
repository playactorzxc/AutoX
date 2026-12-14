package com.stardust.app.permission;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Build.VERSION;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;

/**
 * @author wilinz
 * @date 2022/5/23
 * <p>
 * 由 Kotlin {@code object DrawOverlaysPermission} 转换而来。
 * 原 object 成员均未标注 {@code @JvmStatic}，故保持为实例方法，并保留 {@code INSTANCE}。
 * 成员扩展函数 {@code ActivityResultLauncher<Intent>.launchCanDrawOverlaysSettings} 在 Java 中
 * 表现为以接收者为第一个参数的实例方法。
 */
public final class DrawOverlaysPermission {

    public static final DrawOverlaysPermission INSTANCE = new DrawOverlaysPermission();

    private DrawOverlaysPermission() {
    }

    public boolean isCanDrawOverlays(Context context) {
        if (VERSION.SDK_INT >= 23) {
            return Settings.canDrawOverlays(context);
        }
        return true;
    }

    public void launchCanDrawOverlaysSettings(ActivityResultLauncher<Intent> launcher, String packageName) {
        try {
            launcher.launch(getCanDrawOverlaysIntent(packageName));
        } catch (Exception e) {
            e.printStackTrace();
            PermissionsSettingsUtil.INSTANCE.launchAppPermissionsSettings(launcher, packageName);
        }
    }

    public Intent getCanDrawOverlaysIntent(String packageName) {
        Intent intent;
        if (VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION);
            intent.setData(Uri.parse("package:" + packageName));
        } else {
            intent = null;
        }
        return intent;
    }
}

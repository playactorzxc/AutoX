package com.stardust.app.permission;

import android.app.AppOpsManager;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * @author wilinz
 * @date 2022/5/23
 * <p>
 * 由 Kotlin {@code object BackgroundStartPermission} 转换而来。
 * 原 object 成员均未标注 {@code @JvmStatic}，故保持为实例方法，并保留 {@code INSTANCE}。
 */
public final class BackgroundStartPermission {

    public static final BackgroundStartPermission INSTANCE = new BackgroundStartPermission();

    private BackgroundStartPermission() {
    }

    private boolean isXiaoMi() {
        return checkManufacturer("xiaomi");
    }

    /**
     * @author plus1998
     * @date 2024/4/18
     * @desc 澎湃OS目前是兼容的
     */
    private boolean isMiui() {
        String value = getSystemProperty("ro.miui.ui.version.name");
        return !android.text.TextUtils.isEmpty(value);
    }

    private boolean isOppo() {
        return checkManufacturer("oppo");
    }

    private boolean isVivo() {
        return checkManufacturer("vivo");
    }

    private boolean checkManufacturer(String manufacturer) {
        return manufacturer.equalsIgnoreCase(Build.MANUFACTURER);
    }

    private String getSystemProperty(String propName) {
        String line;
        BufferedReader input = null;
        try {
            Process p = Runtime.getRuntime().exec("getprop " + propName);
            input = new BufferedReader(new InputStreamReader(p.getInputStream()), 1024);
            line = input.readLine();
            input.close();
        } catch (IOException ex) {
            return null;
        } finally {
            if (input != null) {
                try {
                    input.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
        return line;
    }

    public boolean isBackgroundStartAllowed(Context context) {
        if (isXiaoMi() && isMiui()) {
            return isXiaomiBgStartPermissionAllowed(context);
        } else if (isVivo()) {
            return isVivoBgStartPermissionAllowed(context);
        } else if (isOppo() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(context);
        } else {
            return true;
        }
    }

    private boolean isXiaomiBgStartPermissionAllowed(Context context) {
        AppOpsManager ops = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
        try {
            int op = 10021;
            java.lang.reflect.Method method = ops.getClass().getMethod(
                    "checkOpNoThrow",
                    Integer.TYPE,
                    Integer.TYPE,
                    String.class
            );
            int result = (Integer) method.invoke(ops, op, android.os.Process.myUid(), context.getPackageName());
            return result == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }

    private boolean isVivoBgStartPermissionAllowed(Context context) {
        return getVivoBgStartPermissionStatus(context) == 0;
    }

    /**
     * 判断Vivo后台弹出界面状态， 1无权限，0有权限
     * @param context context
     */
    private int getVivoBgStartPermissionStatus(Context context) {
        Uri uri =
                Uri.parse("content://com.vivo.permissionmanager.provider.permission/start_bg_activity");
        String selection = "pkgname = ?";
        String[] selectionArgs = new String[]{context.getPackageName()};
        int state = 1;
        try {
            android.database.Cursor cursor = context.getContentResolver()
                    .query(uri, null, selection, selectionArgs, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        state = cursor.getInt(cursor.getColumnIndexOrThrow("currentstate"));
                    }
                } finally {
                    cursor.close();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return state;
    }

}

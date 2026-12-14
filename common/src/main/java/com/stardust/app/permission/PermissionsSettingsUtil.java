package com.stardust.app.permission;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Locale;

/**
 * @author wilinz
 * @date 2022/5/23
 * <p>
 * 由 Kotlin {@code object PermissionsSettingsUtil} 转换而来。
 * 原 object 成员均未标注 {@code @JvmStatic}，故保持为实例方法，并保留 {@code INSTANCE}。
 * 成员扩展函数 {@code ActivityResultLauncher<Intent>.launchAppPermissionsSettings} 在 Java 中
 * 表现为以接收者为第一个参数的实例方法。
 */
public final class PermissionsSettingsUtil {

    /**
     * Build.MANUFACTURER判断各大手机厂商品牌
     */
    private static final String MANUFACTURER_HUAWEI = "huawei"; //华为
    private static final String MANUFACTURER_MEIZU = "meizu"; //魅族
    private static final String MANUFACTURER_XIAOMI = "xiaomi"; //小米
    private static final String MANUFACTURER_SONY = "sony"; //索尼
    private static final String MANUFACTURER_OPPO = "oppo";
    private static final String MANUFACTURER_LG = "lg";
    private static final String MANUFACTURER_LETV = "letv"; //乐视
    private static final String TAG = "PermissionsSettingUtil";

    public static final PermissionsSettingsUtil INSTANCE = new PermissionsSettingsUtil();

    private PermissionsSettingsUtil() {
    }

    /**
     * 跳转到相应品牌手机系统权限设置页，如果跳转不成功，则跳转到应用详情页
     * 这里需要改造成返回true或者false，应用详情页:true，应用权限页:false
     */
    public void launchAppPermissionsSettings(ActivityResultLauncher<Intent> launcher, String packageName) {
        try {
            Log.d(TAG, "launchAppPermissionsSettings: " + getAppPermissionsSettingIntent(packageName));
            launcher.launch(getAppPermissionsSettingIntent(packageName));
        } catch (Exception e) {
            e.printStackTrace();
            launcher.launch(getAppDetailSettingIntent(packageName));
        }
    }

    public Intent getAppPermissionsSettingIntent(String packageName) {
        switch (Build.MANUFACTURER.toLowerCase(Locale.ROOT)) {
            case MANUFACTURER_HUAWEI:
                return huawei(packageName);
            case MANUFACTURER_MEIZU:
                return meizu(packageName);
            case MANUFACTURER_XIAOMI:
                return xiaomi(packageName);
            case MANUFACTURER_SONY:
                return sony(packageName);
            case MANUFACTURER_OPPO:
                return oppo(packageName);
            case MANUFACTURER_LG:
                return lg(packageName);
            case MANUFACTURER_LETV:
                return letv(packageName);
            default:
                return getAppDetailSettingIntent(packageName);
        }
    }

    /**
     * 华为跳转权限设置页
     */
    private Intent huawei(String packageName) {
        Intent intent = new Intent();
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("packageName", packageName);
        ComponentName comp = new ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.permissionmanager.ui.MainActivity"
        );
        intent.setComponent(comp);
        return intent;
    }

    /**
     * 魅族跳转权限设置页，测试时，点击无反应，具体原因不明
     */
    private Intent meizu(String packageName) {
        Intent intent = new Intent("com.meizu.safe.security.SHOW_APPSEC");
        intent.addCategory(Intent.CATEGORY_DEFAULT);
        intent.putExtra("packageName", packageName);
        return intent;
    }

    private Intent xiaomi(String packageName) {
        Intent intent = new Intent("miui.intent.action.APP_PERM_EDITOR").putExtra(
                "extra_pkgname",
                packageName
        );
        String miuiVersion = getMIUIVersion();
        if (miuiVersion != null) {
            Integer versionCode = toIntOrNull(trimStartV(miuiVersion));
            if (versionCode != null) {
                Log.d("version: ", versionCode.toString());
                return intent.setClassName(
                        "com.miui.securitycenter",
                        versionCode >= 8 ? "com.miui.permcenter.permissions.PermissionsEditorActivity"
                                : "com.miui.permcenter.permissions.AppPermissionsEditorActivity"
                );
            }
        }
        return intent.setClassName(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity"
        );
    }

    /**
     * 索尼，6.0以上的手机非常少，基本没看见
     */
    private Intent sony(String packageName) {
        Intent intent = new Intent();
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("packageName", packageName);
        ComponentName comp = new ComponentName("com.sonymobile.cta", "com.sonymobile.cta.SomcCTAMainActivity");
        intent.setComponent(comp);
        return intent;
    }

    /**
     * OPPO
     */
    private Intent oppo(String packageName) {
        Intent intent = new Intent();
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("packageName", packageName);
        ComponentName comp = new ComponentName(
                "com.color.safecenter",
                "com.color.safecenter.permission.PermissionManagerActivity"
        );
        intent.setComponent(comp);
        return intent;
    }

    /**
     * LG经过测试，正常使用
     */
    private Intent lg(String packageName) {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("packageName", packageName);
        ComponentName comp = new ComponentName(
                "com.android.settings",
                "com.android.settings.Settings$AccessLockSummaryActivity"
        );
        intent.setComponent(comp);
        return intent;
    }

    /**
     * 乐视6.0以上很少，基本都可以忽略了，现在乐视手机不多
     */
    private Intent letv(String packageName) {
        Intent intent = new Intent();
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("packageName", packageName);
        ComponentName comp = new ComponentName(
                "com.letv.android.letvsafe",
                "com.letv.android.letvsafe.PermissionAndApps"
        );
        intent.setComponent(comp);
        return intent;
    }

    /**
     * 只能打开到自带安全软件
     * <p>
     * 原 Kotlin 函数名为反引号包裹的 {@code `360`}，Java 标识符不能以数字开头，故改名为 {@code _360}。
     * 该函数为 private 且未被调用，行为无影响。
     */
    private Intent _360(String packageName) {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("packageName", packageName);
        ComponentName comp = new ComponentName(
                "com.qihoo360.mobilesafe",
                "com.qihoo360.mobilesafe.ui.index.AppEnterActivity"
        );
        intent.setComponent(comp);
        return intent;
    }

    /**
     * 获取应用详情页面
     */
    public Intent getAppDetailSettingIntent(String packageName) {
        Intent localIntent = new Intent();
        localIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        localIntent.setAction("android.settings.APPLICATION_DETAILS_SETTINGS");
        localIntent.setData(Uri.fromParts("package", packageName, null));
        return localIntent;
    }

    private String getMIUIVersion() {
        return getSystemProperty("ro.miui.ui.version.name");
    }

    private String getSystemProperty(String propName) {
        BufferedReader input = null;
        try {
            Process p = Runtime.getRuntime().exec("getprop " + propName);
            input = new BufferedReader(new InputStreamReader(p.getInputStream()));
            return input.readLine();
        } catch (IOException ex) {
            ex.printStackTrace();
            return null;
        } finally {
            try {
                if (input != null) {
                    input.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 等价于 Kotlin {@code String.trimStart('V')}：去掉开头的所有 'V' 字符。
     */
    private static String trimStartV(String value) {
        int i = 0;
        while (i < value.length() && value.charAt(i) == 'V') {
            i++;
        }
        return value.substring(i);
    }

    /**
     * 等价于 Kotlin {@code String.toIntOrNull()}：解析失败返回 null。
     */
    private static Integer toIntOrNull(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

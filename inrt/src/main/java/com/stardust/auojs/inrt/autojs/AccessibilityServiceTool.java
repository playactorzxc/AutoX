package com.stardust.auojs.inrt.autojs;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.text.TextUtils;

import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.core.util.ProcessShell;

import java.util.Locale;

/**
 * Created by Stardust on 2017/7/1.
 * <p>
 * 由 Kotlin {@code object AccessibilityServiceTool} 转换而来。
 * 原 object 成员均未标注 {@code @JvmStatic}，故保持为实例方法，并保留 {@code INSTANCE}，
 * 以便既有 Java 调用点 {@code AccessibilityServiceTool.INSTANCE.xxx()} 零改动。
 */
public final class AccessibilityServiceTool {

    public static final AccessibilityServiceTool INSTANCE = new AccessibilityServiceTool();

    private static final String cmd = "enabled=$(settings get secure enabled_accessibility_services)\n" +
            "pkg=%s\n" +
            "if [[ $enabled == *$pkg* ]]\n" +
            "then\n" +
            "echo already_enabled\n" +
            "else\n" +
            "enabled=$pkg:$enabled\n" +
            "settings put secure enabled_accessibility_services $enabled\n" +
            "fi\n" +
            "settings put secure accessibility_enabled 1";

    private AccessibilityServiceTool() {
    }

    public boolean enableAccessibilityServiceByRoot(Context context, Class<? extends AccessibilityService> accessibilityService) {
        String serviceName = context.getPackageName() + "/" + accessibilityService.getName();
        try {
            return TextUtils.isEmpty(ProcessShell.execCommand(String.format(Locale.getDefault(), cmd, serviceName), true).error);
        } catch (Exception ignored) {
            return false;
        }
    }

    public boolean enableAccessibilityServiceByRootAndWaitFor(Context context, long timeOut) {
        if (enableAccessibilityServiceByRoot(context, com.stardust.view.accessibility.AccessibilityService.class)) {
            // 注意：原 Kotlin 同样**忽略** waitForEnabled 的返回值，只用 root 执行是否成功作为结果
            com.stardust.view.accessibility.AccessibilityService.waitForEnabled(timeOut);
            return true;
        }
        return false;
    }

    public void goToAccessibilitySetting() {
        GlobalAppContext.get().startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    public boolean isAccessibilityServiceEnabled(Context context) {
        return com.stardust.view.accessibility.AccessibilityServiceUtils.INSTANCE
                .isAccessibilityServiceEnabled(context,
                        com.stardust.autojs.core.accessibility.AccessibilityService.class);
    }
}

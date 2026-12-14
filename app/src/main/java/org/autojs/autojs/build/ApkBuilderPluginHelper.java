package org.autojs.autojs.build;

import android.content.Context;

import java.io.IOException;
import java.io.InputStream;

/**
 * Created by Stardust on 2017/11/29.
 * Modified by wilinz on 2022/5/23
 * <p>
 * 由 Kotlin {@code object ApkBuilderPluginHelper} 转换而来，
 * 成员保持为实例方法，并保留 {@code public static final ApkBuilderPluginHelper INSTANCE}。
 */
public final class ApkBuilderPluginHelper {

    public static final ApkBuilderPluginHelper INSTANCE = new ApkBuilderPluginHelper();

    private static final String TEMPLATE_APK_PATH = "template.apk";

    private ApkBuilderPluginHelper() {
    }

    public InputStream openTemplateApk(Context context) {
        try {
            return context.getAssets().open(TEMPLATE_APK_PATH);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }
}

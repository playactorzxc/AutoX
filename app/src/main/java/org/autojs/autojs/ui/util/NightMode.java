package org.autojs.autojs.ui.util;

import android.content.Context;
import android.content.res.Configuration;

/**
 * 由 Kotlin 顶层文件 {@code NightMode.kt} 转换而来。
 * <p>
 * 原实现为 {@code fun Context.isSystemNightMode(): Boolean}，转换后编译产物形态保持为
 * 文件类 {@code org.autojs.autojs.ui.util.NightMode} 的静态方法，接收者作为第 1 个参数。
 */
public final class NightMode {

    private NightMode() {
    }

    /**
     * 由 Kotlin 扩展函数 {@code fun Context.isSystemNightMode(): Boolean} 转换而来。
     */
    public static boolean isSystemNightMode(Context context) {
        Configuration configuration = context.getResources().getConfiguration();
        return (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }
}

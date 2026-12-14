package org.autojs.autojs.ui.widget;

import android.view.View;
import android.view.ViewGroup;

/**
 * 由 Kotlin 顶层文件 {@code ViewUtil.kt} 转换而来。
 * <p>
 * 原实现为 {@code fun View.fillMaxSize(): View}，转换后编译产物形态保持为
 * 文件类 {@code org.autojs.autojs.ui.widget.ViewUtil} 的静态方法，接收者作为第 1 个参数。
 */
public final class ViewUtil {

    private ViewUtil() {
    }

    /**
     * 由 Kotlin 扩展函数 {@code fun View.fillMaxSize(): View} 转换而来。
     */
    public static View fillMaxSize(View view) {
        view.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        return view;
    }
}

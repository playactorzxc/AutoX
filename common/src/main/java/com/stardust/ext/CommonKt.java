package com.stardust.ext;

import kotlin.jvm.functions.Function0;
import kotlin.reflect.KMutableProperty0;

/**
 * 由 Kotlin 顶层文件 {@code Common.kt} 转换而来。
 * <p>
 * Kotlin 顶层扩展函数编译后位于文件类 {@code com.stardust.ext.CommonKt} 中，接收者作为第一个参数。
 */
public final class CommonKt {

    private CommonKt() {
    }

    /**
     * 原 Kotlin：{@code fun <R, T : KMutableProperty0<R?>> T.ifNull(provider: () -> R): R}
     */
    public static <R, T extends KMutableProperty0<R>> R ifNull(T self, Function0<R> provider) {
        R value = self.get();
        if (value != null) {
            return value;
        }
        R newValue = provider.invoke();
        self.set(newValue);
        return newValue;
    }
}

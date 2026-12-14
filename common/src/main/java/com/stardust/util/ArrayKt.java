package com.stardust.util;

import java.util.Arrays;

/**
 * 由 Kotlin 顶层文件 {@code Array.kt} 转换而来。
 * <p>
 * 原实现为 {@code inline fun <reified T> sortedArrayOf(vararg elements: T): Array<T>}，
 * 按转换规约 §2 转换为普通泛型方法 + {@code instanceof} 判断。
 * <p>
 * Kotlin 顶层函数编译后位于文件类 {@code com.stardust.util.ArrayKt} 中。
 */
public final class ArrayKt {

    private ArrayKt() {
    }

    @SafeVarargs
    public static <T> T[] sortedArrayOf(T... elements) {
        T[] a = Arrays.copyOf(elements, elements.length);
        if (a.length > 1) {
            // Kotlin 的 reified 版本在编译期即可确定元素需实现 Comparable，
            // Java 泛型无法在编译期保证，这里用 instanceof 在运行期检查。
            for (T element : a) {
                if (element != null && !(element instanceof Comparable)) {
                    throw new ClassCastException(element.getClass().getName() + " must implement Comparable");
                }
            }
            Arrays.sort(a);
        }
        return a;
    }
}

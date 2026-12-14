package org.autojs.autojs.tool;

import java.util.Collection;

/**
 * 原 Kotlin 顶层扩展函数所在文件，转换后生成与文件名同名的静态类。
 */
public final class List {

    private List() {
    }

    public static <T> boolean addIfNotExist(java.util.List<T> list, T element) {
        if (!list.contains(element)) {
            list.add(element);
            return true;
        }
        return false;
    }

    public static <T> int addAllIfNotExist(java.util.List<T> list, Collection<T> elements) {
        int num = 0;
        for (T element : elements) {
            if (!list.contains(element)) {
                list.add(element);
                num++;
            }
        }
        return num;
    }
}

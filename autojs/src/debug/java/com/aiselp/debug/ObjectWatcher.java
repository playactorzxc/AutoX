package com.aiselp.debug;

import leakcanary.AppWatcher;

/**
 * Debug 变体下的 ObjectWatcher 实现：把对象交给 LeakCanary 观察可达性。
 * <p>
 * release 变体没有这个类，{@code com.stardust.autojs.util.ObjectWatcher} 会回退到空实现。
 */
public class ObjectWatcher implements com.stardust.autojs.util.ObjectWatcher {

    @Override
    public void watch(Object watchedObject, String description) {
        AppWatcher.INSTANCE.getObjectWatcher().expectWeaklyReachable(watchedObject, description);
    }
}

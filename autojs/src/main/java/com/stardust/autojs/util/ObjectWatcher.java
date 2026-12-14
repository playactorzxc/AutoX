package com.stardust.autojs.util;

/**
 * Created by Stardust on 2017/9/6.
 */
public interface ObjectWatcher {

    void watch(Object watchedObject, String description);

    final class Companion {

        public static final ObjectWatcher.Companion Companion = new ObjectWatcher.Companion();

        private static final ObjectWatcher DEFAULT;

        static {
            ObjectWatcher watcher;
            try {
                watcher = (ObjectWatcher) Class.forName("com.aiselp.debug.ObjectWatcher")
                        .getDeclaredConstructor().newInstance();
            } catch (Throwable e) {
                watcher = new ObjectWatcher() {
                    @Override
                    public void watch(Object watchedObject, String description) {
                    }
                };
            }
            DEFAULT = watcher;
        }

        private Companion() {
        }

        public static ObjectWatcher getDefault() {
            return DEFAULT;
        }
    }
}

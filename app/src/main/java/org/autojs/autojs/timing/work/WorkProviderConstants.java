package org.autojs.autojs.timing.work;

/**
 * Created by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 * <p>
 * 由 Kotlin {@code interface WorkProviderConstants { companion object { const val ... } }} 转换而来。
 * <p>
 * Kotlin 中 companion object 内的 {@code const val} 会被编译为外层接口的静态常量，
 * 因此这里直接使用接口字段（隐式 {@code public static final}）。
 */
public interface WorkProviderConstants {

    String ACTIVE_PROVIDER = "ACTIVITY_PROVIDER";

    String WORK_MANAGER_PROVIDER = "WORK_MANGER_PROVIDER";

    String ANDROID_JOB_PROVIDER = "ANDROID_JOB_PROVIDER";

    String ALARM_MANAGER_PROVIDER = "ALARM_MANAGER_PROVIDER";

    /**
     * 原 Kotlin {@code companion object}。
     */
    final class Companion {

        public static final Companion Companion = new Companion();

        public static final String ACTIVE_PROVIDER = "ACTIVITY_PROVIDER";

        public static final String WORK_MANAGER_PROVIDER = "WORK_MANGER_PROVIDER";

        public static final String ANDROID_JOB_PROVIDER = "ANDROID_JOB_PROVIDER";

        public static final String ALARM_MANAGER_PROVIDER = "ALARM_MANAGER_PROVIDER";

        private Companion() {
        }
    }

    Companion Companion = new Companion();

}

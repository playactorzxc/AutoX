package com.stardust.app;

import androidx.annotation.Keep;

/**
 * 由 Kotlin {@code data class BuildConfig} 转换而来。
 * <p>
 * 注意：本类与 AGP 自动生成的 {@code com.stardust.BuildConfig}（common 模块 namespace 为
 * {@code com.stardust}）不同包、不同类名，二者共存互不冲突。
 * <p>
 * 原本通过 kotlin-reflect 的 {@code primaryConstructor} + {@code constructor.parameters}
 * 反射构造；此处改为直接按字段名反射读取，等价且不再依赖 kotlin-reflect。
 */
@Keep
public final class BuildConfig {

    @Keep
    public final boolean DEBUG;
    @Keep
    public final String APPLICATION_ID;
    @Keep
    public final String BUILD_TYPE;
    @Keep
    public final String FLAVOR;
    @Keep
    public final long VERSION_CODE;
    @Keep
    public final String VERSION_NAME;

    public BuildConfig(boolean DEBUG, String APPLICATION_ID, String BUILD_TYPE, String FLAVOR,
                       long VERSION_CODE, String VERSION_NAME) {
        this.DEBUG = DEBUG;
        this.APPLICATION_ID = APPLICATION_ID;
        this.BUILD_TYPE = BUILD_TYPE;
        this.FLAVOR = FLAVOR;
        this.VERSION_CODE = VERSION_CODE;
        this.VERSION_NAME = VERSION_NAME;
    }

    public boolean component1() {
        return DEBUG;
    }

    public String component2() {
        return APPLICATION_ID;
    }

    public String component3() {
        return BUILD_TYPE;
    }

    public String component4() {
        return FLAVOR;
    }

    public long component5() {
        return VERSION_CODE;
    }

    public String component6() {
        return VERSION_NAME;
    }

    public BuildConfig copy(boolean DEBUG, String APPLICATION_ID, String BUILD_TYPE, String FLAVOR,
                            long VERSION_CODE, String VERSION_NAME) {
        return new BuildConfig(DEBUG, APPLICATION_ID, BUILD_TYPE, FLAVOR, VERSION_CODE, VERSION_NAME);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BuildConfig)) {
            return false;
        }
        BuildConfig that = (BuildConfig) o;
        if (DEBUG != that.DEBUG) {
            return false;
        }
        if (VERSION_CODE != that.VERSION_CODE) {
            return false;
        }
        if (!equalNullable(APPLICATION_ID, that.APPLICATION_ID)) {
            return false;
        }
        if (!equalNullable(BUILD_TYPE, that.BUILD_TYPE)) {
            return false;
        }
        if (!equalNullable(FLAVOR, that.FLAVOR)) {
            return false;
        }
        return equalNullable(VERSION_NAME, that.VERSION_NAME);
    }

    @Override
    public int hashCode() {
        int result = Boolean.valueOf(DEBUG).hashCode();
        result = 31 * result + (APPLICATION_ID != null ? APPLICATION_ID.hashCode() : 0);
        result = 31 * result + (BUILD_TYPE != null ? BUILD_TYPE.hashCode() : 0);
        result = 31 * result + (FLAVOR != null ? FLAVOR.hashCode() : 0);
        result = 31 * result + Long.valueOf(VERSION_CODE).hashCode();
        result = 31 * result + (VERSION_NAME != null ? VERSION_NAME.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "BuildConfig(DEBUG=" + DEBUG
                + ", APPLICATION_ID=" + APPLICATION_ID
                + ", BUILD_TYPE=" + BUILD_TYPE
                + ", FLAVOR=" + FLAVOR
                + ", VERSION_CODE=" + VERSION_CODE
                + ", VERSION_NAME=" + VERSION_NAME
                + ")";
    }

    private static boolean equalNullable(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }

    /**
     * 原 Kotlin {@code companion object}，按转换规约 §2 保留嵌套 Companion 并提供静态转发方法。
     */
    public static final class Companion {

        private Companion() {
        }

        public static BuildConfig generate(Class<?> rawBuildConfigClass) throws Exception {
            if (!"BuildConfig".equals(rawBuildConfigClass.getSimpleName())) {
                throw new Exception("please pass in build config and ignore code obfuscation!");
            }
            Object debug = rawBuildConfigClass.getField("DEBUG").get(null);
            String applicationId = (String) rawBuildConfigClass.getField("APPLICATION_ID").get(null);
            String buildType = (String) rawBuildConfigClass.getField("BUILD_TYPE").get(null);
            String flavor = (String) rawBuildConfigClass.getField("FLAVOR").get(null);
            Object versionCode = rawBuildConfigClass.getField("VERSION_CODE").get(null);
            String versionName = (String) rawBuildConfigClass.getField("VERSION_NAME").get(null);
            return new BuildConfig(
                    debug != null && (Boolean) debug,
                    applicationId,
                    buildType,
                    flavor,
                    versionCode == null ? 0L : ((Number) versionCode).longValue(),
                    versionName
            );
        }
    }

    public static final Companion Companion = new Companion();

    public static BuildConfig generate(Class<?> rawBuildConfigClass) throws Exception {
        return Companion.generate(rawBuildConfigClass);
    }
}

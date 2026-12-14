package org.autojs.autojs.network.entity;

import org.autojs.autoxjs.BuildConfig;

/**
 * 原 Kotlin 文件 {@code network/entity/GithubRelease.kt} 中的顶层声明，
 * 按转换规约 §2 转换为与文件名同名的静态类。
 */
public final class GithubRelease {

    private GithubRelease() {
    }

    /**
     * Check latest version
     *
     * @return Returns null if targetCommitish is prerelease or not "dev-test"
     */
    public static Boolean isLatestVersion(GithubReleaseInfo releaseInfo) {
        if (!"dev-test".equals(releaseInfo.getTargetCommitish()) || releaseInfo.getPrerelease()) {
            return null;
        }
        return getVersionByName(releaseInfo.getName()) <= getVersionByName(BuildConfig.VERSION_NAME);
    }

    private static long getVersionByName(String version) {
        try {
            return Long.parseLong(version.replace(".", ""));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}

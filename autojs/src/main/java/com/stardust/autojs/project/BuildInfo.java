package com.stardust.autojs.project;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.zip.CRC32;

/**
 * Modified by wilinz on 2022/5/23
 */
@Keep
public class BuildInfo {

    @SerializedName("build_id")
    private String buildId;
    @SerializedName("build_number")
    private long buildNumber;
    @SerializedName("build_time")
    private long buildTime;

    public BuildInfo() {
    }

    public BuildInfo(String buildId, long buildNumber, long buildTime) {
        this.buildId = buildId;
        this.buildNumber = buildNumber;
        this.buildTime = buildTime;
    }

    public String getBuildId() {
        return buildId;
    }

    public void setBuildId(String buildId) {
        this.buildId = buildId;
    }

    public long getBuildNumber() {
        return buildNumber;
    }

    public void setBuildNumber(long buildNumber) {
        this.buildNumber = buildNumber;
    }

    public long getBuildTime() {
        return buildTime;
    }

    public void setBuildTime(long buildTime) {
        this.buildTime = buildTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BuildInfo buildInfo = (BuildInfo) o;
        return buildNumber == buildInfo.buildNumber
                && buildTime == buildInfo.buildTime
                && Objects.equals(buildId, buildInfo.buildId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(buildId, buildNumber, buildTime);
    }

    @Override
    public String toString() {
        return "BuildInfo(buildId=" + buildId
                + ", buildNumber=" + buildNumber
                + ", buildTime=" + buildTime + ")";
    }

    public static BuildInfo generate(long buildNumber) {
        long buildTime = System.currentTimeMillis();
        return new BuildInfo(
                generateBuildId(buildNumber, buildTime),
                buildNumber,
                System.currentTimeMillis()
        );
    }

    private static String generateBuildId(long buildNumber, long buildTime) {
        CRC32 crc32 = new CRC32();
        crc32.update((buildNumber + "" + buildTime).getBytes(StandardCharsets.UTF_8));
        return String.format("%08X", crc32.getValue()) + "-" + buildNumber;
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static BuildInfo generate(long buildNumber) {
            return BuildInfo.generate(buildNumber);
        }
    }
}

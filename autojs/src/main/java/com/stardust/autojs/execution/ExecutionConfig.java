package com.stardust.autojs.execution;

import android.os.Parcel;
import android.os.Parcelable;

import com.stardust.autojs.project.ScriptConfig;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Created by Stardust on 2017/2/1.
 */
public class ExecutionConfig implements Parcelable {

    /**
     * 原 Kotlin 为 {@code companion object CREATOR : Parcelable.Creator<ExecutionConfig>}，
     * 这里保留 Android 需要的静态 CREATOR 字段。
     */
    public static final Parcelable.Creator<ExecutionConfig> CREATOR =
            new Parcelable.Creator<ExecutionConfig>() {
                @Override
                public ExecutionConfig createFromParcel(Parcel in) {
                    return new ExecutionConfig(in);
                }

                @Override
                public ExecutionConfig[] newArray(int size) {
                    return new ExecutionConfig[size];
                }
            };

    public static final String TAG = "execution.config";

    private String workingDirectory;
    private String[] path;
    private int intentFlags;
    private long delay;
    private long interval;
    private int loopTimes;
    private ScriptConfig scriptConfig;

    private final Map<String, Object> mArguments = new HashMap<>();

    public ExecutionConfig() {
        this("", new String[0], 0, 0L, 0L, 1, new ScriptConfig());
    }

    public ExecutionConfig(String workingDirectory, String[] path, int intentFlags, long delay,
                           long interval, int loopTimes, ScriptConfig scriptConfig) {
        this.workingDirectory = workingDirectory;
        this.path = path;
        this.intentFlags = intentFlags;
        this.delay = delay;
        this.interval = interval;
        this.loopTimes = loopTimes;
        this.scriptConfig = scriptConfig;
    }

    public ExecutionConfig(Parcel parcel) {
        this(readStringOrEmpty(parcel), readStringArrayOrEmpty(parcel), parcel.readInt(),
                parcel.readLong(), parcel.readLong(), parcel.readInt(), new ScriptConfig());
    }

    public String getWorkingDirectory() {
        return workingDirectory;
    }

    public void setWorkingDirectory(String workingDirectory) {
        this.workingDirectory = workingDirectory;
    }

    public String[] getPath() {
        return path;
    }

    public void setPath(String[] path) {
        this.path = path;
    }

    public int getIntentFlags() {
        return intentFlags;
    }

    public void setIntentFlags(int intentFlags) {
        this.intentFlags = intentFlags;
    }

    public long getDelay() {
        return delay;
    }

    public void setDelay(long delay) {
        this.delay = delay;
    }

    public long getInterval() {
        return interval;
    }

    public void setInterval(long interval) {
        this.interval = interval;
    }

    public int getLoopTimes() {
        return loopTimes;
    }

    public void setLoopTimes(int loopTimes) {
        this.loopTimes = loopTimes;
    }

    public ScriptConfig getScriptConfig() {
        return scriptConfig;
    }

    public void setScriptConfig(ScriptConfig scriptConfig) {
        this.scriptConfig = scriptConfig;
    }

    public Map<String, Object> getArguments() {
        return mArguments;
    }

    public void setArgument(String key, Object object) {
        mArguments.put(key, object);
    }

    public Object getArgument(String key) {
        return mArguments.get(key);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (other == null || getClass() != other.getClass()) return false;

        ExecutionConfig executionConfig = (ExecutionConfig) other;

        if (!Objects.equals(workingDirectory, executionConfig.workingDirectory)) return false;
        if (!Arrays.equals(path, executionConfig.path)) return false;
        if (intentFlags != executionConfig.intentFlags) return false;
        if (delay != executionConfig.delay) return false;
        if (interval != executionConfig.interval) return false;
        if (loopTimes != executionConfig.loopTimes) return false;
        if (!Objects.equals(mArguments, executionConfig.mArguments)) return false;

        return true;
    }

    @Override
    public int hashCode() {
        int result = workingDirectory.hashCode();
        result = 31 * result + Arrays.hashCode(path);
        result = 31 * result + intentFlags;
        result = 31 * result + (int) (delay ^ (delay >>> 32));
        result = 31 * result + (int) (interval ^ (interval >>> 32));
        result = 31 * result + loopTimes;
        result = 31 * result + mArguments.hashCode();
        return result;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeString(workingDirectory);
        parcel.writeStringArray(path);
        parcel.writeInt(intentFlags);
        parcel.writeLong(delay);
        parcel.writeLong(interval);
        parcel.writeInt(loopTimes);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static String getTag() {
        return TAG;
    }

    public static ExecutionConfig getDefault() {
        return new ExecutionConfig();
    }

    private static String readStringOrEmpty(Parcel parcel) {
        String value = parcel.readString();
        return value != null ? value : "";
    }

    private static String[] readStringArrayOrEmpty(Parcel parcel) {
        String[] value = parcel.createStringArray();
        return value != null ? value : new String[0];
    }
}

package org.autojs.autojs.devplugin.message;

import com.google.gson.annotations.SerializedName;

/**
 * 由 Kotlin {@code data class LogData} 转换而来。
 */
public class LogData {

    @SerializedName("log")
    private final String log;

    public LogData(String log) {
        this.log = log;
    }

    public String getLog() {
        return log;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        LogData otherLogData = (LogData) other;
        return log != null ? log.equals(otherLogData.log) : otherLogData.log == null;
    }

    @Override
    public int hashCode() {
        return log != null ? log.hashCode() : 0;
    }

    @Override
    public String toString() {
        return "LogData(log=" + log + ")";
    }
}

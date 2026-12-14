package org.autojs.autojs.devplugin.message;

import com.google.gson.annotations.SerializedName;

/**
 * 由 Kotlin {@code data class Hello} 转换而来。
 */
public class Hello {

    @SerializedName("device_name")
    private final String deviceName;

    @SerializedName("app_version")
    private final String appVersion;

    @SerializedName("app_version_code")
    private final int appVersionCode;

    @SerializedName("client_version")
    private final int clientVersion;

    public Hello(String deviceName, String appVersion, int appVersionCode, int clientVersion) {
        this.deviceName = deviceName;
        this.appVersion = appVersion;
        this.appVersionCode = appVersionCode;
        this.clientVersion = clientVersion;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public String getAppVersion() {
        return appVersion;
    }

    public int getAppVersionCode() {
        return appVersionCode;
    }

    public int getClientVersion() {
        return clientVersion;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Hello otherHello = (Hello) other;
        if (appVersionCode != otherHello.appVersionCode) {
            return false;
        }
        if (clientVersion != otherHello.clientVersion) {
            return false;
        }
        if (appVersion != null ? !appVersion.equals(otherHello.appVersion) : otherHello.appVersion != null) {
            return false;
        }
        return deviceName != null ? deviceName.equals(otherHello.deviceName) : otherHello.deviceName == null;
    }

    @Override
    public int hashCode() {
        int result = deviceName != null ? deviceName.hashCode() : 0;
        result = 31 * result + (appVersion != null ? appVersion.hashCode() : 0);
        result = 31 * result + appVersionCode;
        result = 31 * result + clientVersion;
        return result;
    }

    @Override
    public String toString() {
        return "Hello(deviceName=" + deviceName + ", appVersion=" + appVersion
                + ", appVersionCode=" + appVersionCode + ", clientVersion=" + clientVersion + ")";
    }
}

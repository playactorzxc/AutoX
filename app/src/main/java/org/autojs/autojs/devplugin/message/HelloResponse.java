package org.autojs.autojs.devplugin.message;

import com.google.gson.annotations.SerializedName;

/**
 * 由 Kotlin {@code data class HelloResponse} 转换而来。
 */
public class HelloResponse {

    @SerializedName("data")
    private final String data;

    @SerializedName("debug")
    private final boolean debug;

    @SerializedName("message_id")
    private final String messageId;

    @SerializedName("type")
    private final String type;

    @SerializedName("version")
    private final String version;

    public HelloResponse(String data, boolean debug, String messageId, String type, String version) {
        this.data = data;
        this.debug = debug;
        this.messageId = messageId;
        this.type = type;
        this.version = version;
    }

    /**
     * 等价于 Kotlin 默认参数 {@code version: String? = "0"}。
     */
    public HelloResponse(String data, boolean debug, String messageId, String type) {
        this(data, debug, messageId, type, "0");
    }

    public String getData() {
        return data;
    }

    public boolean getDebug() {
        return debug;
    }

    public String getMessageId() {
        return messageId;
    }

    public String getType() {
        return type;
    }

    public String getVersion() {
        return version;
    }

    /**
     * 等价于 Kotlin {@code version?.replace(".", "")?.toLongOrNull() ?: -1L}。
     */
    public long versionCode() {
        if (version == null) {
            return -1L;
        }
        try {
            return Long.parseLong(version.replace(".", ""));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        HelloResponse otherResponse = (HelloResponse) other;
        if (debug != otherResponse.debug) {
            return false;
        }
        if (data != null ? !data.equals(otherResponse.data) : otherResponse.data != null) {
            return false;
        }
        if (messageId != null ? !messageId.equals(otherResponse.messageId) : otherResponse.messageId != null) {
            return false;
        }
        if (type != null ? !type.equals(otherResponse.type) : otherResponse.type != null) {
            return false;
        }
        return version != null ? version.equals(otherResponse.version) : otherResponse.version == null;
    }

    @Override
    public int hashCode() {
        int result = data != null ? data.hashCode() : 0;
        result = 31 * result + (debug ? 1 : 0);
        result = 31 * result + (messageId != null ? messageId.hashCode() : 0);
        result = 31 * result + (type != null ? type.hashCode() : 0);
        result = 31 * result + (version != null ? version.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "HelloResponse(data=" + data + ", debug=" + debug + ", messageId=" + messageId
                + ", type=" + type + ", version=" + version + ")";
    }
}

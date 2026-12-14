package org.autojs.autojs.devplugin.message;

import com.google.gson.annotations.SerializedName;

/**
 * 由 Kotlin {@code data class Message} 转换而来。
 */
public class Message {

    @SerializedName("type")
    private final String type;

    @SerializedName("data")
    private final Object data;

    public Message(String type, Object data) {
        this.type = type;
        this.data = data;
    }

    public String getType() {
        return type;
    }

    public Object getData() {
        return data;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Message otherMessage = (Message) other;
        if (type != null ? !type.equals(otherMessage.type) : otherMessage.type != null) {
            return false;
        }
        return data != null ? data.equals(otherMessage.data) : otherMessage.data == null;
    }

    @Override
    public int hashCode() {
        int result = type != null ? type.hashCode() : 0;
        result = 31 * result + (data != null ? data.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "Message(type=" + type + ", data=" + data + ")";
    }
}

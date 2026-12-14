package org.autojs.autojs.devplugin;

import java.util.Arrays;

/**
 * 由 Kotlin {@code data class Bytes} 转换而来。
 *
 * <p>字段名保持不变；{@code timestamp} 保留 Kotlin 默认参数 {@code System.currentTimeMillis()}，
 * 即提供 {@link #Bytes(String, byte[])} 与 {@link #Bytes(String, byte[], long)} 两个构造器。</p>
 */
public class Bytes {

    private final String md5;

    private final byte[] bytes;

    private final long timestamp;

    public Bytes(String md5, byte[] bytes) {
        this(md5, bytes, System.currentTimeMillis());
    }

    public Bytes(String md5, byte[] bytes, long timestamp) {
        this.md5 = md5;
        this.bytes = bytes;
        this.timestamp = timestamp;
    }

    public String getMd5() {
        return md5;
    }

    public byte[] getBytes() {
        return bytes;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Bytes otherBytes = (Bytes) other;
        if (!md5.equals(otherBytes.md5)) {
            return false;
        }
        if (!Arrays.equals(bytes, otherBytes.bytes)) {
            return false;
        }
        return timestamp == otherBytes.timestamp;
    }

    @Override
    public int hashCode() {
        int result = md5.hashCode();
        result = 31 * result + Arrays.hashCode(bytes);
        result = 31 * result + Long.hashCode(timestamp);
        return result;
    }

    @Override
    public String toString() {
        return "Bytes(md5=" + md5 + ", bytes=" + bytes + ", timestamp=" + timestamp + ")";
    }
}

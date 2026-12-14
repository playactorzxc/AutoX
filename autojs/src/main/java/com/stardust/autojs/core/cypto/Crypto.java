package com.stardust.autojs.core.cypto;

/**
 * 等价于 Kotlin 的 {@code object Crypto}，成员带 {@code @JvmStatic}，因此在 Java 侧保持为静态方法。
 */
public final class Crypto {

    public static final Crypto INSTANCE = new Crypto();

    private Crypto() {
    }

    public static byte[] fromHex(String paramString) {
        check(paramString.length() % 2 == 0, "Must have an even length");
        int size = paramString.length() / 2;
        byte[] result = new byte[size];
        for (int i = 0; i < size; i++) {
            result[i] = (byte) Integer.parseInt(paramString.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }

    public static String toHex(byte[] paramArrayOfByte) {
        StringBuilder builder = new StringBuilder(paramArrayOfByte.length * 2);
        for (byte eachByte : paramArrayOfByte) {
            builder.append(String.format("%02x", eachByte));
        }
        return builder.toString();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}

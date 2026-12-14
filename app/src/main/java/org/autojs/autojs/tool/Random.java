package org.autojs.autojs.tool;

/**
 * 原 Kotlin 顶层函数所在文件，转换后生成与文件名同名的静态类。
 */
public final class Random {

    private Random() {
    }

    public static String getRandomString(int length) {
        java.util.Random random = new java.util.Random();
        StringBuilder stringBuilder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            stringBuilder.append((char) ('a' + random.nextInt(26)));
        }
        return stringBuilder.toString();
    }

    public static void main() {
        int length = 10;

        String randomString = getRandomString(length);

        System.out.println(randomString);        // SamSU712JQ
    }
}

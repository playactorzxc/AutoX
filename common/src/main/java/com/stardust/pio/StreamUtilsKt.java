package com.stardust.pio;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 由 Kotlin 顶层文件 {@code StreamUtils.kt} 转换而来。
 * <p>
 * Kotlin 顶层扩展函数编译后位于文件类 {@code com.stardust.pio.StreamUtilsKt} 中，接收者作为第一个参数。
 */
public final class StreamUtilsKt {

    private StreamUtilsKt() {
    }

    public static void copyToAndClose(InputStream input, OutputStream out) {
        try (InputStream in = input; OutputStream o = out) {
            copyTo(in, o);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * 等价于 Kotlin {@code InputStream.copyTo(out)}（默认 8KB 缓冲，不关闭流）。
     */
    public static void copyTo(InputStream input, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }
}

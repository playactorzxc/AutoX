package com.stardust.io;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 由 Kotlin {@code object Zip} 转换而来。
 * 原 object 成员均标注 {@code @JvmStatic}，故保持为 static 方法，并保留 {@code INSTANCE}。
 */
public final class Zip {

    public static final Zip INSTANCE = new Zip();

    private Zip() {
    }

    public static void unzip(InputStream stream, File dir) {
        try {
            ZipInputStream zis = new ZipInputStream(stream);
            try {
                ZipEntry z;
                while ((z = zis.getNextEntry()) != null) {
                    ZipEntry entry = z;
                    File file = new File(dir, entry.getName());
                    if (entry.isDirectory()) {
                        file.mkdirs();
                    } else {
                        File parentFile = file.getParentFile();
                        if (parentFile != null && !parentFile.exists()) {
                            parentFile.mkdirs();
                        }
                        OutputStream fos = new FileOutputStream(file);
                        try {
                            copyTo(zis, fos);
                            zis.closeEntry();
                        } finally {
                            fos.close();
                        }
                    }
                }
            } finally {
                zis.close();
            }
        } catch (java.io.IOException e) {
            throw new com.stardust.pio.UncheckedIOException(e);
        }
    }

    public static void unzip(File zipFile, File dir) {
        try {
            unzip(new FileInputStream(zipFile), dir);
        } catch (java.io.IOException e) {
            throw new com.stardust.pio.UncheckedIOException(e);
        }
    }

    /**
     * 等价于 Kotlin {@code InputStream.copyTo(out)}（默认 8KB 缓冲，不关闭流）。
     */
    private static void copyTo(InputStream input, OutputStream out) throws java.io.IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }
}

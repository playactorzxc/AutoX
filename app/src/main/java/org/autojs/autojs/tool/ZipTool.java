package org.autojs.autojs.tool;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 原 Kotlin 顶层函数所在文件，转换后生成与文件名同名的静态类。
 */
public final class ZipTool {

    private ZipTool() {
    }

    public static void unzip(File fromFile, File newDir, String unzipPath) throws IOException {
        String unzipPath1 = unzipPath;
        if (!unzipPath1.endsWith("/")) {
            unzipPath1 = unzipPath1 + "/";
        }
        if (!newDir.exists()) {
            newDir.mkdirs();
        }
        ZipEntry z = null;
        try (ZipInputStream input = new ZipInputStream(new FileInputStream(fromFile))) {
            while ((z = input.getNextEntry()) != null) {
                ZipEntry zipEntry = z;
                if (!zipEntry.isDirectory() && zipEntry.getName().startsWith(unzipPath1)) {
                    File f = new File(newDir, zipEntry.getName().replaceAll("^" + unzipPath1, ""));
                    File parentFile = f.getParentFile();
                    if (parentFile != null && !parentFile.exists()) {
                        parentFile.mkdirs();
                    }
                    try (OutputStream out = new FileOutputStream(f)) {
                        copy(input, out);
                    }
                }
            }
        }
    }

    private static void copy(InputStream input, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int len;
        while ((len = input.read(buffer)) != -1) {
            out.write(buffer, 0, len);
        }
    }
}

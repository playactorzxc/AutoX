package org.autojs.autojs.tool;

import android.content.Context;
import android.net.Uri;
import android.os.Build;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 原 Kotlin 顶层扩展函数所在文件，转换后生成与文件名同名的静态类。
 */
public final class UriTool {

    private UriTool() {
    }

    /**
     * 原 Kotlin 扩展函数 {@code fun Uri.copyTo(context: Context, file: File)}
     */
    public static void copyTo(Uri uri, Context context, File file) throws IOException {
        InputStream input = context.getContentResolver().openInputStream(uri);
        if (input == null) {
            return;
        }
        try (InputStream in = input; OutputStream out = new FileOutputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        }
    }

    /**
     * 原 Kotlin 扩展函数 {@code fun File.toContentUri(context: Context): Uri}
     */
    public static Uri toContentUri(File file, Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
        } else {
            return Uri.fromFile(file);
        }
    }

    public static Uri parseUriOrNull(String uriString) {
        return uriString.matches("^.+://.+$") ? Uri.parse(uriString) : null;
    }
}

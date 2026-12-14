package com.baidu.paddle.lite.demo.ocr;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.media.ExifInterface;
import android.os.Environment;
import android.util.Base64;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 由 Kotlin {@code object Utils} 转换而来。
 * 原 object 成员均未标注 {@code @JvmStatic}，故保持为实例方法，并保留 {@code INSTANCE}。
 */
public final class Utils {

    public static final Utils INSTANCE = new Utils();

    private static final String TAG = "Utils";

    private Utils() {
    }

    private void copyFileFromAssets(Context appCtx, String srcPath, String dstPath) {
        if (srcPath.isEmpty() || dstPath.isEmpty()) {
            return;
        }
        try (InputStream input = appCtx.getAssets().open(srcPath)) {
            try (OutputStream out = new FileOutputStream(dstPath)) {
                copyTo(input, out);
            }
        } catch (java.io.IOException e) {
            // paddleocr 模块不依赖 common 模块，无法复用 com.stardust.pio.UncheckedIOException
            throw new RuntimeException(e);
        }
    }

    public void copyDirectoryFromAssets(Context appCtx, String srcDir, String dstDir) {
        if (srcDir.isEmpty() || dstDir.isEmpty()) {
            return;
        }
        try {
            File dst = new File(dstDir);
            if (!dst.exists()) {
                dst.mkdirs();
            }
            //             for (String fileName : appCtx.getAssets().list(srcDir)) {
//                 String srcSubPath = srcDir + File.separator + fileName;
//                 String dstSubPath = dstDir + File.separator + fileName;
//                 if (new File(srcSubPath).isDirectory()) {
//                     copyDirectoryFromAssets(appCtx, srcSubPath, dstSubPath);
//                 } else {
//                     copyFileFromAssets(appCtx, srcSubPath, dstSubPath);
//                 }
//             }
            // 由于存在Assets路径获取失败导致找不到模型的bug，这里直接使用完整路径进行复制
            String srcSubPath = srcDir + File.separator + "ch_ppocr_mobile_v2.0_cls_opt.nb";
            String dstSubPath = dstDir + File.separator + "ch_ppocr_mobile_v2.0_cls_opt.nb";
            copyFileFromAssets(appCtx, srcSubPath, dstSubPath);
            srcSubPath = srcDir + File.separator + "ch_ppocr_mobile_v2.0_det_opt.nb";
            dstSubPath = dstDir + File.separator + "ch_ppocr_mobile_v2.0_det_opt.nb";
            copyFileFromAssets(appCtx, srcSubPath, dstSubPath);
            srcSubPath = srcDir + File.separator + "ch_ppocr_mobile_v2.0_rec_opt.nb";
            dstSubPath = dstDir + File.separator + "ch_ppocr_mobile_v2.0_rec_opt.nb";
            copyFileFromAssets(appCtx, srcSubPath, dstSubPath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public float[] parseFloatsFromString(String string, String delimiter) {
        String[] pieces = splitLiteral(trimSpaces(string).toLowerCase(Locale.getDefault()), delimiter);
        float[] floats = new float[pieces.length];
        for (int i = 0; i < pieces.length; i++) {
            floats[i] = Float.parseFloat(trimSpaces(pieces[i]));
        }
        return floats;
    }

    public long[] parseLongsFromString(String string, String delimiter) {
        String[] pieces = splitLiteral(trimSpaces(string).toLowerCase(Locale.getDefault()), delimiter);
        long[] longs = new long[pieces.length];
        for (int i = 0; i < pieces.length; i++) {
            longs[i] = Long.parseLong(trimSpaces(pieces[i]));
        }
        return longs;
    }

    public String getSDCardDirectory() {
        return Environment.getExternalStorageDirectory().getAbsolutePath();
    }

    // String hardware = android.os.Build.HARDWARE;
    // return hardware.equalsIgnoreCase("kirin810") || hardware.equalsIgnoreCase("kirin990");
    public boolean isSupportedNPU() {
        return false;
    }

    // String hardware = android.os.Build.HARDWARE;
    // return hardware.equalsIgnoreCase("kirin810") || hardware.equalsIgnoreCase("kirin990");
    public Bitmap resizeWithStep(Bitmap bitmap, int maxLength, int step) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int maxWH = Math.max(width, height);
        float ratio = 1f;
        int newWidth = width;
        int newHeight = height;
        if (maxWH > maxLength) {
            ratio = maxLength * 1.0f / maxWH;
            newWidth = (int) Math.floor((ratio * width));
            newHeight = (int) Math.floor((ratio * height));
        }
        newWidth -= newWidth % step;
        if (newWidth == 0) {
            newWidth = step;
        }
        newHeight -= newHeight % step;
        if (newHeight == 0) {
            newHeight = step;
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
    }

    public Bitmap rotateBitmap(Bitmap bitmap, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_NORMAL:
                return bitmap;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.setScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.setRotate(180f);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.setRotate(180f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.setRotate(90f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.setRotate(90f);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.setRotate(-90f);
                matrix.postScale(-1f, 1f);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.setRotate(-90f);
                break;
            default:
                return bitmap;
        }
        try {
            Bitmap bmRotated =
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            bitmap.recycle();
            return bmRotated;
        } catch (OutOfMemoryError e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 等价于 Kotlin {@code CharSequence.trim { it <= ' ' }}：去掉首尾所有 &lt;= 空格 的字符。
     */
    static String trimSpaces(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && value.charAt(start) <= ' ') {
            start++;
        }
        while (end > start && value.charAt(end - 1) <= ' ') {
            end--;
        }
        return value.substring(start, end);
    }

    /**
     * 等价于 Kotlin {@code String.split(delimiter)}（按字面量分隔，保留尾部空串）。
     */
    static String[] splitLiteral(String value, String delimiter) {
        if (delimiter == null) {
            throw new NullPointerException("delimiter must not be null");
        }
        List<String> parts = new ArrayList<String>();
        if (delimiter.isEmpty()) {
            for (int i = 0; i < value.length(); i++) {
                parts.add(String.valueOf(value.charAt(i)));
            }
            return parts.toArray(new String[0]);
        }
        int start = 0;
        int index;
        while ((index = value.indexOf(delimiter, start)) != -1) {
            parts.add(value.substring(start, index));
            start = index + delimiter.length();
        }
        parts.add(value.substring(start));
        return parts.toArray(new String[0]);
    }

    /**
     * 等价于 Kotlin {@code InputStream.copyTo(out)}（默认 8KB 缓冲，不关闭流）。
     */
    static void copyTo(InputStream input, OutputStream out) throws java.io.IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }
}

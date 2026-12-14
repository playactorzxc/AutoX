package com.stardust.pio;

import android.content.Context;
import android.content.res.AssetManager;
import android.os.Environment;
import android.util.Log;

import com.stardust.util.Func1;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Created by Stardust on 2017/4/1.
 * <p>
 * 由 Kotlin {@code object PFiles} 转换而来。
 * 原 object 成员均标注 {@code @JvmStatic} / {@code @JvmField}，故保持为 static 成员，并保留 {@code INSTANCE}。
 */
public final class PFiles {

    private static final String TAG = "PFiles";
    public static final int DEFAULT_BUFFER_SIZE = 8192;

    public static final String DEFAULT_ENCODING = Charset.defaultCharset().name();

    public static final PFiles INSTANCE = new PFiles();

    private PFiles() {
    }

    public static PFileInterface open(String path, String mode, String encoding, int bufferSize) {
        switch (mode) {
            case "r":
                return new PReadableTextFile(path, encoding, bufferSize);
            case "w":
                return new PWritableTextFile(path, encoding, bufferSize, false);
            case "a":
                return new PWritableTextFile(path, encoding, bufferSize, true);
            default:
                return null;
        }
    }

    public static PFileInterface open(String path, String mode, String encoding) {
        return open(path, mode, encoding, DEFAULT_BUFFER_SIZE);
    }

    public static PFileInterface open(String path, String mode) {
        return open(path, mode, DEFAULT_ENCODING, DEFAULT_BUFFER_SIZE);
    }

    public static PFileInterface open(String path) {
        return open(path, "r", DEFAULT_ENCODING, DEFAULT_BUFFER_SIZE);
    }

    public static boolean create(String path) {
        File f = new File(path);
        if (f.exists()) {
            return true;
        }
        if (path.endsWith(File.separator)) {
            return f.mkdir();
        } else {
            try {
                return f.createNewFile();
            } catch (IOException e) {
                return false;
            }
        }
    }

    public static boolean createIfNotExists(String path) {
        ensureDir(path);
        File file = new File(path);
        if (!file.exists()) {
            try {
                return file.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public static boolean createWithDirs(String path) {
        return createIfNotExists(path);
    }

    public static boolean exists(String path) {
        return new File(path).exists();
    }

    public static boolean ensureDir(String path) {
        int i = path.lastIndexOf("\\");
        if (i < 0) {
            i = path.lastIndexOf("/");
        }
        if (i >= 0) {
            String folder = path.substring(0, i);
            File file = new File(folder);
            return file.exists() ? true : file.mkdirs();
        } else {
            return false;
        }
    }

    public static String read(String path, String encoding) {
        return read(new File(path), encoding);
    }

    public static String read(String path) {
        return read(new File(path));
    }

    public static String read(File file) {
        return readFileText(file, StandardCharsets.UTF_8);
    }

    public static String read(File file, String encoding) {
        return readFileText(file, Charset.forName(encoding));
    }

    public static String read(InputStream input, String encoding) {
        Reader reader = new InputStreamReader(input, Charset.forName(encoding));
        try {
            return readAll(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            try {
                reader.close();
            } catch (IOException ignored) {
                // 与 Kotlin use{} 语义一致：关闭失败不覆盖主异常
            }
        }
    }

    public static String read(InputStream inputStream) {
        return read(inputStream, "utf-8");
    }

    public static byte[] readBytes(InputStream input) {
        try (InputStream in = input) {
            java.io.ByteArrayOutputStream buffer =
                    new java.io.ByteArrayOutputStream(Math.max(DEFAULT_BUFFER_SIZE, in.available()));
            StreamUtilsKt.copyTo(in, buffer);
            return buffer.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static boolean copyRaw(Context context, int rawId, String path) {
        InputStream input = context.getResources().openRawResource(rawId);
        return copyStream(input, path);
    }

    public static boolean copyStream(InputStream input, String path) {
        if (!ensureDir(path)) {
            return false;
        }
        File file = new File(path);
        if (!file.exists()) {
            try {
                if (!file.createNewFile()) {
                    return false;
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        try {
            StreamUtilsKt.copyToAndClose(input, new FileOutputStream(file));
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
        return true;
    }

    public static void write(InputStream input, OutputStream out) {
        write(input, out, true);
    }

    public static void write(InputStream input, OutputStream out, boolean close) {
        try {
            if (close) {
                StreamUtilsKt.copyToAndClose(input, out);
            } else {
                StreamUtilsKt.copyTo(input, out);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void write(String path, String text) {
        writeFileText(new File(path), text, StandardCharsets.UTF_8);
    }

    public static void write(String path, String text, String encoding) {
        writeFileText(new File(path), text, Charset.forName(encoding));
    }

    public static void write(File file, String text) {
        writeFileText(file, text, StandardCharsets.UTF_8);
    }

    public static void write(OutputStream fileOutputStream, String text) {
        write(fileOutputStream, text, "utf-8");
    }

    public static void write(OutputStream outputStream, String text, String encoding) {
        try (OutputStream os = outputStream) {
            os.write(text.getBytes(Charset.forName(encoding)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void append(String path, String text) {
        create(path);
        try {
            write(new FileOutputStream(path, true), text);
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void append(String path, String text, String encoding) {
        create(path);
        appendFileText(new File(path), text, Charset.forName(encoding));
    }

    public static void writeBytes(OutputStream outputStream, byte[] bytes) {
        try (OutputStream os = outputStream) {
            os.write(bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void appendBytes(String path, byte[] bytes) {
        create(path);
        writeFileBytes(new File(path), bytes);
    }

    public static void writeBytes(String path, byte[] bytes) {
        writeFileBytes(new File(path), bytes);
    }

    public static boolean copy(String pathFrom, String pathTo) {
        try {
            return copyStream(new FileInputStream(pathFrom), pathTo);
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static boolean copyAsset(Context context, String assetFile, String path) {
        try {
            return copyStream(context.getAssets().open(assetFile), path);
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static void copyAssetDir(AssetManager manager, String assetsDir, String toDir, String[] list)
            throws IOException {
        String[] list1 = list;
        new File(toDir).mkdirs();
        if (list1 == null) {
            list1 = manager.list(assetsDir);
        }
        if (list1 == null) {
            throw new IOException("not a directory: " + assetsDir);
        }
        for (String file : list1) {
            if (file.isEmpty()) {
                continue;
            }
            String fullAssetsPath = join(assetsDir, file);
            String[] children = manager.list(fullAssetsPath);
            if (children == null || children.length == 0) {
                //空目录会报错，所以加 try catch
                try (InputStream in = manager.open(fullAssetsPath)) {
                    copyStream(in, join(toDir, file));
                } catch (FileNotFoundException e) {
                    Log.e(TAG, e.getMessage() + " is a directory", e);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                copyAssetDir(manager, fullAssetsPath, join(toDir, file), children);
            }
        }
    }

    public static String renameWithoutExtensionAndReturnNewPath(String path, String newName) {
        File file = new File(path);
        File newFile = new File(file.getParent(), newName + "." + getExtension(file.getName()));
        file.renameTo(newFile);
        return newFile.getAbsolutePath();
    }

    public static boolean renameWithoutExtension(String path, String newName) {
        File file = new File(path);
        File newFile = new File(file.getParent(), newName + "." + getExtension(file.getName()));
        return file.renameTo(newFile);
    }

    public static boolean rename(String path, String newName) {
        File f = new File(path);
        return f.renameTo(new File(f.getParent(), newName));
    }

    public static boolean move(String path, String newPath) {
        File f = new File(path);
        return f.renameTo(new File(newPath));
    }

    public static String getExtension(String fileName) {
        int i = fileName.lastIndexOf('.');
        return (i < 0 || i + 1 >= fileName.length() - 1) ? "" : fileName.substring(i + 1);
    }

    public static String generateNotExistingPath(String path, String extension) {
        if (!new File(path + extension).exists()) {
            return path + extension;
        }
        int i = 0;
        while (true) {
            String pathI = path + "(" + i + ")" + extension;
            if (!new File(pathI).exists()) {
                return pathI;
            }
            i++;
        }
    }

    public static String getName(String filePath) {
        String filePath1 = filePath.replace('\\', '/');
        return new File(filePath1).getName();
    }

    public static String getNameWithoutExtension(String filePath) {
        String fileName = getName(filePath);
        int b = fileName.lastIndexOf('.');
        if (b < 0) {
            b = fileName.length();
        }
        fileName = fileName.substring(0, b);
        return fileName;
    }

    public static File copyAssetToTmpFile(Context context, String path) {
        String extension = "." + getExtension(path);
        String name = getNameWithoutExtension(path);
        if (name.length() < 5) {
            name += name.hashCode();
        }
        File tmpFile;
        try {
            tmpFile = File.createTempFile(name, extension, context.getCacheDir());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        copyAsset(context, path, tmpFile.getPath());
        return tmpFile;
    }

    public static boolean deleteRecursively(File file) {
        if (file.isFile()) {
            return file.delete();
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                if (!deleteRecursively(child)) {
                    return false;
                }
            }
        }
        return file.delete();
    }

    public static boolean deleteFilesOfDir(File dir) {
        if (!dir.isDirectory()) {
            throw new IllegalArgumentException("not a directory: " + dir);
        }
        File[] children = dir.listFiles();
        if (children != null) {
            for (File child : children) {
                if (!deleteRecursively(child)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean remove(String path) {
        return new File(path).delete();
    }

    public static boolean removeDir(String path) {
        return deleteRecursively(new File(path));
    }

    public static String getSdcardPath() {
        return Environment.getExternalStorageDirectory().getPath();
    }

    public static String readAsset(AssetManager assets, String path) {
        try {
            return read(assets.open(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String[] listDir(String path) {
        File file = new File(path);
        String[] list = file.list();
        return list != null ? list : new String[0];
    }

    public static String[] listDir(String path, Func1<String, Boolean> filter) {
        File file = new File(path);
        String[] list = file.list((dir, name) -> Boolean.TRUE.equals(filter.call(name)));
        return list != null ? list : new String[0];
    }

    public static boolean isFile(String path) {
        return new File(path).isFile();
    }

    public static boolean isDir(String path) {
        return new File(path).isDirectory();
    }

    public static boolean isEmptyDir(String path) {
        File file = new File(path);
        String[] list = file.list();
        return file.isDirectory() && (list == null || list.length == 0);
    }

    public static String join(String base, String... paths) {
        File file = new File(base);
        for (String path : paths) {
            file = new File(file, path);
        }
        return file.getPath();
    }

    public static String getHumanReadableSize(long bytes) {
        long unit = 1024;
        if (bytes < unit) {
            return bytes + " B";
        }
        int exp = (int) (Math.log((double) bytes) / Math.log((double) unit));
        String pre = "KMGTPE".substring(exp - 1, exp);
        return String.format(
                Locale.getDefault(),
                "%.1f %sB",
                bytes / Math.pow((double) unit, (double) exp),
                pre
        );
    }

    public static String getSimplifiedPath(String path) {
        String sdcard = Environment.getExternalStorageDirectory().getPath();
        if (path.startsWith(sdcard)) {
            return path.substring(sdcard.length());
        }
        return path;
    }

    public static byte[] readBytes(String path) {
        try {
            return readBytes(new FileInputStream(path));
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void closeSilently(Closeable closeable) {
        try {
            closeable.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * 等价于 Kotlin {@code File.readText(charset)}。
     */
    private static String readFileText(File file, Charset charset) {
        try (InputStream in = new FileInputStream(file)) {
            Reader reader = new InputStreamReader(in, charset);
            return readAll(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * 等价于 Kotlin {@code File.writeText(text, charset)}（默认 UTF-8，自动创建父目录）。
     */
    private static void writeFileText(File file, String text, Charset charset) {
        writeFileBytes(file, text.getBytes(charset));
    }

    /**
     * 等价于 Kotlin {@code File.writeBytes(array)}（自动创建父目录，覆盖写）。
     */
    private static void writeFileBytes(File file, byte[] bytes) {
        if (file.exists() && file.isDirectory()) {
            throw new IllegalArgumentException("File '" + file + "' exists but is a directory");
        }
        if (!file.exists()) {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new UncheckedIOException(new IOException("Failed to create parent directory '" + parent + "'"));
            }
            try {
                if (!file.createNewFile()) {
                    throw new UncheckedIOException(new IOException("Failed to create file '" + file + "'"));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * 等价于 Kotlin {@code File.appendText(text, charset)}（自动创建父目录，追加写）。
     */
    private static void appendFileText(File file, String text, Charset charset) {
        if (file.exists() && file.isDirectory()) {
            throw new IllegalArgumentException("File '" + file + "' exists but is a directory");
        }
        if (!file.exists()) {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new UncheckedIOException(new IOException("Failed to create parent directory '" + parent + "'"));
            }
            try {
                if (!file.createNewFile()) {
                    throw new UncheckedIOException(new IOException("Failed to create file '" + file + "'"));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        try (OutputStream out = new FileOutputStream(file, true)) {
            out.write(text.getBytes(charset));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * 等价于 Kotlin {@code Reader.readText()}。
     */
    private static String readAll(Reader reader) throws IOException {
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[8192];
        int read;
        while ((read = reader.read(buffer)) != -1) {
            sb.append(buffer, 0, read);
        }
        return sb.toString();
    }
}

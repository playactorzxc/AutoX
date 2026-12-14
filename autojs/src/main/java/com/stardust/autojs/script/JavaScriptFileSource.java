package com.stardust.autojs.script;

import com.stardust.pio.PFiles;
import com.stardust.pio.UncheckedIOException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * Created by Stardust on 2017/4/2.
 */
public class JavaScriptFileSource extends JavaScriptSource {

    private File file;
    private String mScript = null;
    private boolean mCustomsName = false;

    public JavaScriptFileSource(File file) {
        super(nameWithoutExtension(file));
        this.file = file;
    }

    public JavaScriptFileSource(String path) {
        this(new File(path));
    }

    public JavaScriptFileSource(String name, File file) {
        super(name);
        mCustomsName = true;
        this.file = file;
    }

    @Override
    protected int parseExecutionMode() {
        short flags = EncryptedScriptFileHeader.INSTANCE.getHeaderFlags(file);
        return flags == EncryptedScriptFileHeader.FLAG_INVALID_FILE
                ? super.parseExecutionMode()
                : (int) flags;
    }

    @Override
    public String getScript() {
        if (mScript == null) {
            mScript = PFiles.read(file);
        }
        return mScript;
    }

    @Override
    public Reader getScriptReader() {
        try {
            return new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
    }

    public File getFile() {
        return file;
    }

    @Override
    public String toString() {
        return mCustomsName ? super.toString() : file.toString();
    }

    /**
     * 等价于 kotlin.io 的 {@code File.nameWithoutExtension}：
     * {@code name.substringBeforeLast(".", name)}
     */
    static String nameWithoutExtension(File file) {
        String name = file.getName();
        int index = name.lastIndexOf('.');
        return index < 0 ? name : name.substring(0, index);
    }
}

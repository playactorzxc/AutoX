package com.stardust.autojs.script;

import com.stardust.pio.UncheckedIOException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Created by Stardust on 2017/8/2.
 */
public final class EncryptedScriptFileHeader {

    public static final short FLAG_INVALID_FILE = Short.MIN_VALUE;

    public static final short FLAG_EXECUTION_MODE_UI = 0x0001;
    public static final short FLAG_EXECUTION_MODE_AUTO = 0x0002;

    public static final int BLOCK_SIZE = 8;

    private static final byte[] BLOCK = new byte[]{0x77, 0x01, 0x17, 0x7F, 0x12, 0x12};

    public static final EncryptedScriptFileHeader INSTANCE = new EncryptedScriptFileHeader();

    private EncryptedScriptFileHeader() {
    }

    public short getHeaderFlags(File file) {
        byte[] bytes = new byte[BLOCK_SIZE];
        FileInputStream fis;
        try {
            fis = new FileInputStream(file);
        } catch (FileNotFoundException e) {
            throw new UncheckedIOException(e);
        }
        try {
            if (fis.read(bytes) < BLOCK_SIZE) {
                return FLAG_INVALID_FILE;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            try {
                fis.close();
            } catch (IOException ignored) {
                // ignore
            }
        }
        if (!isValidFile(bytes)) {
            return FLAG_INVALID_FILE;
        }
        return (short) (bytes[BLOCK.length] * 256 + bytes[BLOCK.length + 1]);
    }

    public boolean isValidFile(byte[] bytes) {
        for (int i = 0; i < BLOCK.length; i++) {
            if (bytes[i] != BLOCK[i]) {
                return false;
            }
        }
        return true;
    }

    public void writeHeader(OutputStream os, short flags) {
        try {
            os.write(BLOCK);
            int byte6 = flags / 256;
            int byte7 = flags % 256;
            os.write(byte6);
            os.write(byte7);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

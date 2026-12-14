package com.stardust.util;

import com.stardust.pio.StreamUtilsKt;
import com.stardust.pio.UncheckedIOException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 由 Kotlin {@code class AdvancedEncryptionStandard(private val key: ByteArray, private val initVector: String)} 转换而来。
 * <p>
 * 成员扩展函数 {@code InputStream.aesTo(...)} 在 Java 中表现为以接收者为第一个参数的实例方法。
 */
public class AdvancedEncryptionStandard {

    /**
     * 原 Kotlin {@code companion object}，按转换规约 §2 保留嵌套 Companion 并提供静态转发方法。
     */
    public static final class Companion {

        private static final String ALGORITHM = "AES";
        private static final String FULL_ALGORITHM = "AES/CBC/PKCS5Padding";

        private Companion() {
        }
    }

    public static final Companion Companion = new Companion();

    private static final String ALGORITHM = Companion.ALGORITHM;
    private static final String FULL_ALGORITHM = Companion.FULL_ALGORITHM;

    private final byte[] key;
    private final String initVector;

    public AdvancedEncryptionStandard(byte[] key, String initVector) {
        this.key = key;
        this.initVector = initVector;
    }

    /**
     * Encrypts the given plain text
     *
     * @param plainText The plain text to encrypt
     */
    public byte[] encrypt(byte[] plainText) throws Exception {
        Cipher cipher = getCipher(Cipher.ENCRYPT_MODE);
        return cipher.doFinal(plainText);
    }

    /**
     * Decrypts the given byte array
     *
     * @param cipherText The data to decrypt
     */
    public byte[] decrypt(byte[] cipherText, int start, int end) throws Exception {
        Cipher cipher = getCipher(Cipher.DECRYPT_MODE);
        return cipher.doFinal(cipherText, start, end - start);
    }

    /**
     * 等价于 Kotlin 默认参数 {@code start = 0, end = cipherText.size}。
     */
    public byte[] decrypt(byte[] cipherText) throws Exception {
        return decrypt(cipherText, 0, cipherText.length);
    }

    public void decrypt(File file, File newFile) {
        try {
            aesTo(new FileInputStream(file), new FileOutputStream(newFile), Cipher.DECRYPT_MODE, true);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void encrypt(File file, File newFile) {
        try {
            aesTo(new FileInputStream(file), new FileOutputStream(newFile), Cipher.ENCRYPT_MODE, true);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void decrypt(InputStream input, OutputStream out) {
        aesTo(input, out, Cipher.DECRYPT_MODE, false);
    }

    public void decrypt(InputStream input, OutputStream out, boolean close) {
        aesTo(input, out, Cipher.DECRYPT_MODE, close);
    }

    public void encrypt(InputStream input, OutputStream out) {
        aesTo(input, out, Cipher.ENCRYPT_MODE, false);
    }

    public void encrypt(InputStream input, OutputStream out, boolean close) {
        aesTo(input, out, Cipher.ENCRYPT_MODE, close);
    }

    public void aesTo(InputStream input, OutputStream out, int mode, boolean close) {
        if (close) {
            // Kotlin: this.use { input -> out.use { out -> aesTo(out, mode) } }
            // 即先关闭 out，再关闭 input
            try (InputStream in = input; OutputStream o = out) {
                aesTo(in, o, mode);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        } else {
            aesTo(input, out, mode);
        }
    }

    public void aesTo(InputStream input, OutputStream out, int mode) {
        Cipher cipher = getCipher(mode);
        try {
            StreamUtilsKt.copyTo(new CipherInputStream(input, cipher), out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Cipher getCipher(int mode) {
        try {
            SecretKeySpec secretKey = new SecretKeySpec(key, ALGORITHM);
            Cipher cipher = Cipher.getInstance(FULL_ALGORITHM);
            IvParameterSpec ivParameterSpec = new IvParameterSpec(initVector.getBytes(StandardCharsets.UTF_8));
            cipher.init(mode, secretKey, ivParameterSpec);
            return cipher;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}

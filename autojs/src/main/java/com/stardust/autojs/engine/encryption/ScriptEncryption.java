package com.stardust.autojs.engine.encryption;

import com.stardust.util.AdvancedEncryptionStandard;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/**
 * 等价于 Kotlin 的 {@code object ScriptEncryption}。
 * 非 {@code @JvmStatic} 的成员保持为实例方法，外部通过 {@link #INSTANCE} 访问。
 */
public final class ScriptEncryption {

    public static final ScriptEncryption INSTANCE = new ScriptEncryption();

    private String mKey = "";
    private String mInitVector = "";

    private ScriptEncryption() {
    }

    public String getMKey() {
        return mKey;
    }

    public void setMKey(String mKey) {
        this.mKey = mKey;
    }

    public String getMInitVector() {
        return mInitVector;
    }

    public void setMInitVector(String mInitVector) {
        this.mInitVector = mInitVector;
    }

    public byte[] decrypt(byte[] bytes, int start, int end) throws GeneralSecurityException {
        //        Log.d(TAG, "key: $mKey")
        //        Log.d(TAG, "iv: $mInitVector")
        try {
            return new AdvancedEncryptionStandard(mKey.getBytes(StandardCharsets.UTF_8), mInitVector)
                    .decrypt(bytes, start, end);
        } catch (GeneralSecurityException e) {
            // 与 Kotlin 一致：GeneralSecurityException 原样向上抛出
            throw e;
        } catch (Exception e) {
            throw new GeneralSecurityException(e);
        }
    }

    public byte[] decrypt(byte[] bytes, int start) throws GeneralSecurityException {
        return decrypt(bytes, start, bytes.length);
    }

    public byte[] decrypt(byte[] bytes) throws GeneralSecurityException {
        return decrypt(bytes, 0, bytes.length);
    }

    public String getTAG() {
        return ScriptEncryption.class.getSimpleName();
    }

}

package com.stardust.auojs.inrt.autojs;

import android.content.Context;

import com.stardust.autojs.engine.LoopBasedJavaScriptEngine;
import com.stardust.autojs.engine.encryption.ScriptEncryption;
import com.stardust.autojs.script.EncryptedScriptFileHeader;
import com.stardust.autojs.script.JavaScriptFileSource;
import com.stardust.autojs.script.ScriptSource;
import com.stardust.autojs.script.StringScriptSource;
import com.stardust.pio.PFiles;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/**
 * 由 Kotlin {@code class XJavaScriptEngine(context: Context) : LoopBasedJavaScriptEngine(context)} 转换而来。
 * <p>
 * 加密脚本的处理流程（读取字节 → 校验文件头 → AES 解密 → 以字符串脚本执行）与原 Kotlin 完全一致。
 */
public class XJavaScriptEngine extends LoopBasedJavaScriptEngine {

    public XJavaScriptEngine(Context context) {
        super(context);
    }

    @Override
    public void execute(ScriptSource source, ExecuteCallback callback) {
        if (source instanceof JavaScriptFileSource) {
            try {
                if (execute(((JavaScriptFileSource) source).getFile())) {
                    return;
                }
            } catch (Throwable e) {
                e.printStackTrace();
                return;
            }
        }
        super.execute(source, callback);
    }

    private boolean execute(File file) {
        byte[] bytes = PFiles.readBytes(file.getPath());
        if (!EncryptedScriptFileHeader.INSTANCE.isValidFile(bytes)) {
            return false;
        }
        try {
            super.execute(new StringScriptSource(file.getName(), decryptScript(bytes)));
        } catch (GeneralSecurityException e) {
            e.printStackTrace();
        }
        return true;
    }

    /**
     * 等价于 Kotlin 的 {@code String(ScriptEncryption.decrypt(bytes, EncryptedScriptFileHeader.BLOCK_SIZE))}。
     * <p>
     * 上游 autojs 模块的 {@code ScriptEncryption.decrypt} 已声明 {@code throws GeneralSecurityException}，
     * 因此这里保持同样的 checked exception 声明，原 Kotlin
     * {@code catch (e: GeneralSecurityException)} 的结构与语义不变。
     * Kotlin 的 {@code String(ByteArray)} 固定按 UTF-8 解码，此处同样显式指定 UTF-8。
     */
    private static String decryptScript(byte[] bytes) throws GeneralSecurityException {
        return new String(ScriptEncryption.INSTANCE.decrypt(bytes, EncryptedScriptFileHeader.BLOCK_SIZE),
                StandardCharsets.UTF_8);
    }
}

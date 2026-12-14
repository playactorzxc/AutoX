package org.autojs.autojs.devplugin;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;

import java.io.StringReader;

/**
 * 由 Kotlin {@code object JsonUtil} 转换而来。
 *
 * <p>Kotlin 中该 object 只含一个无参成员函数，按转换规约 §2 落地为同名静态类；
 * 原 object 成员没有 {@code @JvmStatic}，这里以 static 方法暴露，
 * Kotlin 侧调用点 {@code JsonUtil.dispatchJson(text)} 依然成立。</p>
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    public static JsonElement dispatchJson(String json) {
        try {
            JsonReader reader = new JsonReader(new StringReader(json));
            reader.setLenient(true);
            return JsonParser.parseReader(reader);
        } catch (JsonParseException e) {
            e.printStackTrace();
        }
        return null;
    }
}

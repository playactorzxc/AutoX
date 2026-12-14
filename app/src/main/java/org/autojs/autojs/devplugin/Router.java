package org.autojs.autojs.devplugin;

import android.util.Log;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Created by Stardust on 2017/5/11.
 *
 * <p>由 Kotlin {@code open class Router(val key: String) : Handler} 转换而来。
 * {@code handleInternal} 保持 protected open，子类 {@link RootRouter} 覆写。</p>
 */
public class Router implements Handler {

    private static final String LOG_TAG = "Router";

    private final Map<String, Handler> handlerMap = new HashMap<>();

    private final String key;

    public Router(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public Router handler(String value, Handler handler) {
        handlerMap.put(value, handler);
        return this;
    }

    @Override
    public boolean handle(JsonObject data) {
        Log.d(LOG_TAG, "handle: " + data);
        JsonElement key = data.get(this.key);
        if (key == null || !key.isJsonPrimitive()) {
            Log.w(LOG_TAG, "no such key: " + key);
            return false;
        }
        Handler handler = handlerMap.get(key.getAsString());
        return handleInternal(data, key.getAsString(), handler);
    }

    protected boolean handleInternal(JsonObject json, String key, Handler handler) {
        return handler != null && handler.handle(json);
    }

    public static class RootRouter extends Router {

        public RootRouter(String key) {
            super(key);
        }

        @Override
        protected boolean handleInternal(JsonObject json, String key, Handler handler) {
            JsonElement data = json.get("data");
            if (data == null || !data.isJsonObject()) {
                Log.w(LOG_TAG, "json has no object data: " + json);
                return false;
            }
            return handler != null && handler.handle(data.getAsJsonObject());
        }
    }

    /**
     * 保留 Kotlin {@code companion object} 的结构（成员均为 private，无对外可访问成员）。
     */
    public static final class Companion {

        private Companion() {
        }
    }
}

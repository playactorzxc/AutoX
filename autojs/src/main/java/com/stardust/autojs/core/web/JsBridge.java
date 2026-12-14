package com.stardust.autojs.core.web;

import android.os.Build;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.RequiresApi;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.Undefined;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import kotlin.Unit;
import kotlin.jvm.functions.Function2;

@RequiresApi(Build.VERSION_CODES.M)
public class JsBridge {

    public static final String WEBOBJECTNAME = "$autox";
    public static final String JAVABRIDGE = "AutoxJavaBridge";
    public static final String sdkPath = "web/autox.sdk.v1.js";
    public static final String LOG_TAG = "JsBridge";

    private final WebView webView;

    private final Map<String, Handle> handles = new HashMap<>();
    private final Map<Integer, Pos> callHandlerData = new HashMap<>();

    public JsBridge(WebView webView) {
        this.webView = webView;
        webView.addJavascriptInterface(new JsObject(), JAVABRIDGE);
    }

    public WebView getWebView() {
        return webView;
    }

    public JsBridge registerHandler(String event, BaseFunction handle) {
        handles.put(event, handle instanceof Handle ? (Handle) handle : new Handle(handle));
        return this;
    }

    public JsBridge removeHandler(String event) {
        handles.remove(event);
        return this;
    }

    public void callHandler(String event, String data, BaseFunction callBack) {
        Handle fn = callBack instanceof Handle ? (Handle) callBack
                : (callBack != null ? new Handle(callBack) : null);
        Pos pos = new Pos(getId(), event, data);
        callHandlerData.put(pos.getId(), pos);
        if (fn != null) {
            fn.setName("callBack");
            pos.setCallBackId(pos.getId());
            pos.setCallBack(fn);
        }
        String js = WEBOBJECTNAME + "._onCallHandler(" + pos.getId() + ")";
        evaluateJavascript(js, this.webView);
    }

    public void callHandler(String event, String data) {
        callHandler(event, data, null);
    }

    public void callHandler(String event) {
        callHandler(event, null, null);
    }

    private int getId() {
        int nextInt = java.util.concurrent.ThreadLocalRandom.current().nextInt();
        if (callHandlerData.containsKey(nextInt)) {
            return getId();
        }
        return nextInt;
    }

    public static class Handle extends BaseFunction implements Function2<String, Handle, Unit> {

        private BaseFunction jsFn = null;
        private Function2<String, Handle, Unit> ktFn = null;
        private String name = "handle";

        public Handle(BaseFunction jsFn) {
            this.jsFn = jsFn;
        }

        public Handle(Function2<String, Handle, Unit> ktFn) {
            this.ktFn = ktFn;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        @Override
        public Unit invoke(String p1, Handle p2) {
            if (ktFn != null) ktFn.invoke(p1, p2);
            if (jsFn != null) {
                Context cx = Context.getCurrentContext();
                try {
                    Context context = cx != null ? cx : Context.enter();
                    Scriptable scope = jsFn.getParentScope();
                    Object[] args = new Object[]{
                            Context.javaToJS(p1, scope),
                            Context.javaToJS(p2, scope)
                    };
                    jsFn.call(context, scope, Undefined.SCRIPTABLE_UNDEFINED, args);
                } finally {
                    if (cx == null) Context.exit();
                }
            }
            return Unit.INSTANCE;
        }

        public void invokeToMainThread(String p1, Handle p2) {
            Looper.getMainLooper().getQueue().addIdleHandler(new android.os.MessageQueue.IdleHandler() {
                @Override
                public boolean queueIdle() {
                    invoke(p1, p2);
                    return false;
                }
            });
        }

        @Override
        public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
            Object[] arr = args;
            String data = "";
            BaseFunction fn = null;
            if (arr != null && arr.length > 0 && arr[0] instanceof String) {
                data = (String) arr[0];
            }
            if (arr != null && arr.length > 1 && arr[1] instanceof BaseFunction) {
                fn = (BaseFunction) arr[1];
            }
            if (ktFn != null) {
                ktFn.invoke(data, fn != null ? new Handle(fn) : null);
            }
            if (jsFn != null) {
                jsFn.call(cx, scope, thisObj, args);
            }
            return null;
        }

        @Override
        public String getFunctionName() {
            return name;
        }

        @Override
        public int getArity() {
            return 1;
        }

        @Override
        public int getLength() {
            return 1;
        }
    }

    public class JsObject {

        private final Map<Integer, Object> callBackData = new HashMap<>();

        @JavascriptInterface
        //web调用安卓
        public void callHandle(String reqData) {
            Pos pos = getGson().fromJson(reqData, Pos.class);
            Log.i(LOG_TAG, "onHandle: " + pos.getEvent());
            Handle handler = handles.get(pos.getEvent());
            final Handle callBack;
            if (pos.getCallBackId() != null) {
                final int callBackId = pos.getCallBackId();
                final int cbId = callBackId;
                callBack = new Handle((data, ignored) -> {
                    final String payload = data;
                    callBackData.put(cbId, new Object() {
                        public final String data = payload;
                        public final Integer callBackId = cbId;
                    });
                    String js = WEBOBJECTNAME + "._onCallBack(" + cbId + ")";
                    evaluateJavascript(js, webView);
                    return Unit.INSTANCE;
                });
            } else {
                callBack = null;
            }
            if (handler != null) handler.setName("callBack");
            if (handler != null) handler.invokeToMainThread(pos.getData(), callBack);
        }

        @JavascriptInterface
        public String getCallBackData(int id) {
            Object data = callBackData.get(id);
            callBackData.remove(id);
            return new Gson().toJson(data);
        }

        @JavascriptInterface
        public void callBack(int callBackId, String data) {
            Handle callBack = callHandlerData.get(callBackId) != null
                    ? callHandlerData.get(callBackId).getCallBack() : null;
            callHandlerData.remove(callBackId);
            if (callBack != null) callBack.invokeToMainThread(data, null);
        }

        @JavascriptInterface
        public String getCallHandlerData(int id) {
            Pos pos = callHandlerData.get(id);
            if (pos != null && pos.getCallBack() == null) {
                callHandlerData.remove(id);
            }
            return getGson().toJson(pos);
        }
    }

    public static class Pos {

        @Expose
        private final int id;
        @Expose
        private final String event;
        @Expose
        private String data;
        @Expose
        private Integer callBackId = null;
        @Expose(serialize = false, deserialize = false)
        private Handle callBack = null;

        public Pos(int id, String event, String data) {
            this.id = id;
            this.event = event;
            this.data = data;
        }

        public int getId() {
            return id;
        }

        public String getEvent() {
            return event;
        }

        public String getData() {
            return data;
        }

        public void setData(String data) {
            this.data = data;
        }

        public Integer getCallBackId() {
            return callBackId;
        }

        public void setCallBackId(Integer callBackId) {
            this.callBackId = callBackId;
        }

        public Handle getCallBack() {
            return callBack;
        }

        public void setCallBack(Handle callBack) {
            this.callBack = callBack;
        }
    }

    public static class SuperWebViewClient extends WebViewClient {

        public static final String SDKPATH = "autox://sdk.v1.js";

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            String url = request.getUrl().toString();
            android.content.Context context = view.getContext();
            if (url.equals(SDKPATH)) {
                WebResourceResponse webResponse;
                try {
                    InputStream inputStream = context.getAssets().open(sdkPath);
                    webResponse = new WebResourceResponse("application/javascript", "UTF-8", inputStream);
                } catch (Exception e) {
                    webResponse = super.shouldInterceptRequest(view, request);
                }
                return webResponse;
            }
            return super.shouldInterceptRequest(view, request);
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            if (view != null) {
                injectionJsBridge(view);
            }
        }
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private static final Gson gson =
                new GsonBuilder().excludeFieldsWithoutExposeAnnotation().create();

        private Companion() {
        }

        public static void evaluateJavascript(String js, WebView webView) {
            Looper.getMainLooper().getQueue().addIdleHandler(new android.os.MessageQueue.IdleHandler() {
                @Override
                public boolean queueIdle() {
                    webView.evaluateJavascript(js, null);
                    return false;
                }
            });
        }

        public static void injectionJsBridge(WebView webView) {
            String js;
            try {
                InputStream inputStream = webView.getContext().getAssets().open(sdkPath);
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try (InputStream is = inputStream) {
                    byteArrayOutputStream.write(readAll(is));
                }
                js = new String(byteArrayOutputStream.toByteArray());
            } catch (Exception e) {
                js = "";
            }
            evaluateJavascript(js, webView);
        }

        public static Gson getGson() {
            return gson;
        }

        private static byte[] readAll(InputStream is) throws java.io.IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = is.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }

    public static Gson getGson() {
        return Companion.getGson();
    }

    public static void evaluateJavascript(String js, WebView webView) {
        Companion.evaluateJavascript(js, webView);
    }

    public static void injectionJsBridge(WebView webView) {
        Companion.injectionJsBridge(webView);
    }
}

package org.autojs.autojs.ui.main.web;

import android.content.Context;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;

import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

/**
 * 由 Kotlin 文件 {@code WebViewClient.kt} 转换而来。
 */
public class WebViewClient extends WebViewClientCompat {

    private final Context context;
    private final WebViewAssetLoader assetLoader;

    public WebViewClient(Context context, String assetPath) {
        this.context = context;
        this.assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/", new AssetsPathHandler(context, assetPath))
                .build();
    }

    public Context getContext() {
        return context;
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        return assetLoader.shouldInterceptRequest(request.getUrl());
    }
}

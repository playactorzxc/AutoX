package com.stardust.autojs.core.ui.widget;

import android.content.Context;
import android.os.Build;
import android.util.AttributeSet;
import android.webkit.WebView;

import androidx.annotation.RequiresApi;

import com.stardust.autojs.core.web.JsBridge;

/**
 * Created by Stardust on 2017/8/2.
 */
public class JsWebView extends WebView {

    private final JsBridge jsBridge;

    public JsWebView(Context context) {
        super(context);
        this.jsBridge = new JsBridge(this);
        init();
    }

    public JsWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.jsBridge = new JsBridge(this);
        init();
    }

    public JsWebView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.jsBridge = new JsBridge(this);
        init();
    }

    private void init() {
        android.webkit.WebSettings settings = getSettings();
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(true);
        settings.setLoadWithOverviewMode(true);
        settings.setJavaScriptEnabled(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setDomStorageEnabled(true);
        settings.setDisplayZoomControls(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            setWebViewClient(new JsBridge.SuperWebViewClient());
        }
    }

    @RequiresApi(Build.VERSION_CODES.M)
    public JsBridge getJsBridge() {
        return jsBridge;
    }

    @RequiresApi(Build.VERSION_CODES.M)
    public void injectionJsBridge() {
        JsBridge.injectionJsBridge(this);
    }
}

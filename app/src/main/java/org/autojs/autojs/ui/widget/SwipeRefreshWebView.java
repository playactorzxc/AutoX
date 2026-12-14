package org.autojs.autojs.ui.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.webkit.WebSettings;
import android.webkit.WebView;

import org.autojs.autojs.theme.widget.ThemeColorSwipeRefreshLayout;

/**
 * 由 Kotlin 文件 {@code SwipeRefreshWebView.kt} 转换而来。
 */
public class SwipeRefreshWebView extends ThemeColorSwipeRefreshLayout {

    private final WebView webView;

    public SwipeRefreshWebView(Context context) {
        super(context);
        this.webView = new WebView(context);
        init();
    }

    public SwipeRefreshWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.webView = new WebView(context);
        init();
    }

    public WebView getWebView() {
        return webView;
    }

    private void init() {
        setEnabled(false);
        ViewUtil.fillMaxSize(webView);
        setup(webView);
        addView(webView);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setup(WebView webView) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);  //设置支持Javascript交互
        settings.setJavaScriptCanOpenWindowsAutomatically(true); //支持通过JS打开新窗口
        settings.setAllowFileAccess(true); //设置可以访问文件
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setAllowContentAccess(true);
        settings.setDefaultTextEncodingName("utf-8");//设置编码格式
        settings.setSupportMultipleWindows(false);
        settings.setLayoutAlgorithm(WebSettings.LayoutAlgorithm.NORMAL);
        settings.setSupportZoom(true); //支持缩放，默认为true。是下面那个的前提。
        settings.setBuiltInZoomControls(true); //设置内置的缩放控件。若为false，则该WebView不可缩放
        settings.setDisplayZoomControls(false); //设置原生的缩放控件，启用时被leakcanary检测到内存泄露
        settings.setUseWideViewPort(true); //让WebView读取网页设置的viewport，pc版网页
        settings.setLoadWithOverviewMode(false);
        settings.setLoadsImagesAutomatically(true); //设置自动加载图片
        settings.setBlockNetworkImage(false);
        settings.setBlockNetworkLoads(false);
        settings.setNeedInitialFocus(true);
        settings.setSaveFormData(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);   //开启 database storage API 功能
        settings.setPluginState(WebSettings.PluginState.ON);
        if (Build.VERSION.SDK_INT >= 26) {
            settings.setSafeBrowsingEnabled(false);
        }
        settings.setMediaPlaybackRequiresUserGesture(false);
        // 5.0以上允许加载http和https混合的页面(5.0以下默认允许，5.0+默认禁止)
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
    }
}

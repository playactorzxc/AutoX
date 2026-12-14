package org.autojs.autojs.ui.widget;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.text.InputFilter;
import android.util.AttributeSet;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.gson.Gson;
import com.stardust.app.OnActivityResultDelegate;
import com.stardust.autojs.execution.ScriptExecution;
import com.stardust.autojs.runtime.api.Files;
import com.stardust.autojs.runtime.api.SevenZip;
import com.stardust.autojs.script.StringScriptSource;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;

import org.autojs.autojs.Pref;
import org.autojs.autojs.model.script.Scripts;
import org.autojs.autojs.tool.ImageSelector;
import org.autojs.autoxjs.R;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Created by Stardust on 2017/8/22.
 * <p>
 * 由 Kotlin 文件 {@code EWebView.kt} 转换而来。
 */
public class EWebView extends FrameLayout implements SwipeRefreshLayout.OnRefreshListener,
        OnActivityResultDelegate {

    private static long downloadId = 0L;
    private static boolean isRescale = false;
    private static boolean isConsole = false;
    private static boolean isTbs = true;
    private static final List<String> IMAGE_TYPES = Arrays.asList("png", "jpg", "bmp");
    private static final int CHOOSE_IMAGE = 42222;

    private ProgressBar mProgressBar;
    private SwipeRefreshLayout mSwipeRefreshLayout;
    private DownloadManagerUtil downloadManagerUtil;
    private NestedWebViewTbs mWebViewTbs;
    private NestedWebView mWebView;
    private WebData mWebData;
    private final Gson gson = new Gson();

    public EWebView(Context context) {
        super(context);
        init();
    }

    public EWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public Gson getGson() {
        return gson;
    }

    private void init() {
        inflate(getContext(), R.layout.ewebview, this);
        mSwipeRefreshLayout = findViewById(R.id.swipe_refresh_layout);
        mProgressBar = findViewById(R.id.progress_bar);
        mSwipeRefreshLayout.setOnRefreshListener(this);
        downloadManagerUtil = new DownloadManagerUtil(getContext());
        if (Pref.getWebData().contains("isTbs")) {
            mWebData = gson.fromJson(Pref.getWebData(), WebData.class);
        } else {
            mWebData = new WebData();
            Pref.setWebData(gson.toJson(mWebData));
        }
        setIsTbs(mWebData.isTbs);
        if (getIsTbs()) {
            java.util.HashMap<String, Object> map = new java.util.HashMap<>();
            map.put(com.tencent.smtt.export.external.TbsCoreSettings.TBS_SETTINGS_USE_SPEEDY_CLASSLOADER,
                    true);
            map.put(com.tencent.smtt.export.external.TbsCoreSettings.TBS_SETTINGS_USE_DEXLOADER_SERVICE,
                    true);
            com.tencent.smtt.sdk.QbSdk.initTbsSettings(map);
            mWebViewTbs = new NestedWebViewTbs(getContext());
            mSwipeRefreshLayout.addView(mWebViewTbs);
            webInit(mWebViewTbs);
        } else {
            mWebView = new NestedWebView(getContext());
            mSwipeRefreshLayout.addView(mWebView);
            webInit(mWebView);
        }
    }

    private void webInit(com.tencent.smtt.sdk.WebView webView) {
        com.tencent.smtt.sdk.WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);  //设置支持Javascript交互
        settings.setJavaScriptCanOpenWindowsAutomatically(true); //支持通过JS打开新窗口
        settings.setAllowFileAccess(true); //设置可以访问文件
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setAllowContentAccess(true);
        settings.setDefaultTextEncodingName("utf-8");//设置编码格式
        settings.setSupportMultipleWindows(false);
        settings.setLayoutAlgorithm(com.tencent.smtt.sdk.WebSettings.LayoutAlgorithm.NORMAL);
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
        settings.setCacheMode(com.tencent.smtt.sdk.WebSettings.LOAD_CACHE_ELSE_NETWORK); //使用缓存
        settings.setAppCacheEnabled(false);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);   //开启 database storage API 功能
        settings.setPluginState(com.tencent.smtt.sdk.WebSettings.PluginState.ON);
        if (Build.VERSION.SDK_INT >= 26) {
            settings.setSafeBrowsingEnabled(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            settings.setMediaPlaybackRequiresUserGesture(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            // 5.0以上允许加载http和https混合的页面(5.0以下默认允许，5.0+默认禁止)
            settings.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        webView.setWebViewClient(new MyWebViewClientTbs());
        webView.setWebChromeClient(new MyWebChromeClientTbs());
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            String fileName = android.webkit.URLUtil.guessFileName(
                    url, contentDisposition,
                    mimeType
            );
            if (downloadId != 0L) {
                downloadManagerUtil.clearCurrentTask(downloadId); // 先移除上一个下载任务，防止重复下载
            }
            downloadId = downloadManagerUtil.download(url, fileName, fileName);
            Toast.makeText(getContext(), "正在后台下载：" + fileName, Toast.LENGTH_LONG)
                    .show();
        });
        webView.addJavascriptInterface(this, "_autojs");
        webView.addJavascriptInterface(new Files(null), "$files");
        webView.addJavascriptInterface(new SevenZip(), "$zips");
    }

    @SuppressLint("JavascriptInterface")
    private void webInit(android.webkit.WebView webView) {
        android.webkit.WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);  //设置支持Javascript交互
        settings.setJavaScriptCanOpenWindowsAutomatically(true); //支持通过JS打开新窗口
        settings.setAllowFileAccess(true); //设置可以访问文件
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setAllowContentAccess(true);
        settings.setDefaultTextEncodingName("utf-8");//设置编码格式
        settings.setSupportMultipleWindows(false);
        settings.setLayoutAlgorithm(android.webkit.WebSettings.LayoutAlgorithm.NORMAL);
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
        settings.setCacheMode(android.webkit.WebSettings.LOAD_CACHE_ELSE_NETWORK); //使用缓存
//            setAppCacheEnabled(false);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);   //开启 database storage API 功能
        settings.setPluginState(android.webkit.WebSettings.PluginState.ON);
        if (Build.VERSION.SDK_INT >= 26) {
            settings.setSafeBrowsingEnabled(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            settings.setMediaPlaybackRequiresUserGesture(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            // 5.0以上允许加载http和https混合的页面(5.0以下默认允许，5.0+默认禁止)
            settings.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        webView.setWebViewClient(new MyWebViewClient());
        webView.setWebChromeClient(new MyWebChromeClient());
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            String fileName = android.webkit.URLUtil.guessFileName(
                    url, contentDisposition,
                    mimeType
            );
            //先移除上一个下载任务，防止重复下载

            if (downloadId != 0L) {
                downloadManagerUtil.clearCurrentTask(downloadId);
            }
            downloadId = downloadManagerUtil.download(url, fileName, fileName);
            Toast.makeText(getContext(), "正在后台下载：" + fileName, Toast.LENGTH_LONG)
                    .show();
        });
        webView.addJavascriptInterface(this, "_autojs");
        webView.addJavascriptInterface(new Files(null), "$files");
        webView.addJavascriptInterface(new SevenZip(), "$zips");
    }

    public void evalJavaScript(String script) {
        if (getIsTbs()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                mWebViewTbs.evaluateJavascript(script, null);
            } else {
                mWebViewTbs.loadUrl("javascript:" + script);
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                mWebView.evaluateJavascript(script, null);
            } else {
                mWebView.loadUrl("javascript:" + script);
            }
        }
    }

    @JavascriptInterface
    public void saveSource(String content, String fileName) {
        if (content != null) {
            if (!new File(getContext().getExternalFilesDir(null).getPath()).isDirectory()) {
                new File(getContext().getExternalFilesDir(null).getPath()).mkdirs();
            }
            writeText(new File(
                    getContext().getExternalFilesDir(null).getPath(),
                    fileName + ".txt"
            ), content, Charset.defaultCharset());
        }
    }

    private static void writeText(File file, String content, Charset charset) {
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(file)) {
            fos.write(content.getBytes(charset));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressLint("CheckResult")
    @Override
    public void onRefresh() {
        mSwipeRefreshLayout.setRefreshing(false);
        if (getIsTbs()) {
            mWebViewTbs.reload();
        } else {
            mWebView.reload();
        }
        Observable.timer(2, TimeUnit.SECONDS)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(t -> mSwipeRefreshLayout.setRefreshing(false));
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
    }

    /**
     * 由 Kotlin 文件 {@code EWebView.kt} 转换而来。
     */
    protected class MyWebViewClientTbs extends com.tencent.smtt.sdk.WebViewClient {

        @Override
        public void onLoadResource(com.tencent.smtt.sdk.WebView view, String url) {
            super.onLoadResource(view, url);
        }

        @Override
        public void onPageStarted(
                com.tencent.smtt.sdk.WebView view,
                String url,
                Bitmap favicon
        ) {
            if (Pref.getWebData().contains("isTbs")) {
                mWebData = gson.fromJson(Pref.getWebData(), WebData.class);
            } else {
                mWebData = new WebData();
            }
            Pref.setWebData(gson.toJson(mWebData));
            if (isRescale) {
                mWebViewTbs.getSettings().setUserAgentString(mWebData.userAgents[6]);
            } else {
                mWebViewTbs.getSettings().setUserAgentString(mWebData.userAgent);
            }
            super.onPageStarted(view, url, favicon);
            mProgressBar.setProgress(0);
            mProgressBar.setVisibility(VISIBLE);
            if (isConsole) {
                String jsCode =
                        "javascript: " + readAssetsTxt(getContext(), "modules/vconsole.min.js");
                Log.i("onPageStarted", jsCode);
                view.evaluateJavascript(
                        jsCode,
                        new com.tencent.smtt.sdk.ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                Log.i("evaluateJavascript", "JS　return:  " + value);
                            }
                        });
            }
        }

        @Override
        public void onPageFinished(com.tencent.smtt.sdk.WebView view, String url) {
            view.getSettings().setBlockNetworkImage(false);
            super.onPageFinished(view, url);
            mProgressBar.setVisibility(GONE);
            mSwipeRefreshLayout.setRefreshing(false);
            view.evaluateJavascript(
                    "javascript: window._autojs.saveSource('<html>' + document.getElementsByTagName('html')[0].innerHTML + '</html>', 'html_source');",
                    null
            );
            if (isRescale) {
                String jsCode =
                        "javascript: " + readAssetsTxt(getContext(), "modules/rescale.js");
                view.evaluateJavascript(
                        jsCode,
                        new com.tencent.smtt.sdk.ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                Log.i("evaluateJavascript", "JS　return:  " + value);
                            }
                        });
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(
                com.tencent.smtt.sdk.WebView view,
                com.tencent.smtt.export.external.interfaces.WebResourceRequest request
        ) {
            return shouldOverrideUrlLoading(view, request.getUrl().toString());
        }

        @Override
        public boolean shouldOverrideUrlLoading(
                com.tencent.smtt.sdk.WebView view,
                String url
        ) {

            if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file://")) {
                view.loadUrl(url);
            } else if (url.indexOf("mobile_web") < 0) {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            }
            return true;
        }
    }

    /**
     * 由 Kotlin 文件 {@code EWebView.kt} 转换而来。
     */
    protected class MyWebChromeClientTbs extends com.tencent.smtt.sdk.WebChromeClient {

        //设置响应js 的Alert()函数
        @Override
        public boolean onJsAlert(
                com.tencent.smtt.sdk.WebView p0,
                String url,
                String message,
                com.tencent.smtt.export.external.interfaces.JsResult result
        ) {
            android.app.AlertDialog.Builder b =
                    new android.app.AlertDialog.Builder(getContext());
            b.setTitle("Alert");
            b.setMessage(message);
            b.setPositiveButton(
                    R.string.ok,
                    (dialog, which) -> {
                        if (result != null) {
                            result.confirm();
                        }
                    });
            b.setCancelable(false);
            b.create().show();
            return true;
        }

        //设置响应js 的Confirm()函数
        @Override
        public boolean onJsConfirm(
                com.tencent.smtt.sdk.WebView p0,
                String url,
                String message,
                com.tencent.smtt.export.external.interfaces.JsResult result
        ) {
            android.app.AlertDialog.Builder b =
                    new android.app.AlertDialog.Builder(getContext());
            b.setTitle("Confirm");
            b.setMessage(message);
            b.setPositiveButton(
                    R.string.ok,
                    (dialog, which) -> {
                        if (result != null) {
                            result.confirm();
                        }
                    });
            b.setNegativeButton(
                    R.string.cancel,
                    (dialog, which) -> {
                        if (result != null) {
                            result.cancel();
                        }
                    });
            b.create().show();
            return true;
        }

        //设置响应js 的Prompt()函数
        @Override
        public boolean onJsPrompt(
                com.tencent.smtt.sdk.WebView p0,
                String url,
                String message,
                String defaultValue,
                com.tencent.smtt.export.external.interfaces.JsPromptResult result
        ) {
            android.app.AlertDialog.Builder b =
                    new android.app.AlertDialog.Builder(getContext());
            EditText inputServer = new EditText(getContext());
            inputServer.setFilters(new InputFilter[]{new InputFilter.LengthFilter(255)});
            inputServer.setText(defaultValue);
            b.setTitle("Prompt");
            b.setMessage(message);
            b.setView(inputServer);
            b.setPositiveButton(
                    R.string.ok,
                    (dialog, which) -> {
                        String value = inputServer.getText().toString();
                        result.confirm(value);
                    });
            b.setNegativeButton(
                    R.string.cancel,
                    (dialog, which) -> result.cancel());
            b.create().show();
            return true;
        }

        @Override
        public void onProgressChanged(com.tencent.smtt.sdk.WebView view, int newProgress) {
            super.onProgressChanged(view, newProgress);
            mProgressBar.setProgress(newProgress);
        }

        //For Android  >= 4.1
        @Override
        public void openFileChooser(
                com.tencent.smtt.sdk.ValueCallback<Uri> valueCallback,
                String acceptType, String capture
        ) {
            if (acceptType == null) {
                openFileChooser(valueCallback, (String[]) null);
            } else {
                openFileChooser(valueCallback, acceptType.split(","));
            }
        }

        public boolean openFileChooser(
                com.tencent.smtt.sdk.ValueCallback<Uri> valueCallback,
                String[] acceptType
        ) {
            if (getContext() instanceof OnActivityResultDelegate.DelegateHost &&
                    getContext() instanceof Activity && isImageType(acceptType)
            ) {
                chooseImage(valueCallback);
                return true;
            }
            return false;
        }

        @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
        @Override
        public boolean onShowFileChooser(
                com.tencent.smtt.sdk.WebView webView,
                com.tencent.smtt.sdk.ValueCallback<Uri[]> p1,
                FileChooserParams fileChooserParams
        ) {
            if (fileChooserParams != null) {
                openFileChooser(value -> {
                    if (value == null) {
                        if (p1 != null) {
                            p1.onReceiveValue(null);
                        }
                    } else {
                        if (p1 != null) {
                            p1.onReceiveValue(new Uri[]{value});
                        }
                    }
                }, fileChooserParams.getAcceptTypes());
            }
            return true;
        }
    }

    /**
     * 由 Kotlin 文件 {@code EWebView.kt} 转换而来。
     */
    protected class MyWebViewClient extends android.webkit.WebViewClient {

        @Override
        public void onLoadResource(android.webkit.WebView view, String url) {
            super.onLoadResource(view, url);
        }

        @Override
        public void onPageStarted(
                android.webkit.WebView view,
                String url,
                Bitmap favicon
        ) {
            if (Pref.getWebData().contains("isTbs")) {
                mWebData = gson.fromJson(Pref.getWebData(), WebData.class);
            } else {
                mWebData = new WebData();
            }
            Pref.setWebData(gson.toJson(mWebData));
            if (isRescale) {
                mWebView.getSettings().setUserAgentString(mWebData.userAgents[6]);
            } else {
                mWebView.getSettings().setUserAgentString(mWebData.userAgent);
            }
            super.onPageStarted(view, url, favicon);
            mProgressBar.setProgress(0);
            mProgressBar.setVisibility(VISIBLE);
            if (isConsole) {
                String jsCode =
                        "javascript: " + readAssetsTxt(getContext(), "modules/vconsole.min.js");
                Log.i("onPageStarted", jsCode);
                view.evaluateJavascript(
                        jsCode,
                        new android.webkit.ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                Log.i("evaluateJavascript", "JS　return:  " + value);
                            }
                        });
            }
        }

        @Override
        public void onPageFinished(android.webkit.WebView view, String url) {
            view.getSettings().setBlockNetworkImage(false);
            super.onPageFinished(view, url);
            mProgressBar.setVisibility(GONE);
            mSwipeRefreshLayout.setRefreshing(false);
            view.evaluateJavascript(
                    "javascript: window._autojs.saveSource('<html>' + document.getElementsByTagName('html')[0].innerHTML + '</html>', 'html_source');",
                    null
            );
            if (isRescale) {
                String jsCode =
                        "javascript: " + readAssetsTxt(getContext(), "modules/rescale.js");
                view.evaluateJavascript(
                        jsCode,
                        new android.webkit.ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                Log.i("evaluateJavascript", "JS　return:  " + value);
                            }
                        });
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(
                android.webkit.WebView view,
                android.webkit.WebResourceRequest request
        ) {
            return shouldOverrideUrlLoading(view, request.getUrl().toString());
        }

        @Override
        public boolean shouldOverrideUrlLoading(
                android.webkit.WebView view,
                String url
        ) {

            if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file://")) {
                view.loadUrl(url);
            } else if (url.indexOf("mobile_web") < 0) {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            }
            return true;
        }
    }

    /**
     * 由 Kotlin 文件 {@code EWebView.kt} 转换而来。
     */
    protected class MyWebChromeClient extends android.webkit.WebChromeClient {

        //设置响应js 的Alert()函数
        @Override
        public boolean onJsAlert(
                android.webkit.WebView p0,
                String url,
                String message,
                android.webkit.JsResult result
        ) {
            android.app.AlertDialog.Builder b =
                    new android.app.AlertDialog.Builder(getContext());
            b.setTitle("Alert");
            b.setMessage(message);
            b.setPositiveButton(
                    R.string.ok,
                    (dialog, which) -> {
                        if (result != null) {
                            result.confirm();
                        }
                    });
            b.setCancelable(false);
            b.create().show();
            return true;
        }

        //设置响应js 的Confirm()函数
        @Override
        public boolean onJsConfirm(
                android.webkit.WebView p0,
                String url,
                String message,
                android.webkit.JsResult result
        ) {
            android.app.AlertDialog.Builder b =
                    new android.app.AlertDialog.Builder(getContext());
            b.setTitle("Confirm");
            b.setMessage(message);
            b.setPositiveButton(
                    R.string.ok,
                    (dialog, which) -> {
                        if (result != null) {
                            result.confirm();
                        }
                    });
            b.setNegativeButton(
                    R.string.cancel,
                    (dialog, which) -> {
                        if (result != null) {
                            result.cancel();
                        }
                    });
            b.create().show();
            return true;
        }

        //设置响应js 的Prompt()函数
        @Override
        public boolean onJsPrompt(
                android.webkit.WebView p0,
                String url,
                String message,
                String defaultValue,
                android.webkit.JsPromptResult result
        ) {
            android.app.AlertDialog.Builder b =
                    new android.app.AlertDialog.Builder(getContext());
            EditText inputServer = new EditText(getContext());
            inputServer.setFilters(new InputFilter[]{new InputFilter.LengthFilter(255)});
            inputServer.setText(defaultValue);
            b.setTitle("Prompt");
            b.setMessage(message);
            b.setView(inputServer);
            b.setPositiveButton(
                    R.string.ok,
                    (dialog, which) -> {
                        String value = inputServer.getText().toString();
                        result.confirm(value);
                    });
            b.setNegativeButton(
                    R.string.cancel,
                    (dialog, which) -> result.cancel());
            b.create().show();
            return true;
        }

        @Override
        public void onProgressChanged(android.webkit.WebView view, int newProgress) {
            super.onProgressChanged(view, newProgress);
            mProgressBar.setProgress(newProgress);
        }

        //For Android  >= 4.1
        public void openFileChooser(
                android.webkit.ValueCallback<Uri> valueCallback,
                String acceptType, String capture
        ) {
            if (acceptType == null) {
                openFileChooser(valueCallback, (String[]) null);
            } else {
                openFileChooser(valueCallback, acceptType.split(","));
            }
        }

        public boolean openFileChooser(
                android.webkit.ValueCallback<Uri> valueCallback,
                String[] acceptType
        ) {
            if (getContext() instanceof OnActivityResultDelegate.DelegateHost &&
                    getContext() instanceof Activity && isImageType(acceptType)
            ) {
                chooseImage(valueCallback);
                return true;
            }
            return false;
        }

        @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
        @Override
        public boolean onShowFileChooser(
                android.webkit.WebView webView,
                android.webkit.ValueCallback<Uri[]> p1,
                FileChooserParams fileChooserParams
        ) {
            if (fileChooserParams != null) {
                openFileChooser(value -> {
                    if (value == null) {
                        if (p1 != null) {
                            p1.onReceiveValue(null);
                        }
                    } else {
                        if (p1 != null) {
                            p1.onReceiveValue(new Uri[]{value});
                        }
                    }
                }, fileChooserParams.getAcceptTypes());
            }
            return true;
        }
    }

    private void chooseImage(com.tencent.smtt.sdk.ValueCallback<Uri> valueCallback) {
        OnActivityResultDelegate.DelegateHost delegateHost =
                (OnActivityResultDelegate.DelegateHost) getContext();
        OnActivityResultDelegate.Mediator mediator = delegateHost.getOnActivityResultDelegateMediator();
        Activity activity = (Activity) getContext();
        new ImageSelector(
                activity,
                mediator,
                (selector, uri) -> valueCallback.onReceiveValue(uri)
        ).disposable()
                .select();
    }

    private void chooseImage(android.webkit.ValueCallback<Uri> valueCallback) {
        OnActivityResultDelegate.DelegateHost delegateHost =
                (OnActivityResultDelegate.DelegateHost) getContext();
        OnActivityResultDelegate.Mediator mediator = delegateHost.getOnActivityResultDelegateMediator();
        Activity activity = (Activity) getContext();
        new ImageSelector(
                activity,
                mediator,
                (selector, uri) -> valueCallback.onReceiveValue(uri)
        ).disposable()
                .select();
    }

    private boolean isImageType(String[] acceptTypes) {
        if (acceptTypes == null) {
            return false;
        }
        for (String acceptType : acceptTypes) {
            for (String imageType : IMAGE_TYPES) {
                if (acceptType.contains(imageType)) {
                    return true;
                }
            }
        }
        return false;
    }

    public com.tencent.smtt.sdk.WebView getWebViewTbs() {
        return mWebViewTbs;
    }

    public android.webkit.WebView getWebView() {
        return mWebView;
    }

    public boolean getIsRescale() {
        return isRescale;
    }

    public void switchRescale() {
        isRescale = !isRescale;
    }

    public boolean getIsConsole() {
        return isConsole;
    }

    public void switchConsole() {
        isConsole = !isConsole;
    }

    public boolean getIsTbs() {
        return isTbs;
    }

    public void setIsTbs(boolean flag) {
        isTbs = flag;
    }

    public SwipeRefreshLayout getSwipeRefreshLayout() {
        return mSwipeRefreshLayout;
    }

    private ScriptExecution execution;

    @JavascriptInterface
    public String run(String code, String name) {
        stop(execution);
        execution = Scripts.INSTANCE.run(new StringScriptSource(name, code));
        return execution == null ? "Fail! Code: " + code : "Success! Code: " + code;
    }

    @JavascriptInterface
    public String run(String code) {
        stop(execution);
        execution = Scripts.INSTANCE.run(new StringScriptSource("", code));
        return execution == null ? "Fail! Code: " + code : "Success! Code: " + code;
    }

    @JavascriptInterface
    public void stop(ScriptExecution execution) {
        if (execution != null && execution.getEngine() != null) {
            execution.getEngine().forceStop();
        }
    }

    public String readAssetsTxt(Context context, String fileName) {
        try {
            //Return an AssetManager instance for your application's package
            InputStream is = context.getAssets().open(fileName);
            int size = is.available();

            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();


            return new String(buffer, Charset.forName("UTF-8"));
        } catch (IOException e) {


            if (e.getMessage() != null) {
                Log.e("", e.getMessage());
            }
        }
        return "读取错误，请检查文件名";
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code EWebView.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }
    }

    public static final Companion Companion = new Companion();
}

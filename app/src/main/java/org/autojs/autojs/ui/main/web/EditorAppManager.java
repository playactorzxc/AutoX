package org.autojs.autojs.ui.main.web;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;

import androidx.fragment.app.Fragment;

import org.autojs.autojs.ui.widget.SwipeRefreshWebView;
import org.autojs.autojs.ui.widget.ViewUtil;

/**
 * 由 Kotlin 文件 {@code EditorAppManager.kt} 转换而来。
 */
public class EditorAppManager extends Fragment {

    public static final String TAG = "EditorAppManager";
    public static final String DocumentSourceKEY = "DocumentSource";

    private static SharedPreferences saveStatus;

    private volatile SwipeRefreshWebView swipeRefreshWebView;

    /**
     * 对应 Kotlin 的 {@code val swipeRefreshWebView by lazy { ... }}（SYNCHRONIZED 模式）。
     */
    public SwipeRefreshWebView getSwipeRefreshWebView() {
        SwipeRefreshWebView result = swipeRefreshWebView;
        if (result == null) {
            synchronized (this) {
                result = swipeRefreshWebView;
                if (result == null) {
                    result = new SwipeRefreshWebView(requireContext());
                    swipeRefreshWebView = result;
                }
            }
        }
        return result;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        SwipeRefreshWebView view = getSwipeRefreshWebView();
        loadHomeDocument(view.getWebView());
        ViewUtil.fillMaxSize(view);
        return view;
    }

    public static synchronized SharedPreferences getSaveStatus(Context context) {
        if (saveStatus == null) {
            saveStatus = context.getSharedPreferences(TAG, Context.MODE_PRIVATE);
        }
        return saveStatus;
    }

    /**
     * 打开文档
     */
    public static void loadHomeDocument(WebView webView) {
        // 读取保存的 文档源 类型
        DocumentSource documentSource;
        try {
            String name = getSaveStatus(webView.getContext())
                    .getString(DocumentSourceKEY, DocumentSource.DOC_V1.name());

            if (name != null) {
                documentSource = DocumentSource.valueOf(name);
            } else {
                documentSource = DocumentSource.DOC_V1;
            }
        } catch (Exception e) {
            documentSource = DocumentSource.DOC_V1;
        }
        // 切换到对应的文档源
        switchDocument(webView, documentSource);
    }

    /**
     * 切换文档源
     */
    public static void switchDocument(WebView webView, DocumentSource documentSource) {
        if (documentSource.isLocal()) {
            // 使用 WebViewAssetLoader 加载本地文件
            webView.setWebViewClient(new WebViewClient(webView.getContext(), documentSource.getUri()));
            webView.loadUrl("https://appassets.androidplatform.net");
        } else {
            // 加载网络地址
            webView.loadUrl(documentSource.getUri());
        }
        // 保存 文档源 类型
        getSaveStatus(webView.getContext()).edit()
                .putString(DocumentSourceKEY, documentSource.name())
                .apply();
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code EditorAppManager.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getTAG() {
            return TAG;
        }

        public static String getDocumentSourceKEY() {
            return DocumentSourceKEY;
        }

        public static SharedPreferences getSaveStatus(Context context) {
            return EditorAppManager.getSaveStatus(context);
        }

        public static void loadHomeDocument(WebView webView) {
            EditorAppManager.loadHomeDocument(webView);
        }

        public static void switchDocument(WebView webView, DocumentSource documentSource) {
            EditorAppManager.switchDocument(webView, documentSource);
        }
    }

    public static final Companion Companion = new Companion();
}

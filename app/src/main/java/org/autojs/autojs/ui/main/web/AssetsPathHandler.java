package org.autojs.autojs.ui.main.web;

import android.content.Context;
import android.util.Log;
import android.webkit.MimeTypeMap;
import android.webkit.WebResourceResponse;

import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/**
 * 由 Kotlin 文件 {@code AssetsPathHandler.kt} 转换而来。
 */
public class AssetsPathHandler implements WebViewAssetLoader.PathHandler {

    public static final String TAG = "AssetsPathHandler";

    private final Context context;
    private final String assetPath;

    public AssetsPathHandler(Context context, String assetPath) {
        this.context = context;
        this.assetPath = assetPath;
    }

    public Context getContext() {
        return context;
    }

    private String parsePath(String path) {
        String newPath = new File(assetPath, path.isEmpty() ? "index.html" : path).getPath();
        if (newPath.startsWith("/")) {
            newPath = newPath.substring(1);
        }
//        println("path: $path to-------- newPath: $newPath")
        return newPath;
    }

    @Override
    public WebResourceResponse handle(String path) {
        try {
            String newPath = parsePath(path);
            InputStream is = context.getAssets().open(newPath);
            String ext = MimeTypeMap.getFileExtensionFromUrl(newPath);
            String mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            return new WebResourceResponse(mimeType, null, is);
        } catch (IOException e) {
            Log.e(TAG, "Error opening asset path: " + path, e);
            return new WebResourceResponse(null, null, null);
        }
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code AssetsPathHandler.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getTAG() {
            return TAG;
        }
    }

    public static final Companion Companion = new Companion();
}

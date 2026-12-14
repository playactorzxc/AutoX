package com.stardust.autojs.engine.module;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.google.gson.Gson;
import com.stardust.autojs.engine.encryption.ScriptEncryption;
import com.stardust.autojs.script.EncryptedScriptFileHeader;

import org.mozilla.javascript.commonjs.module.provider.ModuleSource;
import org.mozilla.javascript.commonjs.module.provider.ModuleSourceProviderBase;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class AssetAndUrlModuleSourceProvider extends ModuleSourceProviderBase {

    private static final String assetRoot = "file:/android_asset";

    private final Context mContext;
    private final OkHttpClient okHttpClient = new OkHttpClient.Builder().followRedirects(true).build();
    private final ContentResolver contentResolver;
    private final List<URI> moduleSources;

    public AssetAndUrlModuleSourceProvider(Context context) {
        this(context, java.util.Collections.emptyList());
    }

    public AssetAndUrlModuleSourceProvider(Context context, List<URI> list) {
        this.mContext = context;
        this.contentResolver = context.getContentResolver();
        this.moduleSources = list;
    }

    public Context getMContext() {
        return mContext;
    }

    //初始化脚本以及启动文件只会从此方法加载模块，子模块加载没有以"./"或"../"开头的模块也会从此方法加载
    @Override
    protected ModuleSource loadFromPrivilegedLocations(String moduleId, Object validator) {
        //println("加载私有模块：$moduleId")
        URI uri = null;
        if (moduleId.startsWith("/")) {
            uri = new File(moduleId).toURI();
        } else if (moduleId.startsWith("http://") || moduleId.startsWith("https://")) {
            uri = URI.create(moduleId);
        }
        if (uri != null) {
            File parent = new File(uri.getPath()).getParentFile();
            return loadFromUri(uri, parent != null ? parent.toURI() : null, validator);
        }
        for (URI baseUri : moduleSources) {
            URI sourceUri = URI.create(baseUri + "/" + moduleId);
            ModuleSource moduleSource = loadFromUri(sourceUri, baseUri, validator);
            if (moduleSource != null) {
                return moduleSource;
            }
        }
        return null;
    }

    //这里处理node_module目录的模块
    @Override
    protected ModuleSource loadFromFallbackLocations(String moduleId, Object validator) {
        try {
            return super.loadFromFallbackLocations(moduleId, validator);
        } catch (IOException | java.net.URISyntaxException e) {
            return null;
        }
    }

    //子模块以相对路径加载时调用此方法
    @Override
    protected ModuleSource loadFromUri(URI uri, URI base, Object validator) {
        URI realUri = uri;
        if (realUri.getScheme() == null) {
            realUri = new File(realUri.getPath()).toURI();
        }
        //println("加载模块：$uri")
        if ("http".equals(realUri.getScheme()) || "https".equals(realUri.getScheme())) {
            return loadFromHttp(realUri, base, validator);
        }
        ModuleSource moduleSource = loadAt(realUri, base, validator);
        if (moduleSource == null) {
            moduleSource = loadAt(new File(realUri.getPath() + ".js").toURI(), base, validator);
        }
        if (moduleSource != null) {
            return moduleSource;
        }
        //尝试从目录加载
        //尝试读取package.json指定的文件
        URI mainFile = null;
        try {
            File packageFile = new File(realUri.getPath(), "package.json");
            Map<?, ?> json = new Gson().fromJson(
                    new InputStreamReader(new java.io.FileInputStream(packageFile)), Map.class);
            String main = (String) json.get("main");
            mainFile = packageFile.toURI().resolve(main);
        } catch (Exception e) {
            mainFile = null;
        }
        if (mainFile != null) {
            //若package.json中main入口读取成功则重新执行模块加载
            return loadFromUri(mainFile, realUri, validator);
        }
        return loadAt(new File(realUri.getPath(), "index.js").toURI(), realUri, validator);
    }

    private ModuleSource loadAt(URI uri, URI base, Object validator) {
        if ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) {
            return loadFromHttp(uri, base, validator);
        }
        try {
            InputStream inputStream;
            if (uri.getPath().startsWith("/android_asset/")) {
                inputStream = mContext.getAssets().open(uri.getPath().replace("/android_asset/", ""));
            } else {
                inputStream = contentResolver.openInputStream(Uri.parse(uri.toString()));
            }
            if (inputStream != null) {
                return createModuleEncryptionSource(inputStream, uri, base, validator);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private ModuleSource createModuleEncryptionSource(InputStream inputStream, URI uri, URI base,
                                                      Object validator) throws java.security.GeneralSecurityException {
        byte[] bytes;
        try {
            bytes = new byte[inputStream.available()];
            inputStream.read(bytes);
            inputStream.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        InputStream source;
        if (EncryptedScriptFileHeader.INSTANCE.isValidFile(bytes)) {
            byte[] clearText = ScriptEncryption.INSTANCE.decrypt(bytes,
                    EncryptedScriptFileHeader.BLOCK_SIZE, bytes.length);
            source = new ByteArrayInputStream(clearText);
        } else {
            source = new ByteArrayInputStream(bytes);
        }
        return createModuleSource(source, uri, base, validator, null);
    }

    private ModuleSource loadFromHttp(URI uri, URI base, Object validator) {
        try {
            Request request = new Request.Builder().url(uri.toString()).build();
            Response response = okHttpClient.newCall(request).execute();
            if (!response.isSuccessful()) {
                response.close();
                return null;
            }
            ResponseBody body = response.body();
            if (body != null) {
                String charset = body.contentType() != null && body.contentType().charset() != null
                        ? body.contentType().charset().toString() : "utf-8";
                return createModuleSource(body.byteStream(), uri, base, validator, charset);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private ModuleSource createModuleSource(InputStream inputStream, URI uri, URI base,
                                            Object validator, String charset) {
        URI id = "file".equals(uri.getScheme()) ? URI.create(uri.getPath()) : uri;
        return new ModuleSource(
                new InputStreamReader(inputStream, Charset.forName(charset != null ? charset : "utf-8")),
                null,
                id,
                base,
                validator
        );
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private static final URI MODULE_DIR = URI.create("file:/android_asset/modules");
        private static final URI NPM_MODULE_DIR = URI.create("file:/android_asset/modules/npm");

        private Companion() {
        }

        public static URI getMODULE_DIR() {
            return MODULE_DIR;
        }

        public static URI getNPM_MODULE_DIR() {
            return NPM_MODULE_DIR;
        }

        public static URI toAssetUri(String assetDirPath) {
            return URI.create(assetRoot + "/" + assetDirPath);
        }
    }

    public static URI getMODULE_DIR() {
        return Companion.getMODULE_DIR();
    }

    public static URI getNPM_MODULE_DIR() {
        return Companion.getNPM_MODULE_DIR();
    }

    public static URI toAssetUri(String assetDirPath) {
        return Companion.toAssetUri(assetDirPath);
    }
}

package com.stardust.autojs.script;

import android.content.Context;
import android.view.View;

import com.stardust.autojs.engine.module.AssetAndUrlModuleSourceProvider;
import com.stardust.autojs.engine.module.ScopeRequire;
import com.stardust.pio.PFiles;
import com.stardust.pio.UncheckedIOException;

import org.mozilla.javascript.Function;
import org.mozilla.javascript.ImporterTopLevel;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.commonjs.module.provider.SoftCachingModuleScriptProvider;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by Stardust on 2017/4/12.
 */
public class JsBeautifier {

    public interface Callback {
        void onSuccess(String beautifiedCode);

        void onException(Exception e);
    }

    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private final Context mContext;
    private Function mJsBeautifyFunction = null;
    private org.mozilla.javascript.Context mScriptContext = null;
    private Scriptable mScriptable = null;
    private final String mBeautifyJsPath;
    private final String mBeautifyJsDir;
    private View mView;

    public JsBeautifier(View view, String beautifyJsDirPath) {
        mContext = view.getContext();
        mView = view;
        mBeautifyJsDir = beautifyJsDirPath;
        mBeautifyJsPath = PFiles.join(beautifyJsDirPath, "beautify.js");
    }

    public void beautify(String code, Callback callback) {
        mExecutor.execute(() -> {
            try {
                prepareIfNeeded();
                enterContext();
                Function function = mJsBeautifyFunction;
                org.mozilla.javascript.Context scriptContext = mScriptContext;
                Scriptable scriptable = mScriptable;
                final Object beautifiedCode = function.call(scriptContext, scriptable, scriptable,
                        new Object[]{code});
                final View view = mView;
                view.post(() -> callback.onSuccess(String.valueOf(beautifiedCode)));
            } catch (Exception e) {
                final View view = mView;
                view.post(() -> callback.onException(e));
            } finally {
                exitContext();
            }
        });
    }

    private void exitContext() {
        if (mScriptContext != null) {
            org.mozilla.javascript.Context.exit();
            mScriptContext = null;
        }
    }

    private void enterContext() {
        if (mScriptContext != null) {
            return;
        }
        mScriptContext = org.mozilla.javascript.Context.enter();
        mScriptContext.setLanguageVersion(org.mozilla.javascript.Context.VERSION_1_8);
        mScriptContext.setOptimizationLevel(-1);
        if (mScriptable == null) {
            ImporterTopLevel importerTopLevel = new ImporterTopLevel();
            importerTopLevel.initStandardObjects(mScriptContext, false);
            mScriptable = importerTopLevel;
        }
        AssetAndUrlModuleSourceProvider provider = new AssetAndUrlModuleSourceProvider(
                mContext,
                Collections.singletonList(
                        AssetAndUrlModuleSourceProvider.toAssetUri(mBeautifyJsDir)));
        new ScopeRequire(
                mScriptContext, mScriptable,
                new SoftCachingModuleScriptProvider(provider),
                null, null, false
        ).install(mScriptable);
    }

    public void prepare() {
        mExecutor.execute(() -> {
            try {
                prepareIfNeeded();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void prepareIfNeeded() {
        if (mJsBeautifyFunction != null) return;
        compile();
    }

    private void compile() {
        try {
            enterContext();
            InputStream is = mContext.getAssets().open(mBeautifyJsPath);
            mJsBeautifyFunction = (Function) mScriptContext.evaluateString(
                    mScriptable,
                    PFiles.read(is),
                    "<js_beautify>",
                    1,
                    null
            );
        } catch (IOException e) {
            exitContext();
            throw new UncheckedIOException(e);
        }
    }

    public void shutdown() {
        mExecutor.shutdownNow();
        mView = null;
    }
}

package com.stardust.autojs.rhino;

import android.os.Looper;
import android.util.Log;

import com.stardust.autojs.runtime.ScriptBridges;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;
import com.stardust.automator.UiObjectCollection;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.Scriptable;

import java.io.File;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Created by Stardust on 2017/4/5.
 */
public class AndroidContextFactory extends ContextFactory {

    public static final String LOG_TAG = "ContextFactory";

    private final File cacheDirectory;

    private final AtomicInteger mContextCount = new AtomicInteger();

    private final WrapFactory wrapFactory = new WrapFactory();

    public AndroidContextFactory(File cacheDirectory) {
        this.cacheDirectory = cacheDirectory;
        initApplicationClassLoader(createClassLoader(AndroidContextFactory.class.getClassLoader()));
    }

    /**
     * Create a ClassLoader which is able to deal with bytecode
     *
     * @param parent the parent of the create classloader
     * @return a new ClassLoader
     */
    @Override
    protected final AndroidClassLoader createClassLoader(ClassLoader parent) {
        return new AndroidClassLoader(parent, cacheDirectory);
    }

    @Override
    protected void observeInstructionCount(Context cx, int instructionCount) {
        if (Thread.currentThread().isInterrupted() && Looper.myLooper() != Looper.getMainLooper()) {
            throw new ScriptInterruptedException();
        }
    }

    @Override
    protected Context makeContext() {
        Context cx = new AutoJsContext(this);
        setupContext(cx);
        return cx;
    }

    private void setupContext(Context context) {
        context.setInstructionObserverThreshold(10000);
        context.setOptimizationLevel(-1);
        context.setLanguageVersion(Context.VERSION_ES6);
        context.setLocale(Locale.getDefault());
        context.setWrapFactory(wrapFactory);
    }

    @Override
    protected void onContextCreated(Context cx) {
        super.onContextCreated(cx);
        int i = mContextCount.incrementAndGet();
        Log.d(LOG_TAG, "onContextCreated: count = " + i);
    }

    @Override
    protected void onContextReleased(Context cx) {
        super.onContextReleased(cx);
        int i = mContextCount.decrementAndGet();
        Log.d(LOG_TAG, "onContextReleased: count = " + i);
    }

    public static class WrapFactory extends org.mozilla.javascript.WrapFactory {

        @Override
        public Object wrap(Context cx, Scriptable scope, Object obj, Class<?> staticType) {
            if (obj instanceof String) {
                return getBridges().toString(obj.toString());
            }
            if (staticType == UiObjectCollection.class) {
                return getBridges().asArray((UiObjectCollection) obj);
            }
            return super.wrap(cx, scope, obj, staticType);
        }
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private static final ScriptBridges bridges = new ScriptBridges();

        private Companion() {
        }

        public static ScriptBridges getBridges() {
            return bridges;
        }
    }

    public static ScriptBridges getBridges() {
        return Companion.getBridges();
    }
}

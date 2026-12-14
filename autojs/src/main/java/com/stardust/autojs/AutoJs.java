package com.stardust.autojs;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import com.stardust.app.SimpleActivityLifecycleCallbacks;
import com.stardust.autojs.core.accessibility.AccessibilityBridge;
import com.stardust.autojs.core.activity.ActivityInfoProvider;
import com.stardust.autojs.core.console.ConsoleImpl;
import com.stardust.autojs.core.console.GlobalConsole;
import com.stardust.autojs.core.image.capture.ScreenCaptureManager;
import com.stardust.autojs.core.image.capture.ScreenCaptureRequester;
import com.stardust.autojs.core.record.accessibility.AccessibilityActionRecorder;
import com.stardust.autojs.core.util.Shell;
import com.stardust.autojs.engine.LoopBasedJavaScriptEngine;
import com.stardust.autojs.engine.RootAutomatorEngine;
import com.stardust.autojs.engine.ScriptEngineManager;
import com.stardust.autojs.rhino.AndroidContextFactory;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.accessibility.AccessibilityConfig;
import com.stardust.autojs.runtime.api.AbstractShell;
import com.stardust.autojs.runtime.api.AppUtils;
import com.stardust.autojs.script.AutoFileSource;
import com.stardust.autojs.script.JavaScriptSource;
import com.stardust.util.ResourceMonitor;
import com.stardust.util.ResourceMonitor.UnclosedResourceDetectedException;
import com.stardust.util.ResourceMonitor.UnclosedResourceException;
import com.stardust.util.ScreenMetrics;
import com.stardust.util.UiHandler;
import com.stardust.util.Supplier;
import com.stardust.view.accessibility.AccessibilityNotificationObserver;
import com.stardust.view.accessibility.AccessibilityService;
import com.stardust.view.accessibility.LayoutInspector;

import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.WrappedException;

import java.io.File;

/**
 * Created by Stardust on 2017/11/29.
 */
public abstract class AutoJs {

    protected final Application application;

    private final Context mContext;
    private final AccessibilityActionRecorder accessibilityActionRecorder;
    private final AccessibilityNotificationObserver mNotificationObserver;
    private final ScreenCaptureRequester mScreenCaptureRequester;

    private final LayoutInspector layoutInspector;
    private final ScriptEngineManager scriptEngineManager;
    private final UiHandler uiHandler;

    private AppUtils appUtils;
    private GlobalConsole globalConsole;

    private final ActivityInfoProvider infoProvider;
    private final ScriptEngineService scriptEngineService;

    protected AutoJs(Application application) {
        this.application = application;
        this.mContext = application.getApplicationContext();
        this.accessibilityActionRecorder = new AccessibilityActionRecorder();
        this.mNotificationObserver = new AccessibilityNotificationObserver(mContext);
        this.mScreenCaptureRequester = new ScreenCaptureManager();

        this.layoutInspector = new LayoutInspector(mContext);
        this.scriptEngineManager = new ScriptEngineManager(mContext);
        this.uiHandler = new UiHandler(mContext);
        this.infoProvider = new ActivityInfoProvider(mContext);
        this.scriptEngineService = buildScriptEngineService();
        ScriptEngineService.setInstance(scriptEngineService);
        init();
    }

    public Application getApplication() {
        return application;
    }

    public LayoutInspector getLayoutInspector() {
        return layoutInspector;
    }

    public ScriptEngineManager getScriptEngineManager() {
        return scriptEngineManager;
    }

    public UiHandler getUiHandler() {
        return uiHandler;
    }

    public AppUtils getAppUtils() {
        if (appUtils == null) {
            appUtils = createAppUtils(mContext);
        }
        return appUtils;
    }

    public GlobalConsole getGlobalConsole() {
        if (globalConsole == null) {
            globalConsole = createGlobalConsole();
        }
        return globalConsole;
    }

    public ActivityInfoProvider getInfoProvider() {
        return infoProvider;
    }

    public ScriptEngineService getScriptEngineService() {
        return scriptEngineService;
    }

    protected AppUtils createAppUtils(Context context) {
        return new AppUtils(mContext);
    }

    protected GlobalConsole createGlobalConsole() {
        return new GlobalConsole(uiHandler);
    }

    protected void init() {
        addAccessibilityServiceDelegates();
        registerActivityLifecycleCallbacks();
        ResourceMonitor.setExceptionCreator(resource -> {
            Exception exception;
            if (org.mozilla.javascript.Context.getCurrentContext() != null) {
                exception = new WrappedException(new UnclosedResourceException(resource));
            } else {
                exception = new UnclosedResourceException(resource);
            }
            exception.fillInStackTrace();
            return exception;
        });
        //        ResourceMonitor.setUnclosedResourceDetectedHandler(detectedException -> mGlobalConsole.error(detectedException));
        ResourceMonitor.setUnclosedResourceDetectedHandler(data -> getGlobalConsole().error(
                data
        ));
        /*      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            mContext.startForegroundService(new Intent(mContext, CaptureForegroundService.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }*/
    }

    public abstract void ensureAccessibilityServiceEnabled();

    protected ScriptEngineService buildScriptEngineService() {
        initScriptEngineManager();
        return new ScriptEngineServiceBuilder()
                .uiHandler(uiHandler)
                .globalConsole(getGlobalConsole())
                .engineManger(scriptEngineManager)
                .build();
    }

    protected void initScriptEngineManager() {
        scriptEngineManager.registerEngine(JavaScriptSource.ENGINE, () -> {
            LoopBasedJavaScriptEngine engine = new LoopBasedJavaScriptEngine(mContext);
            engine.setRuntime(createRuntime());
            return engine;
        });
        initContextFactory();
        scriptEngineManager.registerEngine(AutoFileSource.ENGINE, () -> new RootAutomatorEngine(mContext));
    }

    protected void initContextFactory() {
        ContextFactory.initGlobal(new AndroidContextFactory(new File(mContext.getCacheDir(), "classes")));
    }

    protected ScriptRuntime createRuntime() {
        return new ScriptRuntime.Builder()
                .setConsole(new ConsoleImpl(uiHandler, getGlobalConsole()))
                .setScreenCaptureRequester(mScreenCaptureRequester)
                .setAccessibilityBridge(new AccessibilityBridgeImpl(uiHandler))
                .setUiHandler(uiHandler)
                .setAppUtils(getAppUtils())
                .setEngineService(scriptEngineService)
                .setShellSupplier(() -> new Shell(mContext, true))
                .build();
    }

    protected void registerActivityLifecycleCallbacks() {
        application.registerActivityLifecycleCallbacks(new SimpleActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                ScreenMetrics.initIfNeeded(activity);
                getAppUtils().setCurrentActivity(activity);
            }

            @Override
            public void onActivityPaused(Activity activity) {
                getAppUtils().setCurrentActivity(null);
            }

            @Override
            public void onActivityResumed(Activity activity) {
                getAppUtils().setCurrentActivity(activity);
            }
        });
    }

    private void addAccessibilityServiceDelegates() {
        AccessibilityService.addDelegate(100, infoProvider);
        AccessibilityService.addDelegate(200, mNotificationObserver);
        AccessibilityService.addDelegate(300, accessibilityActionRecorder);
    }

    public abstract void waitForAccessibilityServiceEnabled();

    protected AccessibilityConfig createAccessibilityConfig() {
        return new AccessibilityConfig();
    }

    private class AccessibilityBridgeImpl extends AccessibilityBridge {

        AccessibilityBridgeImpl(UiHandler uiHandler) {
            super(mContext, createAccessibilityConfig(), uiHandler);
        }

        @Override
        public void ensureServiceEnabled() {
            AutoJs.this.ensureAccessibilityServiceEnabled();
        }

        @Override
        public void waitForServiceEnabled() {
            AutoJs.this.waitForAccessibilityServiceEnabled();
        }

        @Override
        public AccessibilityService getService() {
            return AccessibilityService.getInstance();
        }

        @Override
        public ActivityInfoProvider getInfoProvider() {
            return AutoJs.this.getInfoProvider();
        }

        @Override
        public AccessibilityNotificationObserver getNotificationObserver() {
            return mNotificationObserver;
        }
    }
}

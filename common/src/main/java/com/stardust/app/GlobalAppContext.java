package com.stardust.app;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.core.content.ContextCompat;

/**
 * Created by Stardust on 2018/3/22.
 * <p>
 * 由 Kotlin {@code object GlobalAppContext} 转换而来。
 * <ul>
 *     <li>带 {@code @JvmStatic} 的成员保持为 static 方法；</li>
 *     <li>不带 {@code @JvmStatic} 的成员（{@code set}、{@code getColor}）保持为实例方法；</li>
 *     <li>保留 {@code public static final GlobalAppContext INSTANCE}。</li>
 * </ul>
 */
public final class GlobalAppContext {

    public static final String TAG = "GlobalAppContext";

    public static final GlobalAppContext INSTANCE = new GlobalAppContext();

    @SuppressLint("StaticFieldLeak")
    private static Context sApplicationContext = null;
    private static Handler sHandler = null;
    private static BuildConfig buildConfig = null;

    private GlobalAppContext() {
    }

    /**
     * 原 Kotlin {@code @JvmStatic lateinit var buildConfig}（private set）。
     */
    public static BuildConfig getBuildConfig() {
        if (buildConfig == null) {
            throw new IllegalStateException("lateinit property buildConfig has not been initialized");
        }
        return buildConfig;
    }

    /**
     * 原 Kotlin {@code @JvmStatic val autojsPackageName}。
     */
    public static String getAutojsPackageName() {
        return getBuildConfig().APPLICATION_ID;
    }

    public void set(Application a, BuildConfig buildConfig) {
        GlobalAppContext.buildConfig = buildConfig;
        Log.i(TAG, buildConfig.toString());
        sHandler = new Handler(Looper.getMainLooper());
        sApplicationContext = a.getApplicationContext();
    }

    public static Context get() {
        if (sApplicationContext == null) {
            throw new IllegalStateException("Call GlobalAppContext.set() to set a application context");
        }
        return sApplicationContext;
    }

    public static String getString(int resId) {
        return get().getString(resId);
    }

    public static String getString(int resId, Object... formatArgs) {
        return get().getString(resId, formatArgs);
    }

    public int getColor(int id) {
        return ContextCompat.getColor(get(), id);
    }

    public static void toast(String message) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            com.stardust.ToastKt.toast(get(), message);
            return;
        }
        sHandler.post(new Runnable() {
            @Override
            public void run() {
                com.stardust.ToastKt.toast(get(), message);
            }
        });
    }

    public static void toast(int resId) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            com.stardust.ToastKt.toast(get(), resId);
            return;
        }
        sHandler.post(new Runnable() {
            @Override
            public void run() {
                com.stardust.ToastKt.toast(get(), resId);
            }
        });
    }

    public static void toast(int resId, Object... args) {
        toast(false, resId, args);
    }

    public static void toast(boolean isLongToast, int resId, Object... args) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            com.stardust.ToastKt.toast(get(), getString(resId, args), isLongToast);
            return;
        }
        sHandler.post(new Runnable() {
            @Override
            public void run() {
                com.stardust.ToastKt.toast(get(), getString(resId, args), isLongToast);
            }
        });
    }

    public static void post(Runnable r) {
        sHandler.post(r);
    }

    public static void postDelayed(Runnable r, long m) {
        sHandler.postDelayed(r, m);
    }

    /**
     * 原 Kotlin {@code @JvmStatic @get:Synchronized val appName}。
     */
    public static synchronized String getAppName() {
        try {
            android.content.pm.PackageManager packageManager = get().getPackageManager();
            android.content.pm.PackageInfo packageInfo = packageManager.getPackageInfo(
                    get().getPackageName(), 0
            );
            return packageManager.getApplicationLabel(packageInfo.applicationInfo).toString();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    /**
     * 原 Kotlin {@code @JvmStatic @get:Synchronized val appIcon}。
     */
    public static synchronized Drawable getAppIcon() {
        try {
            android.content.pm.PackageManager packageManager = get().getPackageManager();
            android.content.pm.PackageInfo packageInfo = packageManager.getPackageInfo(
                    get().getPackageName(), 0
            );
            return packageManager.getApplicationIcon(packageInfo.applicationInfo);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}

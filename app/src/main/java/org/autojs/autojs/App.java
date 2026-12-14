package org.autojs.autojs;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.multidex.MultiDexApplication;
import androidx.work.Configuration;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.flurry.android.FlurryAgent;
import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.core.ui.inflater.ImageLoader;
import com.stardust.autojs.core.ui.inflater.util.Drawables;
import com.stardust.theme.ThemeColor;
import com.tencent.bugly.Bugly;
import com.tencent.bugly.crashreport.CrashReport;
import org.autojs.autojs.autojs.AutoJs;
import org.autojs.autojs.autojs.key.GlobalKeyObserver;
import org.autojs.autojs.external.receiver.DynamicBroadcastReceivers;
import org.autojs.autojs.theme.ThemeColorManagerCompat;
import org.autojs.autojs.timing.TimedTaskManager;
import org.autojs.autojs.timing.TimedTaskScheduler;
import org.autojs.autojs.tool.CrashHandler;
import org.autojs.autojs.ui.error.ErrorReportActivity;
import org.autojs.autoxjs.BuildConfig;
import org.autojs.autoxjs.R;

import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * Created by Stardust on 2017/1/27.
 * <p>
 * 由 Kotlin {@code class App : MultiDexApplication(), Configuration.Provider} 转换而来。
 * <p>
 * 注意：Kotlin 的 {@code companion object} 转换为嵌套的 {@link Companion} 类 +
 * {@code public static final App Companion} 字段，并额外提供 {@link #getApp()} 静态转发方法，
 * 以便 Java 侧 {@code App.getApp()} 与原 Kotlin 侧 {@code App.app} 语义一致。
 */
public class App extends MultiDexApplication implements Configuration.Provider {

    private static final String TAG = "App";

    private static final String BUGLY_APP_ID = "19b3607b53";

    /**
     * 原 Kotlin {@code lateinit var dynamicBroadcastReceivers: DynamicBroadcastReceivers private set}。
     */
    private DynamicBroadcastReceivers dynamicBroadcastReceivers;

    public DynamicBroadcastReceivers getDynamicBroadcastReceivers() {
        if (dynamicBroadcastReceivers == null) {
            throw new IllegalStateException("lateinit property dynamicBroadcastReceivers has not been initialized");
        }
        return dynamicBroadcastReceivers;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            GlobalAppContext.INSTANCE.set(this, com.stardust.app.BuildConfig.generate(BuildConfig.class));
        } catch (Exception e) {
            // 原 Kotlin 中 generate() 声明的受检异常在 Kotlin 侧无需处理，此处包装为运行时异常。
            throw new RuntimeException(e);
        }
        Companion.instance = new WeakReference<>(this);
        setUpStaticsTool();
        setUpDebugEnvironment();
        init();
    }

    private void setUpStaticsTool() {
        if (BuildConfig.DEBUG) {
            return;
        }
        new FlurryAgent.Builder()
                .withLogEnabled(BuildConfig.DEBUG)
                .build(this, "D42MH48ZN4PJC5TKNYZD");
    }

    private void setUpDebugEnvironment() {
        Bugly.isDev = false;
        CrashHandler crashHandler = new CrashHandler(ErrorReportActivity.class);

        CrashReport.UserStrategy strategy = new CrashReport.UserStrategy(getApplicationContext());
        strategy.setCrashHandleCallback(crashHandler);

        CrashReport.initCrashReport(getApplicationContext(), BUGLY_APP_ID, false, strategy);

        crashHandler.setBuglyHandler(Thread.getDefaultUncaughtExceptionHandler());
        Thread.setDefaultUncaughtExceptionHandler(crashHandler);
    }

    private void init() {
        ThemeColorManagerCompat.init(
                this,
                new ThemeColor(
                        ContextCompat.getColor(this, R.color.colorPrimary),
                        ContextCompat.getColor(this, R.color.colorPrimaryDark),
                        ContextCompat.getColor(this, R.color.colorAccent)
                )
        );
        AutoJs.initInstance(this);
        if (Pref.isRunningVolumeControlEnabled()) {
            GlobalKeyObserver.init();
        }
        setupDrawableImageLoader();
        TimedTaskScheduler.init(this);
        initDynamicBroadcastReceivers();
    }

    @SuppressLint("CheckResult")
    private void initDynamicBroadcastReceivers() {
        dynamicBroadcastReceivers = new DynamicBroadcastReceivers(this);
        ArrayList<String> localActions = new ArrayList<>();
        ArrayList<String> actions = new ArrayList<>();
        TimedTaskManager.INSTANCE.getAllIntentTasks()
                .filter(task -> task.getAction() != null)
                .doOnComplete(() -> {
                    if (!localActions.isEmpty()) {
                        dynamicBroadcastReceivers.register(localActions, true);
                    }
                    if (!actions.isEmpty()) {
                        dynamicBroadcastReceivers.register(actions, false);
                    }
                    //noinspection deprecation
                    LocalBroadcastManager.getInstance(getApplicationContext()).sendBroadcast(
                            new Intent(
                                    DynamicBroadcastReceivers.ACTION_STARTUP
                            )
                    );
                })
                .subscribe(intentTask -> {
                    if (intentTask.isLocal()) {
                        String action = intentTask.getAction();
                        if (action != null) {
                            localActions.add(action);
                        }
                    } else {
                        String action = intentTask.getAction();
                        if (action != null) {
                            actions.add(action);
                        }
                    }
                }, throwable -> throwable.printStackTrace());
    }

    private void setupDrawableImageLoader() {
        Drawables.setDefaultImageLoader(new ImageLoader() {
            @Override
            public void loadInto(ImageView imageView, Uri uri) {
                Glide.with(imageView)
                        .load(uri)
                        .into(imageView);
            }

            @Override
            public void loadIntoBackground(View view, Uri uri) {
                Glide.with(view)
                        .load(uri)
                        .into(new SimpleTarget<Drawable>() {
                            @Override
                            public void onResourceReady(Drawable resource, Transition<? super Drawable> transition) {
                                view.setBackground(resource);
                            }
                        });
            }

            @Override
            public Drawable load(View view, Uri uri) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void load(View view, Uri uri, ImageLoader.DrawableCallback drawableCallback) {
                Glide.with(view)
                        .load(uri)
                        .into(new SimpleTarget<Drawable>() {
                            @Override
                            public void onResourceReady(Drawable resource, Transition<? super Drawable> transition) {
                                drawableCallback.onLoaded(resource);
                            }
                        });
            }

            @Override
            public void load(View view, Uri uri, ImageLoader.BitmapCallback bitmapCallback) {
                Glide.with(view)
                        .asBitmap()
                        .load(uri)
                        .into(new SimpleTarget<Bitmap>() {
                            @Override
                            public void onResourceReady(Bitmap resource, Transition<? super Bitmap> transition) {
                                bitmapCallback.onLoaded(resource);
                            }
                        });
            }
        });
    }

    /**
     * 原 Kotlin {@code companion object}。
     */
    public static final class Companion {

        /**
         * 原 Kotlin {@code private lateinit var instance: WeakReference<App>}。
         */
        private WeakReference<App> instance;

        private Companion() {
        }

        /**
         * 原 Kotlin {@code val app: App get() = instance.get()!!}。
         */
        public App getApp() {
            if (instance == null) {
                throw new IllegalStateException("lateinit property instance has not been initialized");
            }
            App app = instance.get();
            if (app == null) {
                throw new NullPointerException();
            }
            return app;
        }
    }

    public static final Companion Companion = new Companion();

    /**
     * 静态转发方法，等价于原 Kotlin 的 {@code App.app}。
     */
    public static App getApp() {
        return App.Companion.getApp();
    }

    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setMinimumLoggingLevel(android.util.Log.INFO)
                .build();
    }

}

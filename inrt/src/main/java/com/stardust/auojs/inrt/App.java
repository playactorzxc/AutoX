package com.stardust.auojs.inrt;

import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.fanjun.keeplive.KeepLive;
import com.fanjun.keeplive.config.ForegroundNotification;
import com.fanjun.keeplive.config.ForegroundNotificationClickListener;
import com.google.mlkit.common.MlKit;
import com.linsh.utilseverywhere.Utils;
import com.stardust.app.GlobalAppContext;
import com.stardust.auojs.inrt.autojs.AutoJs;
import com.stardust.auojs.inrt.autojs.GlobalKeyObserver;
import com.stardust.auojs.inrt.pluginclient.AutoXKeepLiveService;
import com.stardust.autojs.core.ui.inflater.ImageLoader;
import com.stardust.autojs.core.ui.inflater.util.Drawables;
import com.stardust.autojs.execution.ScriptExecuteActivity;

import org.autojs.autoxjs.inrt.BuildConfig;
import org.autojs.autoxjs.inrt.R;

/**
 * Created by Stardust on 2017/7/1.
 * <p>
 * 由 Kotlin {@code class App : Application()} 转换而来。
 */
public class App extends Application {

    public String TAG = "inrt.application";

    @Override
    public void onCreate() {
        super.onCreate();
        initGlobalAppContext(this);
        MlKit.initialize(this);
        Utils.init(this);
        AutoJs.initInstance(this);
        GlobalKeyObserver.init();
        Drawables.setDefaultImageLoader(new ImageLoader() {
            @Override
            public void loadInto(ImageView imageView, Uri uri) {
                Glide.with(App.this)
                        .load(uri)
                        .into(imageView);
            }

            @Override
            public void loadIntoBackground(View view, Uri uri) {
                Glide.with(App.this)
                        .load(uri)
                        .into(new SimpleTarget<Drawable>() {
                            @Override
                            public void onResourceReady(@Nullable Drawable resource,
                                                       @Nullable Transition<? super Drawable> transition) {
                                view.setBackground(resource);
                            }
                        });
            }

            @Override
            public Drawable load(View view, Uri uri) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void load(View view, Uri uri, final ImageLoader.DrawableCallback drawableCallback) {
                Glide.with(App.this)
                        .load(uri)
                        .into(new SimpleTarget<Drawable>() {
                            @Override
                            public void onResourceReady(@Nullable Drawable resource,
                                                       @Nullable Transition<? super Drawable> transition) {
                                drawableCallback.onLoaded(resource);
                            }
                        });
            }

            @Override
            public void load(View view, Uri uri, final ImageLoader.BitmapCallback bitmapCallback) {
                Glide.with(App.this)
                        .asBitmap()
                        .load(uri)
                        .into(new SimpleTarget<Bitmap>() {
                            @Override
                            public void onResourceReady(@Nullable Bitmap resource,
                                                       @Nullable Transition<? super Bitmap> transition) {
                                bitmapCallback.onLoaded(resource);
                            }
                        });
            }
        });

        //启动保活服务
        KeepLive.useSilenceMusice(false);
        SharedPreferences sharedPreferences =
                PreferenceManager.getDefaultSharedPreferences(this);
        boolean keepRunningWithForegroundService = sharedPreferences.getBoolean(
                getString(R.string.key_keep_running_with_foreground_service),
                false
        );
        if (keepRunningWithForegroundService) {
            //定义前台服务的通知点击事件
            ForegroundNotification foregroundNotification = new ForegroundNotification(
                    GlobalAppContext.getAppName() + "正在运行中",
                    "点击打开【" + GlobalAppContext.getAppName() + "】",
                    R.mipmap.ic_launcher,
                    new ForegroundNotificationClickListener() {
                        @Override
                        public void foregroundNotificationClick(Context context, Intent intent) {
                            Log.d(TAG, "foregroundNotificationClick: ");
                            Intent splashActivityintent = new Intent(context, ScriptExecuteActivity.class);
                            splashActivityintent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(splashActivityintent);
                        }
                    }
            );
            KeepLive.startWork(
                    this,
                    KeepLive.RunMode.ENERGY,
                    foregroundNotification,
                    new AutoXKeepLiveService()
            );
        }

        if (BuildConfig.isMarket) {
            showNotification(this);
        }
    }

    private void showNotification(Context context) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder builder = new Notification.Builder(context);
        builder.setWhen(System.currentTimeMillis())
                .setOngoing(true)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(GlobalAppContext.getAppName() + "保持运行中")
                .setContentText("点击打开【" + GlobalAppContext.getAppName() + "】")
                .setDefaults(NotificationCompat.FLAG_ONGOING_EVENT)
                .setPriority(Notification.PRIORITY_MAX);
        //SDK版本>=21才能设置悬挂式通知栏
        builder.setCategory(String.valueOf(Notification.FLAG_ONGOING_EVENT))
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        Intent intent = new Intent(context, SplashActivity.class);
        PendingIntent pi =
                PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT);
        builder.setContentIntent(pi);
        manager.notify(null, 0, builder.build());
    }

    /**
     * 原 Kotlin：{@code GlobalAppContext.set(this, com.stardust.app.BuildConfig.generate(BuildConfig::class.java))}。
     * <p>
     * {@code com.stardust.app.BuildConfig.generate} 声明了 checked {@code Exception}，
     * 而 Kotlin 不区分 checked exception，故这里用 sneaky-throw 原样抛出同一个异常对象，
     * 避免改变异常类型与传播路径。
     */
    private static void initGlobalAppContext(Application application) {
        try {
            GlobalAppContext.INSTANCE.set(application,
                    com.stardust.app.BuildConfig.generate(BuildConfig.class));
        } catch (Exception e) {
            App.<Void, RuntimeException>sneakyThrow(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T, E extends Throwable> T sneakyThrow(Throwable t) throws E {
        throw (E) t;
    }

    public String getTAG() {
        return TAG;
    }

    public void setTAG(String TAG) {
        this.TAG = TAG;
    }
}

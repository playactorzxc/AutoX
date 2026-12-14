package com.stardust.autojs.core.image.capture;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.projection.MediaProjection;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;

import com.stardust.autojs.R;

/**
 * Created by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 */
public class CaptureForegroundService extends Service {

    private static final String TAG = "CaptureService";
    private static final String STOP = "STOP_SERVICE";
    private static final int NOTIFICATION_ID = 2;
    private static final String CHANNEL_ID = CaptureForegroundService.class.getName() + ".foreground";
    private static final String NOTIFICATION_TITLE = "前台截图服务运行中";

    private static MediaProjection mediaProjection = null;

    public final MediaProjection.Callback callback = new MediaProjection.Callback() {
        @Override
        public void onStop() {
            stopSelf();
        }
    };

    public static MediaProjection getMediaProjection() {
        return mediaProjection;
    }

    public static void setMediaProjection(MediaProjection mediaProjection) {
        CaptureForegroundService.mediaProjection = mediaProjection;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        if (intent.getAction() != null && intent.getAction().equals(STOP)) {
            Log.i(TAG, "stopSelf");
            stopSelf();
        }
        MediaProjection projection = mediaProjection;
        if (projection != null) {
            projection.registerCallback(callback, new Handler(getMainLooper()));
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NOTIFICATION_ID, buildNotification());
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createNotificationChannel();
        }
        int flags =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent contentIntent = PendingIntent.getActivity(
                this, 0,
                new Intent(this, ScreenCaptureRequestActivity.class), flags
        );
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(NOTIFICATION_TITLE)
                .setSmallIcon(R.drawable.autojs_logo)
                .setWhen(System.currentTimeMillis())
                .setContentIntent(contentIntent)
                .addAction(createExitAction())
                .setChannelId(CHANNEL_ID)
                .setVibrate(new long[0])
                .build();
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void createNotificationChannel() {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                NOTIFICATION_TITLE,
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription(NOTIFICATION_TITLE);
        channel.enableLights(false);
        manager.createNotificationChannel(channel);
    }

    private NotificationCompat.Action createExitAction() {
        PendingIntent pendingIntent = PendingIntent.getService(
                this, 12,
                new Intent(this, CaptureForegroundService.class).setAction(STOP),
                PendingIntent.FLAG_IMMUTABLE
        );
        return new NotificationCompat.Action.Builder(
                null,
                "停止截图",
                pendingIntent
        ).build();
    }

    private void removeNotification() {
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIFICATION_ID);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        MediaProjection projection = mediaProjection;
        if (projection != null) {
            projection.unregisterCallback(callback);
            projection.stop();
        }
        removeNotification();
        stopForeground(true);
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static MediaProjection getMediaProjection() {
            return mediaProjection;
        }

        public static void setMediaProjection(MediaProjection mediaProjection) {
            CaptureForegroundService.mediaProjection = mediaProjection;
        }
    }
}

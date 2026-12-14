package com.stardust.notification;

import android.os.Build;
import android.service.notification.StatusBarNotification;

import androidx.annotation.RequiresApi;

import com.stardust.view.accessibility.NotificationListener;

import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Created by Stardust on 2017/10/30.
 */

@RequiresApi(api = Build.VERSION_CODES.JELLY_BEAN_MR2)
public class NotificationListenerService extends android.service.notification.NotificationListenerService {

    private final CopyOnWriteArrayList<NotificationListener> mNotificationListeners = new CopyOnWriteArrayList<>();

    @Override
    public void onCreate() {
        super.onCreate();
        Companion.setInstance(this);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn, RankingMap rankingMap) {
        onNotificationPosted(sbn);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        for (NotificationListener listener : mNotificationListeners) {
            listener.onNotification(com.stardust.notification.Notification.create(
                    sbn.getNotification(), sbn.getPackageName()));
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn, RankingMap rankingMap) {
    }

    public void addListener(NotificationListener listener) {
        mNotificationListeners.add(listener);
    }

    public boolean removeListener(NotificationListener listener) {
        return mNotificationListeners.remove(listener);
    }


    @Override
    public void onDestroy() {
        super.onDestroy();
        Companion.setInstance(null);
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private static NotificationListenerService instance = null;

        public static NotificationListenerService getInstance() {
            return instance;
        }

        private static void setInstance(NotificationListenerService instance) {
            Companion.instance = instance;
        }
    }

    public static NotificationListenerService getInstance() {
        return Companion.getInstance();
    }
}

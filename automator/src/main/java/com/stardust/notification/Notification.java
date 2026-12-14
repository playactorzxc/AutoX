package com.stardust.notification;

import android.app.PendingIntent;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.RequiresApi;

import java.lang.reflect.Field;

/**
 * Created by Stardust on 2017/10/30.
 */

public final class Notification extends android.app.Notification {

    private final String packageName;

    private Notification(String packageName) {
        this.packageName = packageName;
    }

    public String getPackageName() {
        return packageName;
    }

    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    public String getText() {
        return Companion.getExtrasCompat(this).getString(EXTRA_TEXT);
    }

    @RequiresApi(api = Build.VERSION_CODES.KITKAT)
    public String getTitle() {
        return Companion.getExtrasCompat(this).getString(EXTRA_TITLE);
    }

    public void click() {
        try {
            PendingIntent contentIntent = this.contentIntent;
            if (contentIntent != null) {
                contentIntent.send();
            }
        } catch (PendingIntent.CanceledException e) {
            throw new RuntimeException(e);
        }

    }

    public void delete() {
        try {
            PendingIntent deleteIntent = this.deleteIntent;
            if (deleteIntent != null) {
                deleteIntent.send();
            }
        } catch (PendingIntent.CanceledException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public String toString() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            return "Notification{" +
                    "packageName='" + packageName + "', " +
                    "title='" + getTitle() + ", " +
                    "text='" + getText() + "'" +
                    "} ";
        } else {
            return super.toString();
        }
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        /**
         * {@code android.app.Notification.when} is a Java keyword, so it cannot be referenced
         * directly from Java. Since API 34 the deprecated getter/setter pair of that field was
         * removed from the public SDK, therefore the field is accessed reflectively.
         */
        private static final Field WHEN_FIELD;

        static {
            Field field = null;
            try {
                field = android.app.Notification.class.getField("when");
            } catch (NoSuchFieldException ignored) {
            }
            WHEN_FIELD = field;
        }

        private static Bundle getExtrasCompat(android.app.Notification n) {
            Bundle extras = n.extras;
            if (extras == null) {
                extras = new Bundle();
                n.extras = extras;
            }
            return extras;
        }

        public static Notification create(android.app.Notification n, String packageName) {
            Notification notification = new Notification(packageName);
            clone(n, notification);
            return notification;
        }

        @SuppressWarnings("deprecation")
        public static void clone(android.app.Notification from, android.app.Notification to) {
            if (WHEN_FIELD != null) {
                try {
                    WHEN_FIELD.setLong(to, WHEN_FIELD.getLong(from));
                } catch (IllegalAccessException ignored) {
                }
            }
            to.icon = from.icon;
            to.iconLevel = from.iconLevel;
            to.number = from.number;
            to.contentIntent = from.contentIntent;
            to.deleteIntent = from.deleteIntent;
            to.fullScreenIntent = from.fullScreenIntent;
            to.tickerText = from.tickerText;
            to.tickerView = from.tickerView;
            to.contentView = from.contentView;
            to.bigContentView = from.bigContentView;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                to.headsUpContentView = from.headsUpContentView;
                to.audioAttributes = from.audioAttributes;
                to.color = from.color;
                to.visibility = from.visibility;
                to.category = from.category;
                to.publicVersion = from.publicVersion;
            }
            to.largeIcon = from.largeIcon;
            to.sound = from.sound;
            to.audioStreamType = from.audioStreamType;
            to.vibrate = from.vibrate;
            to.ledARGB = from.ledARGB;
            to.ledOnMS = from.ledOnMS;
            to.ledOffMS = from.ledOffMS;
            to.defaults = from.defaults;
            to.flags = from.flags;
            to.priority = from.priority;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                to.extras = getExtrasCompat(from);
                to.actions = from.actions;
            }
        }
    }

    public static Notification create(android.app.Notification n, String packageName) {
        return Companion.create(n, packageName);
    }

    public static void clone(android.app.Notification from, android.app.Notification to) {
        Companion.clone(from, to);
    }

}

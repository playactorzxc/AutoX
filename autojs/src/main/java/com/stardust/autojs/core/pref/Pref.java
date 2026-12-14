package com.stardust.autojs.core.pref;

import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.stardust.app.GlobalAppContext;

/**
 * 等价于 Kotlin 的 {@code object Pref}。
 */
public final class Pref {

    public static final Pref INSTANCE = new Pref();

    private static SharedPreferences sPreferences = null;

    private Pref() {
    }

    private static SharedPreferences getPreferences() {
        if (sPreferences == null) {
            sPreferences = PreferenceManager.getDefaultSharedPreferences(GlobalAppContext.get());
        }
        return sPreferences;
    }

    public boolean isStableModeEnabled() {
        return getPreferences().getBoolean("key_stable_mode", false);
    }

    public boolean isGestureObservingEnabled() {
        return getPreferences().getBoolean("key_gesture_observing", false);
    }
}

package com.stardust.automator;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.RequiresApi;

import android.view.ViewConfiguration;

import com.stardust.concurrent.VolatileBox;
import com.stardust.concurrent.VolatileDispose;
import com.stardust.util.ScreenMetrics;

import kotlin.jvm.functions.Function0;

/**
 * Created by Stardust on 2017/5/16.
 */

public class GlobalActionAutomator {

    private final Handler mHandler;

    private final Function0<AccessibilityService> serviceProvider;

    private ScreenMetrics mScreenMetrics = null;

    public GlobalActionAutomator(Handler mHandler, Function0<AccessibilityService> serviceProvider) {
        this.mHandler = mHandler;
        this.serviceProvider = serviceProvider;
    }

    private AccessibilityService getService() {
        AccessibilityService service = serviceProvider.invoke();
        if (service == null) {
            throw new NullPointerException("serviceProvider.invoke() must not be null");
        }
        return service;
    }

    public void setScreenMetrics(ScreenMetrics screenMetrics) {
        mScreenMetrics = screenMetrics;
    }

    public boolean back() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
    }

    public boolean home() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
    }

    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    public boolean powerDialog() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG);
    }

    private boolean performGlobalAction(int globalAction) {
        return getService().performGlobalAction(globalAction);
    }

    public boolean notifications() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
    }

    public boolean quickSettings() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS);
    }

    public boolean recents() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
    }

    /**
     * Action to take a screenshot
     */
    @RequiresApi(Build.VERSION_CODES.P)
    public boolean takeScreenshot() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
    }

    /**
     * Action to lock the screen
     */
    @RequiresApi(Build.VERSION_CODES.P)
    public boolean lockScreen() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
    }

    /**
     * Action to dismiss the notification shade
     */
    @RequiresApi(Build.VERSION_CODES.S)
    public boolean dismissNotificationShade() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE);
    }

    /**
     * Action to send the KEYCODE_HEADSETHOOK KeyEvent, which is used to answer/hang up
     * calls and play/stop media
     */
    @RequiresApi(Build.VERSION_CODES.S)
    public boolean keyCodeHeadsetHook() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_KEYCODE_HEADSETHOOK);
    }

    /**
     * Action to trigger the Accessibility Shortcut. This shortcut has a hardware trigger
     * and can be activated by holding down the two volume keys.
     */
    @RequiresApi(Build.VERSION_CODES.S)
    public boolean accessibilityShortcut() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_SHORTCUT);
    }

    /**
     * Action to bring up the Accessibility Button’s chooser menu
     */
    @RequiresApi(Build.VERSION_CODES.S)
    public boolean accessibilityButtonChooser() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_BUTTON_CHOOSER);
    }

    /**
     * Action to trigger the Accessibility Button
     */
    @RequiresApi(Build.VERSION_CODES.S)
    public boolean accessibilityButton() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_BUTTON);
    }

    /**
     * Action to show Launcher’s all apps.
     */
    @RequiresApi(Build.VERSION_CODES.S)
    public boolean accessibilityAllApps() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_ALL_APPS);
    }

    /**
     * Action to trigger dpad up keyevent.
     */
//    @RequiresApi(Build.VERSION_CODES.Tiramisu)
    public boolean dpadUp() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_UP)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad down keyevent.
     */
//    @RequiresApi(Build.VERSION_CODES.Tiramisu)
    public boolean dpadDown() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_DOWN)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad right keyevent.
     */
//    @RequiresApi(Build.VERSION_CODES.Tiramisu)
    public boolean dpadRight() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_RIGHT)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad left keyevent.
     */
//    @RequiresApi(Build.VERSION_CODES.Tiramisu)
    public boolean dpadLeft() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_LEFT)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad center keyevent.
     */
//    @RequiresApi(Build.VERSION_CODES.Tiramisu)
    public boolean dpadCenter() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_CENTER)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean splitScreen() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean gesture(long start, long duration, int[]... points) {
        Path path = pointsToPath(points);
        return gestures(new GestureDescription.StrokeDescription(path, start, duration));
    }

    private Path pointsToPath(int[][] points) {
        Path path = new Path();
        path.moveTo(scaleX(points[0][0]), scaleY(points[0][1]));
        for (int i = 1; i < points.length; i++) {
            int[] point = points[i];
            path.lineTo(scaleX(point[0]), scaleY(point[1]));
        }
        return path;
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public void gestureAsync(long start, long duration, int[]... points) {
        Path path = pointsToPath(points);
        gesturesAsync(new GestureDescription.StrokeDescription(path, start, duration));
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean gestures(GestureDescription.StrokeDescription... strokes) {
        GestureDescription.Builder builder = new GestureDescription.Builder();
        for (GestureDescription.StrokeDescription stroke : strokes) {
            builder.addStroke(stroke);
        }
        Handler handler = mHandler;
        if (handler == null) {
            return gesturesWithoutHandler(builder.build());
        } else {
            return gesturesWithHandler(handler, builder.build());
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    private boolean gesturesWithHandler(Handler handler, GestureDescription description) {
        VolatileDispose<Boolean> result = new VolatileDispose<>();
        getService().dispatchGesture(description, new AccessibilityService.GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                result.setAndNotify(true);
            }

            @Override
            public void onCancelled(GestureDescription gestureDescription) {
                result.setAndNotify(false);
            }
        }, handler);
        return result.blockedGet();
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    private boolean gesturesWithoutHandler(GestureDescription description) {
        prepareLooperIfNeeded();
        VolatileBox<Boolean> result = new VolatileBox<>(false);
        Looper looper = Looper.myLooper();
        Handler handler = looper != null ? new Handler(looper) : null;
        getService().dispatchGesture(description, new AccessibilityService.GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription gestureDescription) {
                result.set(true);
                quitLoop();
            }

            @Override
            public void onCancelled(GestureDescription gestureDescription) {
                result.set(false);
                quitLoop();
            }
        }, handler);
        Looper.loop();
        return result.get();
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public void gesturesAsync(GestureDescription.StrokeDescription... strokes) {
        GestureDescription.Builder builder = new GestureDescription.Builder();
        for (GestureDescription.StrokeDescription stroke : strokes) {
            builder.addStroke(stroke);
        }
        getService().dispatchGesture(builder.build(), null, null);
    }

    private void quitLoop() {
        Looper looper = Looper.myLooper();
        if (looper != null) {
            looper.quit();
        }
    }

    private void prepareLooperIfNeeded() {
        if (Looper.myLooper() == null) {
            Looper.prepare();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean click(int x, int y) {
        return press(x, y, ViewConfiguration.getTapTimeout() + 50);
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean press(int x, int y, int delay) {
        return gesture(0, delay, new int[]{x, y});
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean longClick(int x, int y) {
        return gesture(0, (long) (ViewConfiguration.getLongPressTimeout() + 200), new int[]{x, y});
    }

    private int scaleX(int x) {
        return mScreenMetrics != null ? mScreenMetrics.scaleX(x) : x;
    }

    private int scaleY(int y) {
        // NOTE: keep the original behaviour, scaleY() delegates to scaleX()
        return mScreenMetrics != null ? mScreenMetrics.scaleX(y) : y;
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean swipe(int x1, int y1, int x2, int y2, long delay) {
        return gesture(0, delay, new int[]{x1, y1}, new int[]{x2, y2});
    }
}

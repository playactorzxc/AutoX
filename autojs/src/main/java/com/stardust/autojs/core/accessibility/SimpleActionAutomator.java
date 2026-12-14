package com.stardust.autojs.core.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.annotation.RequiresApi;

import com.stardust.autojs.annotation.ScriptInterface;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.accessibility.AccessibilityConfig;
import com.stardust.automator.GlobalActionAutomator;
import com.stardust.automator.UiObject;
import com.stardust.automator.simple_action.ActionFactory;
import com.stardust.automator.simple_action.ActionTarget;
import com.stardust.automator.simple_action.SimpleAction;
import com.stardust.util.DeveloperUtils;
import com.stardust.util.ScreenMetrics;

import java.util.ArrayList;
import java.util.List;

import kotlin.jvm.functions.Function0;

/**
 * Created by Stardust on 2017/4/2.
 */
public class SimpleActionAutomator {

    private final AccessibilityBridge mAccessibilityBridge;
    private final ScriptRuntime mScriptRuntime;

    private GlobalActionAutomator mGlobalActionAutomator = null;

    private ScreenMetrics mScreenMetrics = null;

    public SimpleActionAutomator(AccessibilityBridge mAccessibilityBridge,
                                  ScriptRuntime mScriptRuntime) {
        this.mAccessibilityBridge = mAccessibilityBridge;
        this.mScriptRuntime = mScriptRuntime;
    }

    private boolean isRunningPackageSelf() {
        return DeveloperUtils.isSelfPackage(mAccessibilityBridge.getInfoProvider().getLatestPackage());
    }

    @ScriptInterface
    public ActionTarget text(String text, int i) {
        return new ActionTarget.TextActionTarget(text, i);
    }

    @ScriptInterface
    public ActionTarget bounds(int left, int top, int right, int bottom) {
        return new ActionTarget.BoundsActionTarget(new Rect(left, top, right, bottom));
    }

    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    @ScriptInterface
    public ActionTarget editable(int i) {
        ScriptRuntime.requiresApi(Build.VERSION_CODES.LOLLIPOP);
        return new ActionTarget.EditableActionTarget(i);
    }

    @ScriptInterface
    public ActionTarget id(String id) {
        return new ActionTarget.IdActionTarget(id);
    }

    @ScriptInterface
    public boolean click(ActionTarget target) {
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_CLICK));
    }

    @ScriptInterface
    public boolean longClick(ActionTarget target) {
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_LONG_CLICK));
    }

    @ScriptInterface
    public boolean scrollUp(ActionTarget target) {
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD));
    }

    @ScriptInterface
    public boolean scrollDown(ActionTarget target) {
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD));
    }

    @ScriptInterface
    public boolean scrollBackward(int i) {
        return performAction(ActionFactory.INSTANCE.createScrollAction(
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, i));
    }

    @ScriptInterface
    public boolean scrollForward(int i) {
        return performAction(ActionFactory.INSTANCE.createScrollAction(
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, i));
    }

    @ScriptInterface
    public boolean scrollMaxBackward() {
        return performAction(ActionFactory.INSTANCE.createScrollMaxAction(
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD));
    }

    @ScriptInterface
    public boolean scrollMaxForward() {
        return performAction(ActionFactory.INSTANCE.createScrollMaxAction(
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD));
    }

    @ScriptInterface
    public boolean focus(ActionTarget target) {
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_FOCUS));
    }

    @ScriptInterface
    public boolean select(ActionTarget target) {
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_SELECT));
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    public boolean setText(ActionTarget target, String text) {
        ScriptRuntime.requiresApi(Build.VERSION_CODES.LOLLIPOP);
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_SET_TEXT, text));
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    public boolean appendText(ActionTarget target, String text) {
        ScriptRuntime.requiresApi(Build.VERSION_CODES.LOLLIPOP);
        return performAction(target.createAction(UiObject.ACTION_APPEND_TEXT, text));
    }

    @ScriptInterface
    public boolean back() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
    }

    @ScriptInterface
    public boolean home() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    public boolean powerDialog() {
        ScriptRuntime.requiresApi(Build.VERSION_CODES.LOLLIPOP);
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG);
    }

    @ScriptInterface
    public boolean notifications() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
    }

    @ScriptInterface
    public boolean quickSettings() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS);
    }

    @ScriptInterface
    public boolean recents() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean splitScreen() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);
    }

    /**
     * Action to take a screenshot
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.P)
    public boolean takeScreenshot() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
    }

    /**
     * Action to lock the screen
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.P)
    public boolean lockScreen() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
    }

    /**
     * Action to dismiss the notification shade
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.S)
    public boolean dismissNotificationShade() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE);
    }

    /**
     * Action to send the KEYCODE_HEADSETHOOK KeyEvent, which is used to answer/hang up
     * calls and play/stop media
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.S)
    public boolean keyCodeHeadsetHook() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_KEYCODE_HEADSETHOOK);
    }

    /**
     * Action to trigger the Accessibility Shortcut. This shortcut has a hardware trigger
     * and can be activated by holding down the two volume keys.
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.S)
    public boolean accessibilityShortcut() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_SHORTCUT);
    }

    /**
     * Action to bring up the Accessibility Button’s chooser menu
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.S)
    public boolean accessibilityButtonChooser() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_BUTTON_CHOOSER);
    }

    /**
     * Action to trigger the Accessibility Button
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.S)
    public boolean accessibilityButton() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_BUTTON);
    }

    /**
     * Action to show Launcher’s all apps.
     */
    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.S)
    public boolean accessibilityAllApps() {
        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_ALL_APPS);
    }

    /**
     * Action to trigger dpad up keyevent.
     */
    @ScriptInterface
//    @RequiresApi(api = Build.VERSION_CODES.Tiramisu)
    public boolean dpadUp() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_UP)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad down keyevent.
     */
    @ScriptInterface
//    @RequiresApi(api = Build.VERSION_CODES.Tiramisu)
    public boolean dpadDown() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_DOWN)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad right keyevent.
     */
    @ScriptInterface
//    @RequiresApi(api = Build.VERSION_CODES.Tiramisu)
    public boolean dpadRight() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_RIGHT)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad left keyevent.
     */
    @ScriptInterface
//    @RequiresApi(api = Build.VERSION_CODES.Tiramisu)
    public boolean dpadLeft() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_LEFT)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    /**
     * Action to trigger dpad center keyevent.
     */
    @ScriptInterface
//    @RequiresApi(api = Build.VERSION_CODES.Tiramisu)
    public boolean dpadCenter() {
//        return performGlobalAction(AccessibilityService.GLOBAL_ACTION_DPAD_CENTER)
        // TODO: 待适配Api Tiramisu
        return false;
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean gesture(long start, long duration, int[]... points) {
        prepareForGesture();
        return mGlobalActionAutomator.gesture(start, duration, points);
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public void gestureAsync(long start, long duration, int[]... points) {
        prepareForGesture();
        mGlobalActionAutomator.gestureAsync(start, duration, points);
    }

    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean gestures(Object strokes) {
        prepareForGesture();
        return mGlobalActionAutomator.gestures(
                (GestureDescription.StrokeDescription[]) strokes);
    }

    //如果这里用GestureDescription.StrokeDescription[]为参数，安卓7.0以下会因为找不到这个类而报错
    @RequiresApi(api = Build.VERSION_CODES.N)
    public void gesturesAsync(Object strokes) {
        prepareForGesture();
        mGlobalActionAutomator.gesturesAsync(
                (GestureDescription.StrokeDescription[]) strokes);
    }

    private void prepareForGesture() {
        ScriptRuntime.requiresApi(24);
        if (mGlobalActionAutomator == null) {
            mGlobalActionAutomator = new GlobalActionAutomator(
                    new Handler(mScriptRuntime.loopers.getServantLooper()),
                    new Function0<android.accessibilityservice.AccessibilityService>() {
                        @Override
                        public android.accessibilityservice.AccessibilityService invoke() {
                            ensureAccessibilityServiceEnabled();
                            com.stardust.view.accessibility.AccessibilityService service =
                                    mAccessibilityBridge.getService();
                            if (service == null) {
                                throw new NullPointerException("service is null");
                            }
                            return service;
                        }
                    });
        }
        mGlobalActionAutomator.setScreenMetrics(mScreenMetrics);
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean click(int x, int y) {
        prepareForGesture();
        return mGlobalActionAutomator.click(x, y);
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean press(int x, int y, int delay) {
        prepareForGesture();
        return mGlobalActionAutomator.press(x, y, delay);
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean longClick(int x, int y) {
        prepareForGesture();
        return mGlobalActionAutomator.longClick(x, y);
    }

    @ScriptInterface
    @RequiresApi(api = Build.VERSION_CODES.N)
    public boolean swipe(int x1, int y1, int x2, int y2, int delay) {
        prepareForGesture();
        return mGlobalActionAutomator.swipe(x1, y1, x2, y2, (long) delay);
    }

    private boolean performGlobalAction(int action) {
        ensureAccessibilityServiceEnabled();
        android.accessibilityservice.AccessibilityService service = mAccessibilityBridge.getService();
        if (service == null) return false;
        return service.performGlobalAction(action);
    }

    @RequiresApi(api = Build.VERSION_CODES.JELLY_BEAN_MR2)
    @ScriptInterface
    public boolean paste(ActionTarget target) {
        ScriptRuntime.requiresApi(18);
        return performAction(target.createAction(AccessibilityNodeInfo.ACTION_PASTE));
    }

    private void ensureAccessibilityServiceEnabled() {
        mAccessibilityBridge.ensureServiceEnabled();
    }

    private boolean performAction(SimpleAction simpleAction) {
        ensureAccessibilityServiceEnabled();
        if (AccessibilityConfig.isUnintendedGuardEnabled() && isRunningPackageSelf()) {
            return false;
        }
        List<AccessibilityNodeInfo> allRoots = mAccessibilityBridge.windowRoots();
        List<AccessibilityNodeInfo> roots = new ArrayList<>();
        if (allRoots != null) {
            for (AccessibilityNodeInfo root : allRoots) {
                if (root != null) roots.add(root);
            }
        }
        if (roots.isEmpty())
            return false;
        boolean succeed = true;
        for (AccessibilityNodeInfo root : roots) {
            succeed = succeed & simpleAction.perform(UiObject.createRoot(root));
        }
        return succeed;
    }

    public void setScreenMetrics(ScreenMetrics metrics) {
        mScreenMetrics = metrics;
    }
}

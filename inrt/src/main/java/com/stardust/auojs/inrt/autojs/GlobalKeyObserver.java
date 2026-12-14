package com.stardust.auojs.inrt.autojs;

import android.view.KeyEvent;

import com.stardust.app.GlobalAppContext;
import com.stardust.auojs.inrt.Pref;
import com.stardust.autojs.core.inputevent.InputEventObserver;
import com.stardust.autojs.core.inputevent.ShellKeyObserver;
import com.stardust.view.accessibility.AccessibilityService;
import com.stardust.view.accessibility.OnKeyListener;

/**
 * Created by Stardust on 2017/8/14.
 * <p>
 * 由 Kotlin {@code class GlobalKeyObserver internal constructor()} + {@code companion object} 转换而来。
 * 原 companion 中的 {@code sSingleton} 保持为静态字段，
 * 在类初始化（即首次访问 {@code init()} 等静态成员）时构造，时机与 Kotlin 一致。
 */
public class GlobalKeyObserver implements OnKeyListener, ShellKeyObserver.KeyListener {

    private boolean mVolumeDownFromShell = false;
    private boolean mVolumeDownFromAccessibility = false;
    private boolean mVolumeUpFromShell = false;
    private boolean mVolumeUpFromAccessibility = false;

    public GlobalKeyObserver() {
        // 原 Kotlin init { } 块
        AccessibilityService.getStickOnKeyObserver().addListener(this);
        ShellKeyObserver observer = new ShellKeyObserver();
        observer.setKeyListener(this);
        InputEventObserver.getGlobal(GlobalAppContext.get()).addListener(observer);
    }

    public void onVolumeUp() {
        if (Pref.shouldStopAllScriptsWhenVolumeUp()) {
            AutoJs.getInstance().getScriptEngineService().stopAllAndToast();
        }
    }

    @Override
    public void onKeyEvent(int keyCode, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_UP) {
            return;
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (mVolumeDownFromShell) {
                mVolumeDownFromShell = false;
                return;
            }
            mVolumeUpFromAccessibility = true;
            onVolumeDown();
        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (mVolumeUpFromShell) {
                mVolumeUpFromShell = false;
                return;
            }
            mVolumeUpFromAccessibility = true;
            onVolumeUp();
        }
    }

    public void onVolumeDown() {

    }

    @Override
    public void onKeyDown(String keyName) {

    }

    @Override
    public void onKeyUp(String keyName) {
        if ("KEY_VOLUMEUP".equals(keyName)) {
            if (mVolumeUpFromAccessibility) {
                mVolumeUpFromAccessibility = false;
                return;
            }
            mVolumeUpFromShell = true;
            onVolumeUp();
        } else if ("KEY_VOLUMEDOWN".equals(keyName)) {
            if (mVolumeDownFromAccessibility) {
                mVolumeDownFromAccessibility = false;
                return;
            }
            mVolumeDownFromShell = true;
            onVolumeDown();
        }
    }

    private static final String LOG_TAG = "GlobalKeyObserver";

    private static final GlobalKeyObserver sSingleton = new GlobalKeyObserver();

    public static void init() {
        //do nothing
    }
}

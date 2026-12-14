package com.stardust.auojs.inrt.launch;

import android.annotation.SuppressLint;

import com.stardust.app.GlobalAppContext;

/**
 * Created by Stardust on 2018/3/21.
 * <p>
 * 由 Kotlin {@code object GlobalProjectLauncher : AssetsProjectLauncher("project", GlobalAppContext.get())} 转换而来。
 * 原 object 成员保持为实例方法并保留 {@code INSTANCE}，
 * 以便既有 Java 调用点 {@code GlobalProjectLauncher.INSTANCE.launch(...)} 零改动。
 */
@SuppressLint("StaticFieldLeak")
public final class GlobalProjectLauncher extends AssetsProjectLauncher {

    public static final GlobalProjectLauncher INSTANCE = new GlobalProjectLauncher();

    private GlobalProjectLauncher() {
        super("project", GlobalAppContext.get());
    }
}

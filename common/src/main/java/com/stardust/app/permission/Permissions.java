package com.stardust.app.permission;

/**
 * @author wilinz
 * @date 2022/5/23
 * <p>
 * 由 Kotlin {@code object Permissions} 转换而来，仅含 {@code const val} 常量。
 */
public final class Permissions {

    public static final String ACCESSIBILITY_SERVICES = "accessibility_services";
    public static final String BACKGROUND_START = "background_start";
    public static final String DRAW_OVERLAY = "draw_overlay";

    public static final Permissions INSTANCE = new Permissions();

    private Permissions() {
    }
}

package com.stardust.auojs.inrt;

import android.Manifest;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.afollestad.materialdialogs.DialogAction;
import com.afollestad.materialdialogs.MaterialDialog;
import com.google.gson.Gson;
import com.stardust.app.GlobalAppContext;
import com.stardust.app.permission.BackgroundStartPermission;
import com.stardust.app.permission.DrawOverlaysPermission;
import com.stardust.app.permission.Permissions;
import com.stardust.app.permission.PermissionsSettingsUtil;
import com.stardust.auojs.inrt.autojs.AccessibilityServiceTool;
import com.stardust.auojs.inrt.autojs.AccessibilityServiceTool1;
import com.stardust.auojs.inrt.autojs.AutoJs;
import com.stardust.auojs.inrt.launch.GlobalProjectLauncher;
import com.stardust.autojs.project.LaunchConfig;
import com.stardust.autojs.project.ProjectConfig;

import org.autojs.autoxjs.inrt.R;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by Stardust on 2018/2/2.
 * Modified by wilinz on 2022/5/23
 * <p>
 * 由 Kotlin {@code class SplashActivity : ComponentActivity()} 转换而来。
 * <p>
 * <b>实现方式变化</b>：原 Kotlin 用 {@code lifecycleScope.launch { ... }} +
 * {@code withContext(Dispatchers.IO)} + {@code delay(1000)} 完成「读配置 → 更新 UI → 延迟 1s → 检查权限」。
 * Java 无法直接调用 suspend 函数，故改为「后台线程读 assets 配置 → Handler 回主线程更新 UI →
 * Handler.postDelayed 延迟 1s」，线程与时序语义与原实现一致（IO 不在主线程、UI 在主线程、
 * 1s 延迟不阻塞主线程）。
 */
public class SplashActivity extends ComponentActivity {

    public static final String TAG = "SplashActivity";

    // 原 Kotlin mutableMapOf<String, Boolean>() 是 LinkedHashMap，保持插入顺序
    // （声明在前：避免 Java 的「非法前向引用」限制）
    private final Map<String, Boolean> permissionsResult = new LinkedHashMap<>();

    private final ActivityResultLauncher<Intent> accessibilitySettingsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                checkAccessibilityServices();
                checkSpecialPermissions();
            });

    private void checkAccessibilityServices() {
        if (AccessibilityServiceTool.INSTANCE.isAccessibilityServiceEnabled(this)) {
            permissionsResult.put(Permissions.ACCESSIBILITY_SERVICES, true);
            Toast.makeText(
                    this,
                    getString(R.string.text_accessibility_service_turned_on),
                    Toast.LENGTH_SHORT
            ).show();
        } else {
            Toast.makeText(
                    this,
                    getString(R.string.text_accessibility_service_is_not_turned_on),
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private final ActivityResultLauncher<Intent> backgroundStartSettingsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (BackgroundStartPermission.INSTANCE.isBackgroundStartAllowed(this)) {
                    permissionsResult.put(Permissions.BACKGROUND_START, true);
                }
                checkSpecialPermissions();
            });

    private final ActivityResultLauncher<Intent> drawOverlaysSettingsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (DrawOverlaysPermission.INSTANCE.isCanDrawOverlays(this)) {
                    permissionsResult.put(Permissions.DRAW_OVERLAY, true);
                }
                checkSpecialPermissions();
            });

    private final ActivityResultLauncher<String[]> storagePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (allValuesTrue(result)) {
                    checkSpecialPermissions();
                } else {
                    GlobalAppContext.toast(getString(R.string.text_please_enable_permissions_before_running));
                    requestExternalStoragePermission();
                }
            });

    private ProjectConfig projectConfig;

    private static boolean allValuesTrue(Map<String, Boolean> map) {
        for (Boolean value : map.values()) {
            if (value == null || !value) {
                return false;
            }
        }
        return true;
    }

    private void checkSpecialPermissions() {
        if (allValuesTrue(permissionsResult)) {
            runScript();
        } else {
            for (Map.Entry<String, Boolean> entry : permissionsResult.entrySet()) {
                if (!entry.getValue()) {
                    switch (entry.getKey()) {
                        case Permissions.ACCESSIBILITY_SERVICES:
                            requestAccessibilityService();
                            break;

                        case Permissions.BACKGROUND_START:
                            requestBackgroundStart();
                            break;

                        case Permissions.DRAW_OVERLAY:
                            requestDrawOverlays();
                            break;
                        default:
                            break;
                    }
                    break;
                }
            }
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        loadProjectConfig();
    }

    private void loadProjectConfig() {
        final Handler mainHandler = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            final ProjectConfig config = ProjectConfig.fromAssets(SplashActivity.this,
                    ProjectConfig.configFileOfDir("project"));
            mainHandler.post(() -> applyProjectConfig(config, mainHandler));
        }).start();
    }

    private void applyProjectConfig(ProjectConfig config, Handler mainHandler) {
        projectConfig = config;
        LaunchConfig launchConfig = config.getLaunchConfig();
        if (launchConfig.getDisplaySplash()) {
            FrameLayout frame = findViewById(R.id.frame);
            frame.setVisibility(View.VISIBLE);
        }
        TextView slug = findViewById(R.id.slug);
        slug.setTypeface(Typeface.createFromAsset(getAssets(), "roboto_medium.ttf"));
        Log.d(TAG, "onCreate: " + new Gson().toJson(projectConfig));
        slug.setText(launchConfig.getSplashText());
        if ("d".equals(Pref.getHost("d"))) { //非第一次运行
            Pref.setHost("112.74.161.35");
            Pref.setHideLogs(launchConfig.isHideLogs());
            Pref.setStableMode(launchConfig.isStableMode());
            Pref.setStopAllScriptsWhenVolumeUp(launchConfig.isVolumeUpControl());
            Pref.setDisplaySplash(launchConfig.getDisplaySplash());
        }
        if (launchConfig.getDisplaySplash()) {
            mainHandler.postDelayed(this::continueAfterSplash, 1000L);
        } else {
            continueAfterSplash();
        }
    }

    private void continueAfterSplash() {
        readSpecialPermissionConfiguration();
        requestExternalStoragePermission();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                WindowManager.LayoutParams attributes = getWindow().getAttributes();
                attributes.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                getWindow().setAttributes(attributes);
            }

            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
            WindowInsetsControllerCompat controller =
                    ViewCompat.getWindowInsetsController(getWindow().getDecorView());
            if (controller != null) {
                controller.hide(WindowInsetsCompat.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        }
    }

    private void readSpecialPermissionConfiguration() {
        List<String> permissions = projectConfig.getLaunchConfig().getPermissions();
        for (String permission : permissions) {
            switch (permission) {
                case Permissions.ACCESSIBILITY_SERVICES:
                    permissionsResult.put(permission,
                            AccessibilityServiceTool.INSTANCE.isAccessibilityServiceEnabled(this));
                    break;

                case Permissions.BACKGROUND_START:
                    permissionsResult.put(permission,
                            BackgroundStartPermission.INSTANCE.isBackgroundStartAllowed(this));
                    break;

                case Permissions.DRAW_OVERLAY:
                    permissionsResult.put(permission,
                            DrawOverlaysPermission.INSTANCE.isCanDrawOverlays(this));
                    break;
                default:
                    break;
            }
        }
    }

    private void requestExternalStoragePermission() {
        storagePermissionLauncher.launch(
                new String[]{
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                }
        );
    }

    private void requestDrawOverlays() {
        MaterialDialog dialog =
                new MaterialDialog.Builder(this)
                        .title(getString(R.string.text_required_floating_window_permission))
                        .content(getString(R.string.text_required_floating_window_permission))//内容
                        .positiveText(getString(R.string.text_to_open)) //肯定按键
                        .negativeText(getString(R.string.text_cancel))
                        .onPositive(new MaterialDialog.SingleButtonCallback() {
                            @Override
                            public void onClick(MaterialDialog dialog, DialogAction action) {
                                dialog.dismiss();
                                DrawOverlaysPermission.INSTANCE.launchCanDrawOverlaysSettings(
                                        drawOverlaysSettingsLauncher, getPackageName());
                            }
                        }).onNegative(new MaterialDialog.SingleButtonCallback() {
                            @Override
                            public void onClick(MaterialDialog dialog, DialogAction action) {
                                finish();
                            }
                        })
                        .canceledOnTouchOutside(false)
                        .build();
        dialog.show();
    }

    private void requestBackgroundStart() {
        MaterialDialog dialog = new MaterialDialog.Builder(this)
                .title(getString(R.string.text_requires_background_start))
                .content(getString(R.string.text_requires_background_start_desc))
                .positiveText(getString(R.string.text_to_open)) //肯定按键
                .negativeText(getString(R.string.text_cancel))
                .onPositive(new MaterialDialog.SingleButtonCallback() {
                    @Override
                    public void onClick(MaterialDialog dialog, DialogAction action) {
                        dialog.dismiss();
                        PermissionsSettingsUtil.INSTANCE.launchAppPermissionsSettings(
                                backgroundStartSettingsLauncher, getPackageName());
                    }
                }).onNegative(new MaterialDialog.SingleButtonCallback() {
                    @Override
                    public void onClick(MaterialDialog dialog, DialogAction action) {
                        finish();
                    }
                })
                .canceledOnTouchOutside(false)
                .build();
        dialog.show();
    }

    private void requestAccessibilityService() {
        new Thread(() -> {
            final boolean enabled =
                    AccessibilityServiceTool1.enableAccessibilityServiceByRootAndWaitFor(2000L);
            runOnUiThread(() -> {
                if (enabled) {
                    permissionsResult.put(Permissions.ACCESSIBILITY_SERVICES, true);
                    Toast.makeText(
                            SplashActivity.this,
                            getString(R.string.text_accessibility_service_turned_on),
                            Toast.LENGTH_SHORT
                    ).show();
                    checkSpecialPermissions();
                    return;
                }
                MaterialDialog dialog = new MaterialDialog.Builder(SplashActivity.this)
                        .title(R.string.text_need_to_enable_accessibility_service)
                        .content(R.string.explain_accessibility_permission, GlobalAppContext.getAppName())
                        .positiveText(getString(R.string.text_to_open)) //肯定按键
                        .negativeText(getString(R.string.text_cancel))
                        .onPositive(new MaterialDialog.SingleButtonCallback() {
                            @Override
                            public void onClick(MaterialDialog dialog, DialogAction action) {
                                dialog.dismiss();
                                accessibilitySettingsLauncher.launch(
                                        new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                            }
                        }).onNegative(new MaterialDialog.SingleButtonCallback() {
                            @Override
                            public void onClick(MaterialDialog dialog, DialogAction action) {
                                finish();
                            }
                        })
                        .canceledOnTouchOutside(false)
                        .build();
                dialog.show();
            });
        }).start();
    }

    private void runScript() {
        new Thread(() -> {
            try {
                GlobalProjectLauncher.INSTANCE.launch(SplashActivity.this);
                finish();
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(SplashActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
                    startActivity(new Intent(SplashActivity.this, LogActivity.class));
                    AutoJs.getInstance().getGlobalConsole().printAllStackTrace(e);
                });
            }
        }).start();
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private Companion() {
        }

        public static String getTAG() {
            return TAG;
        }
    }
}

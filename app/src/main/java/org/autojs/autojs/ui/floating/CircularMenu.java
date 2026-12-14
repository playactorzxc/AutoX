package org.autojs.autojs.ui.floating;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.Toast;

import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Optional;
import com.afollestad.materialdialogs.MaterialDialog;
import com.makeramen.roundedimageview.RoundedImageView;
import com.stardust.app.DialogUtils;
import com.stardust.autojs.core.record.Recorder;
import com.stardust.enhancedfloaty.FloatyService;
import com.stardust.enhancedfloaty.FloatyWindow;
import com.stardust.util.ClipboardUtil;
import com.stardust.view.accessibility.AccessibilityService;
import com.stardust.view.accessibility.LayoutInspector;
import com.stardust.view.accessibility.NodeInfo;

import org.autojs.autojs.Pref;
import org.autojs.autoxjs.R;
import org.autojs.autojs.autojs.AutoJs;
import org.autojs.autojs.autojs.record.GlobalActionRecorder;
import org.autojs.autojs.model.explorer.ExplorerDirPage;
import org.autojs.autojs.model.explorer.Explorers;
import org.autojs.autojs.model.script.Scripts;
import org.autojs.autojs.theme.dialog.ThemeColorMaterialDialogBuilder;
import org.autojs.autojs.tool.AccessibilityServiceTool;
import org.autojs.autojs.tool.RootTool;
import org.autojs.autojs.ui.common.NotAskAgainDialog;
import org.autojs.autojs.ui.common.OperationDialogBuilder;
import org.autojs.autojs.ui.explorer.ExplorerViewKt;
import org.autojs.autojs.ui.floating.layoutinspector.LayoutBoundsFloatyWindow;
import org.autojs.autojs.ui.floating.layoutinspector.LayoutHierarchyFloatyWindow;
import org.autojs.autojs.ui.main.MainActivity;
import org.greenrobot.eventbus.EventBus;
import org.jdeferred.Deferred;
import org.jdeferred.DoneCallback;
import org.jdeferred.FailCallback;
import org.jdeferred.Promise;
import org.jdeferred.impl.DeferredObject;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;

/**
 * Created by Stardust on 2017/10/18.
 * <p>
 * 由 Kotlin 文件 {@code CircularMenu.kt} 转换而来。
 */
@SuppressLint("NonConstantResourceId")
public class CircularMenu implements Recorder.OnStateChangedListener, LayoutInspector.CaptureAvailableListener {

    public static final int STATE_CLOSED = -1;
    public static final int STATE_NORMAL = 0;
    public static final int STATE_RECORDING = 1;
    private static final int IC_ACTION_VIEW = R.drawable.ic_android_eat_js;

    /**
     * 由 Kotlin 文件 {@code CircularMenu.kt} 转换而来。
     */
    public static class StateChangeEvent {

        private final int currentState;
        private final int previousState;

        public StateChangeEvent(int currentState, int previousState) {
            this.currentState = currentState;
            this.previousState = previousState;
        }

        public int getCurrentState() {
            return currentState;
        }

        public int getPreviousState() {
            return previousState;
        }
    }

    private CircularMenuWindow mWindow;
    private int mState = 0;
    private RoundedImageView mActionViewIcon;
    private final Context mContext;
    private final GlobalActionRecorder mRecorder;
    private MaterialDialog mSettingsDialog;
    private MaterialDialog mLayoutInspectDialog;
    private String mRunningPackage;
    private String mRunningActivity;
    private Deferred<NodeInfo, Void, Void> mCaptureDeferred;

    public CircularMenu(Context context) {
        mContext = new ContextThemeWrapper(context, R.style.AppTheme);
        initFloaty();
        setupListeners();
        mRecorder = GlobalActionRecorder.getSingleton(context);
        mRecorder.addOnStateChangedListener(this);
        AutoJs.getInstance().getLayoutInspector().addCaptureAvailableListener(this);
    }

    private void setupListeners() {
        if (mWindow == null) {
            return;
        }
        mWindow.setOnActionViewClickListener(view -> {
            if (mState == STATE_RECORDING) {
                stopRecord();
            } else if (mWindow != null && mWindow.isExpanded()) {
                mWindow.collapse();
            } else {
                mCaptureDeferred = new DeferredObject<>();
                AutoJs.getInstance().getLayoutInspector().captureCurrentWindow();
                if (mWindow != null) {
                    mWindow.expand();
                }
            }
        });
    }

    private void initFloaty() {
        mWindow = new CircularMenuWindow(mContext, new CircularMenuFloaty() {
            @Override
            public View inflateActionView(FloatyService service, CircularMenuWindow window) {
                View actionView = View.inflate(service, R.layout.circular_action_view, null);
                mActionViewIcon = actionView.findViewById(R.id.icon);
                return actionView;
            }

            @Override
            public CircularActionMenu inflateMenuItems(FloatyService service, CircularMenuWindow window) {
                View menu = View.inflate(
                        new ContextThemeWrapper(service, R.style.AppTheme),
                        R.layout.circular_action_menu,
                        null
                );
                ButterKnife.bind(CircularMenu.this, (CircularActionMenu) menu);
                return (CircularActionMenu) menu;
            }
        });
        mWindow.setKeepToSideHiddenWidthRadio(0.25f);
        FloatyService.addWindow(mWindow);
    }

    @Optional
    @OnClick(R.id.script_list)
    public void showScriptList() {
        if (mWindow != null) {
            mWindow.collapse();
        }
        ExplorerViewKt explorerView = new ExplorerViewKt(mContext);
        explorerView.setExplorer(
                Explorers.workspace(),
                ExplorerDirPage.createRoot(Pref.getScriptDirPath())
        );
        explorerView.setDirectorySpanSize(2);
        MaterialDialog dialog = new ThemeColorMaterialDialogBuilder(mContext)
                .title(R.string.text_run_script)
                .customView(explorerView, false)
                .positiveText(R.string.cancel)
                .build();
        explorerView.setOnItemOperatedListener(item -> {
            dialog.dismiss();
            return Unit.INSTANCE;
        });
        explorerView.setOnItemClickListener((view, item) -> {
            if (item != null) {
                Scripts.INSTANCE.run(item.toScriptFile());
            }
            return Unit.INSTANCE;
        });
        DialogUtils.showDialog(dialog);
    }

    @Optional
    @OnClick(R.id.record)
    public void startRecord() {
        if (mWindow != null) {
            mWindow.collapse();
        }
        if (!RootTool.isRootAvailable()) {
            DialogUtils.showDialog(new NotAskAgainDialog.Builder(mContext, "CircularMenu.root")
                    .title(R.string.text_device_not_rooted)
                    .content(R.string.prompt_device_not_rooted)
                    .neutralText(R.string.text_device_rooted)
                    .positiveText(R.string.ok)
                    .onNeutral((dialog, which) -> mRecorder.start())
                    .build());
        } else {
            mRecorder.start();
        }
    }

    private void setState(int state) {
        int previousState = mState;
        mState = state;
        if (mActionViewIcon != null) {
            mActionViewIcon.setImageResource(
                    mState == STATE_RECORDING ? R.drawable.ic_ali_record : IC_ACTION_VIEW);
        }
        //  mActionViewIcon.setBackgroundColor(mState == STATE_RECORDING ? mContext.getResources().getColor(R.color.color_red) :
        //        Color.WHITE);
        if (mActionViewIcon != null) {
            mActionViewIcon.setBackgroundResource(
                    mState == STATE_RECORDING ? R.drawable.circle_red : R.drawable.circle_white);
        }
        int padding = (int) mContext.getResources().getDimension(
                mState == STATE_RECORDING
                        ? R.dimen.padding_circular_menu_recording
                        : R.dimen.padding_circular_menu_normal
        );
        if (mActionViewIcon != null) {
            mActionViewIcon.setPadding(padding, padding, padding, padding);
        }
        EventBus.getDefault().post(new StateChangeEvent(mState, previousState));
    }

    private void stopRecord() {
        mRecorder.stop();
    }

    @Optional
    @OnClick(R.id.layout_inspect)
    public void inspectLayout() {
        if (mWindow != null) {
            mWindow.collapse();
        }
        mLayoutInspectDialog = new OperationDialogBuilder(mContext)
                .item(
                        R.id.layout_bounds,
                        R.drawable.ic_circular_menu_bounds,
                        R.string.text_inspect_layout_bounds
                )
                .item(
                        R.id.layout_hierarchy, R.drawable.ic_layout_hierarchy,
                        R.string.text_inspect_layout_hierarchy
                )
                .bindItemClick(this)
                .title(R.string.text_inspect_layout)
                .build();
        DialogUtils.showDialog(mLayoutInspectDialog);
    }

    @Optional
    @OnClick(R.id.layout_bounds)
    public void showLayoutBounds() {
        inspectLayout(rootNode -> rootNode == null ? null : new LayoutBoundsFloatyWindow(rootNode));
    }

    @Optional
    @OnClick(R.id.layout_hierarchy)
    public void showLayoutHierarchy() {
        inspectLayout(mRootNode -> mRootNode == null ? null : new LayoutHierarchyFloatyWindow(mRootNode));
    }

    private void inspectLayout(Function1<NodeInfo, FloatyWindow> windowCreator) {
        if (mLayoutInspectDialog != null) {
            mLayoutInspectDialog.dismiss();
        }
        mLayoutInspectDialog = null;
        if (AccessibilityService.Companion.getInstance() == null) {
            Toast.makeText(
                    mContext,
                    R.string.text_no_accessibility_permission_to_capture,
                    Toast.LENGTH_SHORT
            ).show();
            AccessibilityServiceTool.goToAccessibilitySetting();
            return;
        }
        MaterialDialog progress = DialogUtils.showDialog(
                new ThemeColorMaterialDialogBuilder(mContext)
                        .content(R.string.text_layout_inspector_is_dumping)
                        .canceledOnTouchOutside(false)
                        .progress(true, 0)
                        .build()
        );
        if (mCaptureDeferred == null) {
            return;
        }
        Promise<NodeInfo, Void, Void> promise = mCaptureDeferred.promise();
        if (promise == null) {
            return;
        }
        promise.then((DoneCallback<NodeInfo>) capture -> {
                    Runnable action = () -> {
                        if (!progress.isCancelled()) {
                            progress.dismiss();
                            FloatyWindow window = windowCreator.invoke(capture);
                            if (window != null) {
                                FloatyService.addWindow(window);
                            }
                        }
                    };
                    if (mActionViewIcon != null) {
                        mActionViewIcon.post(action);
                    }
                },
                (FailCallback<Void>) throwable -> {
                    if (mActionViewIcon != null) {
                        mActionViewIcon.post(() -> progress.dismiss());
                    }
                });
    }

    @Optional
    @OnClick(R.id.stop_all_scripts)
    public void stopAllScripts() {
        if (mWindow != null) {
            mWindow.collapse();
        }
        AutoJs.getInstance().getScriptEngineService().stopAllAndToast();
    }

    @Override
    public void onCaptureAvailable(NodeInfo capture) {
        if (mCaptureDeferred != null && mCaptureDeferred.isPending()) {
            mCaptureDeferred.resolve(capture);
        }
    }

    @Optional
    @OnClick(R.id.settings)
    public void settings() {
        if (mWindow != null) {
            mWindow.collapse();
        }
        mRunningPackage = AutoJs.getInstance().getInfoProvider().getLatestPackageByUsageStatsIfGranted();
        mRunningActivity = AutoJs.getInstance().getInfoProvider().getLatestActivity();
        mSettingsDialog = new OperationDialogBuilder(mContext)
                .item(
                        R.id.accessibility_service,
                        R.drawable.ic_settings,
                        R.string.text_accessibility_settings
                )
                .item(
                        R.id.package_name, R.drawable.ic_android_fill,
                        mContext.getString(R.string.text_current_package) + mRunningPackage
                )
                .item(
                        R.id.class_name, R.drawable.ic_window,
                        mContext.getString(R.string.text_current_activity) + mRunningActivity
                )
                .item(
                        R.id.open_launcher,
                        R.drawable.ic_home_light,
                        R.string.text_open_main_activity
                )
                .item(
                        R.id.pointer_location,
                        R.drawable.ic_coordinate,
                        R.string.text_pointer_location
                )
                .item(R.id.exit, R.drawable.ic_close, R.string.text_exit_floating_window)
                .bindItemClick(this)
                .title(R.string.text_more)
                .build();
        DialogUtils.showDialog(mSettingsDialog);
    }

    @Optional
    @OnClick(R.id.accessibility_service)
    public void enableAccessibilityService() {
        dismissSettingsDialog();
        AccessibilityServiceTool.enableAccessibilityService();
    }

    private void dismissSettingsDialog() {
        if (mSettingsDialog != null) {
            mSettingsDialog.dismiss();
        }
        mSettingsDialog = null;
    }

    @Optional
    @OnClick(R.id.package_name)
    public void copyPackageName() {
        dismissSettingsDialog();
        if (TextUtils.isEmpty(mRunningPackage)) {
            return;
        }
        ClipboardUtil.setClip(mContext, mRunningPackage);
        Toast.makeText(mContext, R.string.text_already_copy_to_clip, Toast.LENGTH_SHORT).show();
    }

    @Optional
    @OnClick(R.id.class_name)
    public void copyActivityName() {
        dismissSettingsDialog();
        if (TextUtils.isEmpty(mRunningActivity)) {
            return;
        }
        ClipboardUtil.setClip(mContext, mRunningActivity);
        Toast.makeText(mContext, R.string.text_already_copy_to_clip, Toast.LENGTH_SHORT).show();
    }

    @Optional
    @OnClick(R.id.open_launcher)
    public void openLauncher() {
        dismissSettingsDialog();
        Intent intent = new Intent(mContext, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(intent);
    }

    @Optional
    @OnClick(R.id.pointer_location)
    public void togglePointerLocation() {
        dismissSettingsDialog();
        RootTool.togglePointerLocation();
    }

    @Optional
    @OnClick(R.id.exit)
    public void close() {
        dismissSettingsDialog();
        try {
            if (mWindow != null) {
                mWindow.close();
            }
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
        } finally {
            EventBus.getDefault().post(new StateChangeEvent(STATE_CLOSED, mState));
            mState = STATE_CLOSED;
        }
        mRecorder.removeOnStateChangedListener(this);
        AutoJs.getInstance().getLayoutInspector().removeCaptureAvailableListener(this);
    }

    @Override
    public void onStart() {
        setState(STATE_RECORDING);
    }

    @Override
    public void onStop() {
        setState(STATE_NORMAL);
    }

    @Override
    public void onPause() {
    }

    @Override
    public void onResume() {
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code CircularMenu.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static int getSTATE_CLOSED() {
            return STATE_CLOSED;
        }

        public static int getSTATE_NORMAL() {
            return STATE_NORMAL;
        }

        public static int getSTATE_RECORDING() {
            return STATE_RECORDING;
        }
    }

    public static final Companion Companion = new Companion();
}

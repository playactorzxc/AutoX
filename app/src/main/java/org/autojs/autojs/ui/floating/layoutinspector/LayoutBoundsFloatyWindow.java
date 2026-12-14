package org.autojs.autojs.ui.floating.layoutinspector;

import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import com.afollestad.materialdialogs.MaterialDialog;
import com.afollestad.materialdialogs.Theme;
import com.stardust.app.DialogUtils;
import com.stardust.enhancedfloaty.FloatyService;
import com.stardust.view.accessibility.LayoutInspector;
import com.stardust.view.accessibility.NodeInfo;

import org.autojs.autoxjs.R;
import org.autojs.autojs.ui.codegeneration.CodeGenerateDialog;
import org.autojs.autojs.ui.floating.FloatyWindowManger;
import org.autojs.autojs.ui.floating.FullScreenFloatyWindow;
import org.autojs.autojs.ui.widget.BubblePopupMenu;

import java.util.Arrays;

/**
 * Created by Stardust on 2017/3/12.
 * <p>
 * 由 Kotlin 文件 {@code LayoutBoundsFloatyWindow.kt} 转换而来。
 */
public class LayoutBoundsFloatyWindow extends FullScreenFloatyWindow {

    private final NodeInfo mRootNode;
    private LayoutBoundsView mLayoutBoundsView;
    private MaterialDialog mNodeInfoDialog;
    private BubblePopupMenu mBubblePopMenu;
    private NodeInfoView mNodeInfoView;
    private NodeInfo mSelectedNode;
    private Context mContext;

    public LayoutBoundsFloatyWindow(NodeInfo mRootNode) {
        this.mRootNode = mRootNode;
    }

    @Override
    protected View onCreateView(FloatyService floatyService) {
        mContext = new ContextThemeWrapper(floatyService, R.style.AppTheme);
        mLayoutBoundsView = new LayoutBoundsView(mContext) {
            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                if (event.getKeyCode() == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                    close();
                    return true;
                }
                return super.dispatchKeyEvent(event);
            }
        };
        return mLayoutBoundsView;
    }

    @Override
    protected void onViewCreated(View v) {
        mLayoutBoundsView.setOnNodeInfoSelectListener(info -> {
            mSelectedNode = info;
            ensureOperationPopMenu();
            if (mBubblePopMenu.getContentView().getMeasuredWidth() <= 0) {
                mBubblePopMenu.preMeasure();
            }
            mBubblePopMenu.showAsDropDownAtLocation(
                    mLayoutBoundsView,
                    info.getBoundsInScreen().height(),
                    info.getBoundsInScreen().centerX() - mBubblePopMenu.getContentView().getMeasuredWidth() / 2,
                    info.getBoundsInScreen().bottom - mLayoutBoundsView.getStatusBarHeight()
            );
        });
        mLayoutBoundsView.getBoundsPaint().setStrokeWidth(2f);
        mLayoutBoundsView.setRootNode(mRootNode);
        if (mSelectedNode != null) {
            mLayoutBoundsView.setSelectedNode(mSelectedNode);
        }
    }

    private void showNodeInfo() {
        ensureDialog();
        mNodeInfoView.setNodeInfo(mSelectedNode);
        mNodeInfoDialog.show();
    }

    private void ensureOperationPopMenu() {
        if (mBubblePopMenu != null) {
            return;
        }
        mBubblePopMenu = new BubblePopupMenu(
                mContext, Arrays.asList(
                mContext.getString(R.string.text_show_widget_infomation),
                mContext.getString(R.string.text_show_layout_hierarchy),
                mContext.getString(R.string.text_generate_code),
                mContext.getString(R.string.text_exit_floating_window)
        ));
        mBubblePopMenu.setOnItemClickListener((view, position) -> {
            mBubblePopMenu.dismiss();
            switch (position) {
                case 0:
                    showNodeInfo();
                    break;
                case 1:
                    showLayoutHierarchy();
                    break;
                case 2:
                    generateCode();
                    break;
                case 3:
                    close();
                    break;
            }
        });
        mBubblePopMenu.setWidth(ViewGroup.LayoutParams.WRAP_CONTENT);
        mBubblePopMenu.setHeight(ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void generateCode() {
        DialogUtils.showDialog(
                new CodeGenerateDialog(mContext, mRootNode, mSelectedNode)
                        .build()
        );
    }

    private void showLayoutHierarchy() {
        close();
        LayoutHierarchyFloatyWindow window = new LayoutHierarchyFloatyWindow(mRootNode);
        window.setSelectedNode(mSelectedNode);
        FloatyService.addWindow(window);
    }

    private void ensureDialog() {
        if (mNodeInfoDialog == null) {
            mNodeInfoView = new NodeInfoView(mContext);
            mNodeInfoDialog = new MaterialDialog.Builder(mContext)
                    .customView(mNodeInfoView, false)
                    .theme(Theme.LIGHT)
                    .build();
            if (mNodeInfoDialog.getWindow() != null) {
                mNodeInfoDialog.getWindow().setType(FloatyWindowManger.getWindowType());
            }
        }
    }

    public void setSelectedNode(NodeInfo selectedNode) {
        mSelectedNode = selectedNode;
    }

    public static void capture(LayoutInspector inspector, Context context) {
        LayoutInspector.CaptureAvailableListener listener = new LayoutInspector.CaptureAvailableListener() {
            @Override
            public void onCaptureAvailable(NodeInfo capture) {
                inspector.removeCaptureAvailableListener(this);
                LayoutBoundsFloatyWindow window = new LayoutBoundsFloatyWindow(capture);
                FloatyWindowManger.addWindow(context, window);
            }
        };
        inspector.addCaptureAvailableListener(listener);
        if (!inspector.captureCurrentWindow()) {
            inspector.removeCaptureAvailableListener(listener);
        }
    }

    /**
     * 由 Kotlin {@code companion object} 转换而来，保留 {@code LayoutBoundsFloatyWindow.Companion} 形态。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static void capture(LayoutInspector inspector, Context context) {
            LayoutBoundsFloatyWindow.capture(inspector, context);
        }
    }

    public static final Companion Companion = new Companion();
}

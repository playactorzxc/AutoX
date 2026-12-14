package com.stardust.view.accessibility;

import android.content.Context;
import android.os.Build;

import androidx.annotation.RequiresApi;

import android.util.Log;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by Stardust on 2017/3/10.
 */

public class LayoutInspector {

    public interface CaptureAvailableListener {
        void onCaptureAvailable(NodeInfo capture);
    }

    private final Context mContext;

    private volatile NodeInfo capture = null;

    private volatile boolean isDumping = false;

    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();

    private final CopyOnWriteArrayList<CaptureAvailableListener> mCaptureAvailableListeners = new CopyOnWriteArrayList<>();

    public LayoutInspector(Context mContext) {
        this.mContext = mContext;
    }

    public NodeInfo getCapture() {
        return capture;
    }

    private void setCapture(NodeInfo capture) {
        this.capture = capture;
    }

    public boolean isDumping() {
        return isDumping;
    }

    private void setDumping(boolean dumping) {
        this.isDumping = dumping;
    }

    public boolean captureCurrentWindow() {
        AccessibilityService service = AccessibilityService.Companion.getInstance();
        if (service == null) {
            Log.d(Companion.LOG_TAG, "captureCurrentWindow: service = null");
            setCapture(null);
            return false;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow(service);
        if (root == null) {
            Log.d(Companion.LOG_TAG, "captureCurrentWindow: root = null");
            setCapture(null);
            return false;
        }
        mExecutor.execute(new Runnable() {
            @Override
            public void run() {
                setDumping(true);
                setCapture(NodeInfo.capture(mContext, root));
                setDumping(false);
                for (CaptureAvailableListener l : mCaptureAvailableListeners) {
                    l.onCaptureAvailable(getCapture());
                }
            }
        });
        return true;
    }

    public void addCaptureAvailableListener(CaptureAvailableListener l) {
        mCaptureAvailableListeners.add(l);
    }

    public boolean removeCaptureAvailableListener(CaptureAvailableListener l) {
        return mCaptureAvailableListeners.remove(l);
    }

    private AccessibilityNodeInfo getRootInActiveWindow(AccessibilityService service) {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        return root != null ? root : service.fastRootInActiveWindow();
    }

    @RequiresApi(api = Build.VERSION_CODES.JELLY_BEAN_MR2)
    private void refreshChildList(AccessibilityNodeInfo root) {
        if (root == null)
            return;
        root.refresh();
        int childCount = root.getChildCount();
        for (int i = 0; i < childCount; i++) {
            refreshChildList(root.getChild(i));
        }
    }

    public void clearCapture() {
        setCapture(null);
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private static final String LOG_TAG = LayoutInspector.class.getSimpleName();
    }
}

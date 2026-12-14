package com.stardust.automator.simple_action;

import android.graphics.Rect;
import android.util.Log;

import com.stardust.automator.UiObject;

import java.util.HashSet;

/**
 * Created by Stardust on 2017/1/27.
 */

public class ScrollMaxAction extends SimpleAction {

    private final int mScrollAction;

    private UiObject mMaxScrollableNode = null;

    private UiObject mRootNode = null;

    private final HashSet<UiObject> mRecycledMaxUiObjects = new HashSet<>();

    public ScrollMaxAction(int mScrollAction) {
        this.mScrollAction = mScrollAction;
    }

    @Override
    public boolean perform(UiObject root) {
        reset();
        mRootNode = root;
        findMaxScrollableNodeInfo(root);
        boolean result = mMaxScrollableNode != null && mMaxScrollableNode.performAction(mScrollAction);
        reset();
        return result;
    }

    private void reset() {
        if (mMaxScrollableNode != null) {
            if (mMaxScrollableNode != mRootNode) {
                mMaxScrollableNode.recycle();
            }
        }
        mRootNode = null;
        mMaxScrollableNode = mRootNode;
        mRecycledMaxUiObjects.clear();
    }

    private void findMaxScrollableNodeInfo(UiObject nodeInfo) {
        if (nodeInfo == null) {
            return;
        }

        if (nodeInfo.isScrollable()) {
            UiObject maxScrollableNode = mMaxScrollableNode;
            if (maxScrollableNode == null) {
                mMaxScrollableNode = nodeInfo;
            } else if (getAreaInScreen(maxScrollableNode) < getAreaInScreen(nodeInfo)) {
                if (maxScrollableNode != mRootNode) {
                    mRecycledMaxUiObjects.add(maxScrollableNode);
                    maxScrollableNode.recycle();
                }
                mMaxScrollableNode = nodeInfo;
            }
        }
        for (int i = 0; i < nodeInfo.getChildCount(); i++) {
            UiObject child = nodeInfo.child(i);
            if (child != null) {
                findMaxScrollableNodeInfo(child);
                if (mMaxScrollableNode != child && !mRecycledMaxUiObjects.contains(child)) {
                    child.recycle();
                }
            }
        }
    }

    private long getAreaInScreen(UiObject nodeInfo) {
        Rect rect = new Rect();
        nodeInfo.getBoundsInScreen(rect);
        long area = (long) rect.width() * rect.height();
        Log.v(Companion.TAG, "area=" + area);
        return area;
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private static final String TAG = ScrollMaxAction.class.getSimpleName();
    }

}

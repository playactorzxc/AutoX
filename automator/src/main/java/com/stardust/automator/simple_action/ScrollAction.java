package com.stardust.automator.simple_action;

import com.stardust.automator.UiObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Stardust on 2017/2/12.
 */
public class ScrollAction extends SimpleAction {

    private final int mAction;

    private final int mIndex;

    public ScrollAction(int mAction, int mIndex) {
        this.mAction = mAction;
        this.mIndex = mIndex;
    }

    @Override
    public boolean perform(UiObject root) {
        List<UiObject> scrollableNodes = findScrollableNodes(root);
        boolean result = mIndex < scrollableNodes.size() && scrollableNodes.get(mIndex).performAction(mAction);
        recycle(scrollableNodes, root);
        return result;
    }

    private void recycle(List<UiObject> list, UiObject root) {
        for (UiObject nodeInfo : list) {
            if (nodeInfo != root) {
                nodeInfo.recycle();
            }
        }
    }

    private List<UiObject> findScrollableNodes(UiObject root) {
        List<UiObject> list = new ArrayList<>();
        if (root != null) {
            findScrollableNodes(root, list);
            if (root.isScrollable()) {
                list.add(root);
            }
        }
        return list;
    }

    private void findScrollableNodes(UiObject node, List<UiObject> list) {
        if (node == null) {
            return;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            UiObject child = node.child(i);
            if (child == null) {
                continue;
            }
            findScrollableNodes(child, list);
            if (child.isScrollable()) {
                list.add(child);
            } else {
                child.recycle();
            }
        }
    }
}

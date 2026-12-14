package com.stardust.automator.simple_action;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/1/27.
 */

public class DepthFirstSearchTargetAction extends SearchTargetAction {

    private final Able mAble = Able.ABLE_MAP.get(getAction());

    public DepthFirstSearchTargetAction(int action, FilterAction.Filter filter) {
        super(action, filter);
    }

    @Override
    public UiObject searchTarget(UiObject node) {
        if (node == null) {
            return null;
        }
        if (mAble.isAble(node)) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            UiObject child = node.child(i);
            if (child == null) {
                continue;
            }
            UiObject targetNode = searchTarget(child);
            if (targetNode != null) {
                return targetNode;
            }
        }
        return null;
    }


}

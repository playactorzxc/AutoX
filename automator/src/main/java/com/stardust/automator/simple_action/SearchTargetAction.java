package com.stardust.automator.simple_action;

import com.stardust.automator.UiObject;

import java.util.List;

/**
 * Created by Stardust on 2017/1/27.
 */

public abstract class SearchTargetAction extends FilterAction {

    private final int action;

    public SearchTargetAction(int action, FilterAction.Filter filter) {
        super(filter);
        this.action = action;
    }

    public int getAction() {
        return action;
    }

    @Override
    public boolean perform(List<UiObject> nodes) {
        boolean performed = false;
        for (UiObject node : nodes) {
            UiObject targetNode = searchTarget(node);
            if (targetNode != null && performAction(targetNode)) {
                performed = true;
            }
        }
        return performed;
    }

    protected boolean performAction(UiObject node) {
        return node.performAction(action);
    }

    public UiObject searchTarget(UiObject node) {
        return node;
    }

    @Override
    public String toString() {
        return "SearchTargetAction{" +
                "mAction=" + action + ", " +
                super.toString() +
                "}";
    }
}

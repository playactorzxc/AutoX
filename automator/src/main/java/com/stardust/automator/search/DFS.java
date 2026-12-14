package com.stardust.automator.search;

import com.stardust.automator.UiObject;
import com.stardust.automator.filter.Filter;

import java.util.ArrayList;
import java.util.LinkedList;

/**
 * Created by Stardust on 2017/3/9.
 */

public final class DFS implements SearchAlgorithm {

    public static final DFS INSTANCE = new DFS();

    private DFS() {
    }

    @Override
    public ArrayList<UiObject> search(UiObject root, Filter filter, int limit) {
        ArrayList<UiObject> result = new ArrayList<>();
        LinkedList<UiObject> stack = new LinkedList<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            UiObject parent = stack.pop();
            for (int i = parent.getChildCount() - 1; i >= 0; i--) {
                UiObject child = parent.child(i);
                if (child != null) {
                    stack.push(child);
                }
            }
            if (filter.filter(parent)) {
                result.add(parent);
                if (result.size() >= limit) {
                    break;
                }
            } else {
                if (parent != root) {
                    parent.recycle();
                }
            }
        }
        return result;
    }
}

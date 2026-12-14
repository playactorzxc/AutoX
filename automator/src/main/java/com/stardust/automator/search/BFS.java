package com.stardust.automator.search;

import com.stardust.automator.UiObject;
import com.stardust.automator.filter.Filter;

import java.util.ArrayDeque;
import java.util.ArrayList;

public final class BFS implements SearchAlgorithm {

    public static final BFS INSTANCE = new BFS();

    private BFS() {
    }

    @Override
    public ArrayList<UiObject> search(UiObject root, Filter filter, int limit) {
        ArrayList<UiObject> result = new ArrayList<>();
        ArrayDeque<UiObject> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            UiObject top = queue.poll();
            boolean isTarget = filter.filter(top);
            if (isTarget) {
                result.add(top);
                if (result.size() > limit) {
                    return result;
                }
            }
            for (int i = 0; i < top.getChildCount(); i++) {
                UiObject child = top.child(i);
                if (child != null) {
                    queue.add(child);
                }
            }
            if (!isTarget && top != root) {
                top.recycle();
            }
        }
        return result;
    }
}

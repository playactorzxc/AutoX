package com.stardust.automator.simple_action;

import android.graphics.Rect;

import com.stardust.automator.UiObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * Created by Stardust on 2017/1/27.
 */

public abstract class FilterAction extends SimpleAction {

    public interface Filter {

        List<UiObject> filter(UiObject root);
    }

    private final Filter mFilter;

    protected FilterAction(Filter filter) {
        this.mFilter = filter;
    }

    public abstract boolean perform(List<UiObject> nodes);

    public static class TextFilter implements Filter {

        private String mText;

        private int mIndex;

        public TextFilter(String mText, int mIndex) {
            this.mText = mText;
            this.mIndex = mIndex;
        }

        private String getMText() {
            return mText;
        }

        private void setMText(String mText) {
            this.mText = mText;
        }

        public int getMIndex() {
            return mIndex;
        }

        public void setMIndex(int mIndex) {
            this.mIndex = mIndex;
        }

        @Override
        public List<UiObject> filter(UiObject root) {
            List<UiObject> list = root.findByText(mText);
            if (mIndex == -1) {
                return list;
            }
            if (mIndex >= list.size()) {
                return Collections.emptyList();
            } else {
                return Collections.singletonList(list.get(mIndex));
            }
        }

        @Override
        public String toString() {
            return "TextFilter{" +
                    "mText='" + mText + '\'' +
                    ", mIndex=" + mIndex +
                    '}';
        }
    }

    public static class BoundsFilter implements Filter {

        private Rect mBoundsInScreen;

        public BoundsFilter(Rect mBoundsInScreen) {
            this.mBoundsInScreen = mBoundsInScreen;
        }

        private Rect getMBoundsInScreen() {
            return mBoundsInScreen;
        }

        private void setMBoundsInScreen(Rect mBoundsInScreen) {
            this.mBoundsInScreen = mBoundsInScreen;
        }

        @Override
        public List<UiObject> filter(UiObject root) {
            List<UiObject> list = new ArrayList<>();
            findAccessibilityNodeInfosByBounds(root, list);
            return list;
        }

        private void findAccessibilityNodeInfosByBounds(UiObject root, List<UiObject> list) {
            if (root == null) {
                return;
            }
            Rect rect = new Rect();
            root.getBoundsInScreen(rect);
            if (rect.equals(mBoundsInScreen)) {
                list.add(root);
            }
            int oldSize = list.size();
            for (int i = 0; i < root.getChildCount(); i++) {
                UiObject child = root.child(i);
                if (child == null) {
                    continue;
                }
                findAccessibilityNodeInfosByBounds(child, list);
            }
            if (oldSize == list.size() && rect.contains(mBoundsInScreen)) {
                list.add(root);
            }
        }

        @Override
        public String toString() {
            return "BoundsFilter{" +
                    "mBoundsInScreen=" + mBoundsInScreen +
                    '}';
        }
    }

    public static class EditableFilter implements Filter {

        private final int mIndex;

        public EditableFilter(int mIndex) {
            this.mIndex = mIndex;
        }

        public int getMIndex() {
            return mIndex;
        }

        public static List<UiObject> findEditable(UiObject root) {
            return Companion.findEditable(root);
        }

        @Override
        public List<UiObject> filter(UiObject root) {
            List<UiObject> editableList = Companion.findEditable(root);
            if (mIndex == -1) {
                return editableList;
            }
            if (mIndex >= editableList.size()) {
                return Collections.emptyList();
            } else {
                return Collections.singletonList(editableList.get(mIndex));
            }
        }

        @Override
        public String toString() {
            return "EditableFilter{" +
                    "mIndex=" + mIndex +
                    '}';
        }

        public static final Companion Companion = new Companion();

        public static final class Companion {

            public static List<UiObject> findEditable(UiObject root) {
                if (root == null) {
                    return Collections.emptyList();
                }
                if (root.isEditable()) {
                    return Collections.singletonList(root);
                }
                List<UiObject> list = new LinkedList<>();
                for (int i = 0; i < root.getChildCount(); i++) {
                    list.addAll(findEditable(root.child(i)));
                }
                return list;
            }
        }
    }

    public static class IdFilter implements Filter {

        private final String mId;

        public IdFilter(String mId) {
            this.mId = mId;
        }

        public String getMId() {
            return mId;
        }

        @Override
        public List<UiObject> filter(UiObject root) {
            return root.findByViewId(mId);
        }

        @Override
        public String toString() {
            return "IdFilter{" +
                    "mId='" + mId + '\'' +
                    '}';
        }
    }

    public static class SimpleFilterAction extends FilterAction {

        private final int mAction;

        public SimpleFilterAction(int mAction, Filter filter) {
            super(filter);
            this.mAction = mAction;
        }

        private int getMAction() {
            return mAction;
        }

        @Override
        public boolean perform(List<UiObject> nodes) {
            if (nodes.isEmpty()) {
                return false;
            }
            boolean succeed = true;
            for (UiObject nodeInfo : nodes) {
                if (!nodeInfo.performAction(mAction)) {
                    succeed = false;
                }
            }
            return succeed;
        }
    }

    @Override
    public boolean perform(UiObject root) {
        List<UiObject> list = mFilter.filter(root);
        return perform(list);
    }

    @Override
    public String toString() {
        return "FilterAction{" +
                "mFilter=" + mFilter +
                '}';
    }
}

package com.stardust.automator;

import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import com.stardust.view.accessibility.AccessibilityNodeInfoAllocator;
import com.stardust.view.accessibility.AccessibilityNodeInfoHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.*;

/**
 * Created by Stardust on 2017/3/9.
 */

public class UiObject extends AccessibilityNodeInfoCompat {

    public static final int ACTION_APPEND_TEXT = 0x00200001;

    private final AccessibilityNodeInfoAllocator allocator;

    private final int mIndexInParent;

    private String mStackTrace = "";

    private int mDepth = 0;

    public UiObject(Object info, AccessibilityNodeInfoAllocator allocator, int depth, int mIndexInParent) {
        super(info);
        this.allocator = allocator;
        this.mIndexInParent = mIndexInParent;
        mDepth = depth;
        if (Companion.DEBUG) {
            mStackTrace = Arrays.toString(Thread.currentThread().getStackTrace());
        }
    }

    public UiObject(Object info, AccessibilityNodeInfoAllocator allocator, int indexInParent) {
        this(info, allocator, 0, indexInParent);
    }

    public UiObject(Object info, int depth, int mIndexInParent) {
        this(info, null, depth, mIndexInParent);
    }

    public UiObject(Object info, int depth) {
        this(info, null, depth, -1);
    }

    public UiObject(Object info) {
        this(info, null, 0, -1);
    }

    public boolean isHierarchically() {
        return getCollectionInfo() != null && getCollectionInfo().isHierarchical();
    }

    public UiObject parent() {
        try {
            AccessibilityNodeInfoCompat parent = super.getParent();
            if (parent == null) {
                return null;
            }
            return new UiObject(parent.getInfo(), mDepth - 1, -1);
        } catch (IllegalStateException e) {
            // FIXME: 2017/5/5
            return null;
        }

    }

    public UiObject child(int i) {
        try {
            AccessibilityNodeInfoCompat child = super.getChild(i);
            if (child == null) {
                return null;
            }
            return new UiObject(child.getInfo(), mDepth + 1, i);
        } catch (IllegalStateException e) {
            // FIXME: 2017/5/5
            return null;
        }

    }

    public int indexInParent() {
        return mIndexInParent;
    }

    public UiObjectCollection find(UiGlobalSelector selector) {
        return selector.findOf(this);
    }

    public UiObject findOne(UiGlobalSelector selector) {
        return selector.findOneOf(this);
    }

    public UiObjectCollection children() {
        ArrayList<UiObject> list = new ArrayList<>(getChildCount());
        for (int i = 0; i < getChildCount(); i++) {
            list.add(child(i));
        }
        return UiObjectCollection.of(list);
    }

    public int childCount() {
        return getChildCount();
    }

    public Rect bounds() {
        return AccessibilityNodeInfoHelper.INSTANCE.getBoundsInScreen(this);
    }

    public Rect boundsInParent() {
        return AccessibilityNodeInfoHelper.INSTANCE.getBoundsInParent(this);
    }

    public int drawingOrder() {
        return getDrawingOrder();
    }

    public String id() {
        return getViewIdResourceName();
    }

    public String text() {
        CharSequence t = getText();
        return t != null ? t.toString() : "";
    }

    @Override
    public CharSequence getText() {
        if (isPassword()) {
            return "";
        } else {
            return super.getText();
        }
    }

    public String desc() {
        CharSequence d = getContentDescription();
        return d != null ? d.toString() : null;
    }

    public String className() {
        CharSequence d = getClassName();
        return d != null ? d.toString() : null;
    }

    public String packageName() {
        CharSequence d = getPackageName();
        return d != null ? d.toString() : null;
    }

    public int depth() {
        return mDepth;
    }

    public boolean performAction(int action, ActionArgument... arguments) {
        Bundle bundle = Companion.argumentsToBundle(arguments);
        return performAction(action, bundle);
    }

    @Override
    public boolean performAction(int action, Bundle bundle) {
        try {
            return super.performAction(action, bundle);
        } catch (IllegalStateException e) {
            // FIXME: 2017/5/5
            return false;
        }

    }

    @Override
    public boolean performAction(int action) {
        try {
            return super.performAction(action);
        } catch (IllegalStateException e) {
            // FIXME: 2017/5/5
            return false;
        }
    }

    public boolean click() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_CLICK);
    }

    public boolean longClick() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_LONG_CLICK);
    }

    public boolean accessibilityFocus() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_ACCESSIBILITY_FOCUS);
    }

    public boolean clearAccessibilityFocus() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_CLEAR_ACCESSIBILITY_FOCUS);
    }

    public boolean focus() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_FOCUS);
    }

    public boolean clearFocus() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_CLEAR_FOCUS);
    }

    public boolean copy() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_COPY);
    }

    public boolean paste() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_PASTE);
    }

    public boolean select() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_SELECT);
    }

    public boolean cut() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_CUT);
    }

    public boolean collapse() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_COLLAPSE);
    }

    public boolean expand() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_EXPAND);
    }

    public boolean dismiss() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_DISMISS);
    }

    public boolean show() {
        return performAction(ACTION_SHOW_ON_SCREEN.getId());
    }

    public boolean scrollForward() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD);
    }

    public boolean scrollBackward() {
        return performAction(AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD);
    }

    public boolean scrollUp() {
        return performAction(ACTION_SCROLL_UP.getId());
    }

    public boolean scrollDown() {
        return performAction(ACTION_SCROLL_DOWN.getId());
    }

    public boolean scrollLeft() {
        return performAction(ACTION_SCROLL_LEFT.getId());
    }

    public boolean scrollRight() {
        return performAction(ACTION_SCROLL_RIGHT.getId());
    }

    public boolean contextClick() {
        return performAction(ACTION_CONTEXT_CLICK.getId());
    }

    public boolean setSelection(int s, int e) {
        return performAction(AccessibilityNodeInfoCompat.ACTION_SET_SELECTION,
                new ActionArgument.IntActionArgument(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SELECTION_START_INT, s),
                new ActionArgument.IntActionArgument(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SELECTION_END_INT, e));
    }

    public boolean setText(String text) {
        return performAction(AccessibilityNodeInfoCompat.ACTION_SET_TEXT,
                new ActionArgument.CharSequenceActionArgument(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text));
    }

    public boolean setProgress(float value) {
        return performAction(ACTION_SET_PROGRESS.getId(),
                new ActionArgument.FloatActionArgument(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_PROGRESS_VALUE, value));
    }

    public boolean scrollTo(int row, int column) {
        return performAction(ACTION_SCROLL_TO_POSITION.getId(),
                new ActionArgument.IntActionArgument(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_ROW_INT, row),
                new ActionArgument.IntActionArgument(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_COLUMN_INT, column));
    }

    @Override
    public AccessibilityNodeInfoCompat getChild(int index) {
        if (allocator == null) {
            return super.getChild(index);
        } else {
            return allocator.getChild(this, index);
        }
    }

    @Override
    public AccessibilityNodeInfoCompat getParent() {
        if (allocator == null) {
            return super.getParent();
        } else {
            return allocator.getParent(this);
        }
    }


    public boolean checkable() {
        return isCheckable();
    }


    public boolean checked() {
        return isChecked();
    }


    public boolean focusable() {
        return isFocusable();
    }


    public boolean focused() {
        return isFocused();
    }


    public boolean visibleToUser() {
        return isVisibleToUser();
    }


    public boolean accessibilityFocused() {
        return isAccessibilityFocused();
    }


    public boolean selected() {
        return isSelected();
    }

    public boolean clickable() {
        return isClickable();
    }


    public boolean longClickable() {
        return isLongClickable();
    }


    public boolean enabled() {
        return isEnabled();
    }


    public boolean password() {
        return isPassword();
    }


    public boolean scrollable() {
        return isScrollable();
    }

    public int row() {
        return getCollectionItemInfo() != null ? getCollectionItemInfo().getRowIndex() : -1;
    }

    public int column() {
        return getCollectionItemInfo() != null ? getCollectionItemInfo().getColumnIndex() : -1;
    }

    public int rowSpan() {
        return getCollectionItemInfo() != null ? getCollectionItemInfo().getRowSpan() : -1;
    }


    public int columnSpan() {
        return getCollectionItemInfo() != null ? getCollectionItemInfo().getColumnSpan() : -1;
    }

    public int rowCount() {
        return getCollectionInfo() != null ? getCollectionInfo().getRowCount() : 0;
    }


    public int columnCount() {
        return getCollectionInfo() != null ? getCollectionInfo().getColumnCount() : 0;
    }

    @Override
    public List<AccessibilityNodeInfoCompat> findAccessibilityNodeInfosByText(String text) {
        if (allocator != null) {
            return allocator.findAccessibilityNodeInfosByText(this, text);
        } else {
            return super.findAccessibilityNodeInfosByText(text);
        }
    }

    public List<UiObject> findByText(String text) {
        return new UiGlobalSelector().textContains(text).findAndReturnList(this);
    }

    @Override
    public List<AccessibilityNodeInfoCompat> findAccessibilityNodeInfosByViewId(String viewId) {
        if (allocator != null) {
            return allocator.findAccessibilityNodeInfosByViewId(this, viewId);
        } else {
            return super.findAccessibilityNodeInfosByViewId(viewId);
        }
    }

    public List<UiObject> findByViewId(String viewId) {
        return new UiGlobalSelector().id(viewId).findAndReturnList(this);
    }

    @Override
    public void recycle() {
        try {
            super.recycle();
        } catch (Exception e) {
            Log.w(Companion.TAG, mStackTrace, e);
        }

    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        public static final int ACTION_APPEND_TEXT = 0x00200001;

        private static final String TAG = "UiObject";

        private static final boolean DEBUG = false;

        public static UiObject createRoot(AccessibilityNodeInfo root) {
            return new UiObject(root, null, 0, -1);
        }

        public static UiObject createRoot(AccessibilityNodeInfo root, AccessibilityNodeInfoAllocator allocator) {
            return new UiObject(root, allocator, 0, -1);
        }

        private static Bundle argumentsToBundle(ActionArgument[] arguments) {
            Bundle bundle = new Bundle();
            for (ActionArgument arg : arguments) {
                arg.putIn(bundle);
            }
            return bundle;
        }
    }

    public static UiObject createRoot(AccessibilityNodeInfo root) {
        return Companion.createRoot(root);
    }

    public static UiObject createRoot(AccessibilityNodeInfo root, AccessibilityNodeInfoAllocator allocator) {
        return Companion.createRoot(root, allocator);
    }

}

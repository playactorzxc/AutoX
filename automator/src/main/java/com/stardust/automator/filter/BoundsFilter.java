package com.stardust.automator.filter;

import android.graphics.Rect;

import com.stardust.automator.UiObject;
import com.stardust.view.accessibility.AccessibilityNodeInfoHelper;

import java.util.Locale;

/**
 * Created by Stardust on 2017/3/9.
 */

public class BoundsFilter implements Filter {

    public static final int TYPE_EQUALS = 0;

    public static final int TYPE_INSIDE = 1;

    public static final int TYPE_CONTAINS = 2;

    private final Rect mBounds;

    private final int mType;

    public BoundsFilter(Rect mBounds, int mType) {
        this.mBounds = mBounds;
        this.mType = mType;
    }

    @Override
    public boolean filter(UiObject node) {
        if (mType == TYPE_CONTAINS) {
            return AccessibilityNodeInfoHelper.INSTANCE.getBoundsInScreen(node).contains(mBounds);
        }
        Rect boundsInScreen = AccessibilityNodeInfoHelper.INSTANCE.getBoundsInScreen(node);
        if (mType == TYPE_EQUALS) {
            return boundsInScreen.equals(mBounds);
        } else {
            return mBounds.contains(boundsInScreen);
        }
    }

    @Override
    public String toString() {
        String type;
        switch (mType) {
            case TYPE_EQUALS:
                type = "";
                break;
            case TYPE_INSIDE:
                type = "Inside";
                break;
            default:
                type = "Contains";
                break;
        }
        return String.format(Locale.getDefault(), "bounds%s(%d, %d, %d, %d)", type,
                mBounds.left, mBounds.top, mBounds.right, mBounds.bottom);
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        public static final int TYPE_EQUALS = 0;

        public static final int TYPE_INSIDE = 1;

        public static final int TYPE_CONTAINS = 2;
    }
}

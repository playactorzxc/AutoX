package com.stardust.automator.filter;

import android.os.Build;

import androidx.annotation.RequiresApi;

import com.stardust.automator.UiObject;

import java.util.HashMap;

/**
 * Created by Stardust on 2017/3/9.
 */

public class BooleanFilter implements Filter {

    public interface BooleanSupplier {

        boolean get(UiObject node);

    }

    private final BooleanSupplier mBooleanSupplier;

    private final boolean mExceptedValue;

    public BooleanFilter(BooleanSupplier mBooleanSupplier, boolean mExceptedValue) {
        this.mBooleanSupplier = mBooleanSupplier;
        this.mExceptedValue = mExceptedValue;
    }

    @Override
    public boolean filter(UiObject node) {
        return mBooleanSupplier.get(node) == mExceptedValue;
    }

    @Override
    public String toString() {
        return mBooleanSupplier.toString() + "(" + mExceptedValue + ")";
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private static final HashMap<BooleanSupplier, BooleanFilter[]> cache = new HashMap<>();

        public static BooleanFilter get(BooleanSupplier supplier, boolean b) {
            BooleanFilter[] booleanFilters = cache.get(supplier);
            if (booleanFilters == null) {
                booleanFilters = new BooleanFilter[]{
                        new BooleanFilter(supplier, false),
                        new BooleanFilter(supplier, true)
                };
                cache.put(supplier, booleanFilters);
            }
            int i = b ? 1 : 0;
            return booleanFilters[i];
        }

        public static final BooleanSupplier CHECKABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isCheckable();
            }

            @Override
            public String toString() {
                return "checkable";
            }
        };

        public static final BooleanSupplier CHECKED = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isChecked();
            }

            @Override
            public String toString() {
                return "checked";
            }
        };

        public static final BooleanSupplier FOCUSABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isFocusable();
            }

            @Override
            public String toString() {
                return "focusable";
            }
        };

        public static final BooleanSupplier FOCUSED = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isFocused();
            }

            @Override
            public String toString() {
                return "focused";
            }
        };

        public static final BooleanSupplier VISIBLE_TO_USER = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isVisibleToUser();
            }

            @Override
            public String toString() {
                return "visibleToUser";
            }
        };

        public static final BooleanSupplier ACCESSIBILITY_FOCUSED = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isAccessibilityFocused();
            }

            @Override
            public String toString() {
                return "accessibilityFocused";
            }
        };

        public static final BooleanSupplier SELECTED = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isSelected();
            }

            @Override
            public String toString() {
                return "selected";
            }
        };

        public static final BooleanSupplier CLICKABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isClickable();
            }

            @Override
            public String toString() {
                return "clickable";
            }
        };

        public static final BooleanSupplier LONG_CLICKABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isLongClickable();
            }

            @Override
            public String toString() {
                return "longClickable";
            }
        };

        public static final BooleanSupplier ENABLED = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isEnabled();
            }

            @Override
            public String toString() {
                return "enabled";
            }
        };

        public static final BooleanSupplier PASSWORD = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isPassword();
            }

            @Override
            public String toString() {
                return "password";
            }
        };

        public static final BooleanSupplier SCROLLABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isScrollable();
            }

            @Override
            public String toString() {
                return "scrollable";
            }
        };

        public static final BooleanSupplier EDITABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isEditable();
            }

            @Override
            public String toString() {
                return "editable";
            }
        };

        public static final BooleanSupplier CONTENT_INVALID = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isContentInvalid();
            }

            @Override
            public String toString() {
                return "contentInvalid";
            }
        };

        public static final BooleanSupplier CONTEXT_CLICKABLE = new BooleanSupplier() {

            @RequiresApi(api = Build.VERSION_CODES.M)
            @Override
            public boolean get(UiObject node) {
                return node.isContextClickable();
            }

            @Override
            public String toString() {
                return "checkable";
            }
        };

        public static final BooleanSupplier MULTI_LINE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isMultiLine();
            }

            @Override
            public String toString() {
                return "multiLine";
            }
        };

        public static final BooleanSupplier DISMISSABLE = new BooleanSupplier() {

            @Override
            public boolean get(UiObject node) {
                return node.isDismissable();
            }

            @Override
            public String toString() {
                return "dismissable";
            }
        };
    }

    public static BooleanFilter get(BooleanSupplier supplier, boolean b) {
        return Companion.get(supplier, b);
    }

    public static BooleanSupplier getCHECKABLE() {
        return Companion.CHECKABLE;
    }

    public static BooleanSupplier getCHECKED() {
        return Companion.CHECKED;
    }

    public static BooleanSupplier getFOCUSABLE() {
        return Companion.FOCUSABLE;
    }

    public static BooleanSupplier getFOCUSED() {
        return Companion.FOCUSED;
    }

    public static BooleanSupplier getVISIBLE_TO_USER() {
        return Companion.VISIBLE_TO_USER;
    }

    public static BooleanSupplier getACCESSIBILITY_FOCUSED() {
        return Companion.ACCESSIBILITY_FOCUSED;
    }

    public static BooleanSupplier getSELECTED() {
        return Companion.SELECTED;
    }

    public static BooleanSupplier getCLICKABLE() {
        return Companion.CLICKABLE;
    }

    public static BooleanSupplier getLONG_CLICKABLE() {
        return Companion.LONG_CLICKABLE;
    }

    public static BooleanSupplier getENABLED() {
        return Companion.ENABLED;
    }

    public static BooleanSupplier getPASSWORD() {
        return Companion.PASSWORD;
    }

    public static BooleanSupplier getSCROLLABLE() {
        return Companion.SCROLLABLE;
    }

    public static BooleanSupplier getEDITABLE() {
        return Companion.EDITABLE;
    }

    public static BooleanSupplier getCONTENT_INVALID() {
        return Companion.CONTENT_INVALID;
    }

    public static BooleanSupplier getCONTEXT_CLICKABLE() {
        return Companion.CONTEXT_CLICKABLE;
    }

    public static BooleanSupplier getMULTI_LINE() {
        return Companion.MULTI_LINE;
    }

    public static BooleanSupplier getDISMISSABLE() {
        return Companion.DISMISSABLE;
    }
}

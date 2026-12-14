package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/11/5.
 */

public class IntFilter implements Filter {

    public interface IntProperty {

        int get(UiObject object);

    }

    private final IntProperty mIntProperty;

    private final int mValue;

    public IntFilter(IntProperty mIntProperty, int mValue) {
        this.mIntProperty = mIntProperty;
        this.mValue = mValue;
    }

    @Override
    public boolean filter(UiObject node) {
        return mIntProperty.get(node) == mValue;
    }

    @Override
    public String toString() {
        return mIntProperty.toString() + "(" + mValue + ")";
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        public static final IntProperty DEPTH = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.depth();
            }

            @Override
            public String toString() {
                return "depth";
            }
        };

        public static final IntProperty ROW = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.row();
            }

            @Override
            public String toString() {
                return "row";
            }
        };

        public static final IntProperty ROW_COUNT = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.rowCount();
            }

            @Override
            public String toString() {
                return "rowCount";
            }
        };

        public static final IntProperty ROW_SPAN = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.rowSpan();
            }

            @Override
            public String toString() {
                return "rowSpan";
            }
        };

        public static final IntProperty COLUMN = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.column();
            }

            @Override
            public String toString() {
                return "column";
            }
        };

        public static final IntProperty COLUMN_COUNT = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.columnCount();
            }

            @Override
            public String toString() {
                return "columnCount";
            }
        };

        public static final IntProperty COLUMN_SPAN = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.columnSpan();
            }

            @Override
            public String toString() {
                return "columnSpan";
            }
        };

        public static final IntProperty INDEX_IN_PARENT = new IntProperty() {
            @Override
            public int get(UiObject object) {
                return object.indexInParent();
            }

            @Override
            public String toString() {
                return "indexInParent";
            }
        };
    }

    public static IntProperty getDEPTH() {
        return Companion.DEPTH;
    }

    public static IntProperty getROW() {
        return Companion.ROW;
    }

    public static IntProperty getROW_COUNT() {
        return Companion.ROW_COUNT;
    }

    public static IntProperty getROW_SPAN() {
        return Companion.ROW_SPAN;
    }

    public static IntProperty getCOLUMN() {
        return Companion.COLUMN;
    }

    public static IntProperty getCOLUMN_COUNT() {
        return Companion.COLUMN_COUNT;
    }

    public static IntProperty getCOLUMN_SPAN() {
        return Companion.COLUMN_SPAN;
    }

    public static IntProperty getINDEX_IN_PARENT() {
        return Companion.INDEX_IN_PARENT;
    }
}

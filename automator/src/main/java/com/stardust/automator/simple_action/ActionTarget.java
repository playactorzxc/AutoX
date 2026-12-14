package com.stardust.automator.simple_action;

import android.graphics.Rect;
import android.os.Build;

import androidx.annotation.RequiresApi;

/**
 * Created by Stardust on 2017/1/27.
 */

public interface ActionTarget {

    SimpleAction createAction(int action, Object... params);

    class TextActionTarget implements ActionTarget {

        private String mText;

        private int mIndex;

        public TextActionTarget(String mText, int mIndex) {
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
        public SimpleAction createAction(int action, Object... params) {
            return ActionFactory.INSTANCE.createActionWithTextFilter(action, mText, mIndex);
        }
    }

    class BoundsActionTarget implements ActionTarget {

        private Rect mBoundsInRect;

        public BoundsActionTarget(Rect mBoundsInRect) {
            this.mBoundsInRect = mBoundsInRect;
        }

        private Rect getMBoundsInRect() {
            return mBoundsInRect;
        }

        private void setMBoundsInRect(Rect mBoundsInRect) {
            this.mBoundsInRect = mBoundsInRect;
        }

        @Override
        public SimpleAction createAction(int action, Object... params) {
            return ActionFactory.INSTANCE.createActionWithBoundsFilter(action, mBoundsInRect);
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
    class EditableActionTarget implements ActionTarget {

        private final int mIndex;

        public EditableActionTarget(int mIndex) {
            this.mIndex = mIndex;
        }

        public int getMIndex() {
            return mIndex;
        }

        @Override
        public SimpleAction createAction(int action, Object... params) {
            return ActionFactory.INSTANCE.createActionWithEditableFilter(action, mIndex, params[0].toString());
        }
    }

    class IdActionTarget implements ActionTarget {

        private final String mId;

        public IdActionTarget(String mId) {
            this.mId = mId;
        }

        public String getMId() {
            return mId;
        }

        @Override
        public SimpleAction createAction(int action, Object... params) {
            return ActionFactory.INSTANCE.createActionWithIdFilter(action, mId);
        }
    }
}

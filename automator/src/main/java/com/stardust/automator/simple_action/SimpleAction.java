package com.stardust.automator.simple_action;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/1/27.
 */

public abstract class SimpleAction {

    private volatile boolean mIsValid = true;

    private volatile boolean mResult = false;

    public boolean isValid() {
        return mIsValid;
    }

    public void setValid(boolean valid) {
        this.mIsValid = valid;
    }

    public boolean getResult() {
        return mResult;
    }

    public void setResult(boolean result) {
        this.mResult = result;
    }

    public abstract boolean perform(UiObject root);

}

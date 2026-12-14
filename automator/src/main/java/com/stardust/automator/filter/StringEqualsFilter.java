package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public class StringEqualsFilter implements Filter {

    private final String mValue;

    private final KeyGetter mKeyGetter;

    public StringEqualsFilter(String mValue, KeyGetter mKeyGetter) {
        this.mValue = mValue;
        this.mKeyGetter = mKeyGetter;
    }

    @Override
    public boolean filter(UiObject node) {
        String key = mKeyGetter.getKey(node);
        if (key != null) {
            return key.equals(mValue);
        } else {
            return false;
        }
    }

    @Override
    public String toString() {
        return mKeyGetter.toString() + "(\"" + mValue + "\")";
    }
}

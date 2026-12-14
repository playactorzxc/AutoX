package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public class StringEndsWithFilter implements Filter {

    private final String mSuffix;

    private final KeyGetter mKeyGetter;

    public StringEndsWithFilter(String mSuffix, KeyGetter mKeyGetter) {
        this.mSuffix = mSuffix;
        this.mKeyGetter = mKeyGetter;
    }

    @Override
    public boolean filter(UiObject node) {
        String key = mKeyGetter.getKey(node);
        return key != null && key.endsWith(mSuffix);
    }

    @Override
    public String toString() {
        return mKeyGetter.toString() + "EndsWith(\"" + mSuffix + "\")";
    }
}

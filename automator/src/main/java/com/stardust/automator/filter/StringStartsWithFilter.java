package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public class StringStartsWithFilter implements Filter {

    private final String mPrefix;

    private final KeyGetter mKeyGetter;

    public StringStartsWithFilter(String mPrefix, KeyGetter mKeyGetter) {
        this.mPrefix = mPrefix;
        this.mKeyGetter = mKeyGetter;
    }

    @Override
    public boolean filter(UiObject node) {
        String key = mKeyGetter.getKey(node);
        return key != null && key.startsWith(mPrefix);
    }

    @Override
    public String toString() {
        return mKeyGetter.toString() + "StartsWith(\"" + mPrefix + "\")";
    }
}

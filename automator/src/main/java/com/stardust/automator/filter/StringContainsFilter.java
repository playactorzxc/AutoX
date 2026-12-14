package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public class StringContainsFilter implements Filter {

    private final String mContains;

    private final KeyGetter mKeyGetter;

    public StringContainsFilter(String mContains, KeyGetter mKeyGetter) {
        this.mContains = mContains;
        this.mKeyGetter = mKeyGetter;
    }

    @Override
    public boolean filter(UiObject node) {
        String key = mKeyGetter.getKey(node);
        return key != null && key.contains(mContains);
    }

    @Override
    public String toString() {
        return mKeyGetter.toString() + "Contains(\"" + mContains + "\")";
    }
}

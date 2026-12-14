package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

import java.util.regex.Pattern;

/**
 * Created by Stardust on 2017/3/9.
 */

public class StringMatchesFilter implements Filter {

    private final String mRegex;

    private final KeyGetter mKeyGetter;

    public StringMatchesFilter(String mRegex, KeyGetter mKeyGetter) {
        this.mRegex = mRegex;
        this.mKeyGetter = mKeyGetter;
    }

    @Override
    public boolean filter(UiObject node) {
        String key = mKeyGetter.getKey(node);
        // Kotlin's String.matches(Regex) is a full match, same as Pattern.matches
        return key != null && Pattern.matches(mRegex, key);
    }

    @Override
    public String toString() {
        return mKeyGetter.toString() + "Matches(\"" + mRegex + "\")";
    }
}

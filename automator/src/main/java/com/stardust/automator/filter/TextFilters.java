package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public final class TextFilters {

    public static final TextFilters INSTANCE = new TextFilters();

    private TextFilters() {
    }

    private static final KeyGetter TEXT_GETTER = new KeyGetter() {
        @Override
        public String getKey(UiObject nodeInfo) {
            CharSequence charSequence = nodeInfo.getText();
            return charSequence != null ? charSequence.toString() : null;
        }

        @Override
        public String toString() {
            return "text";
        }
    };

    public Filter equals(String text) {
        return new StringEqualsFilter(text, TEXT_GETTER);
    }

    public Filter contains(String str) {
        return new StringContainsFilter(str, TEXT_GETTER);
    }

    public Filter startsWith(String prefix) {
        return new StringStartsWithFilter(prefix, TEXT_GETTER);
    }

    public Filter endsWith(String suffix) {
        return new StringEndsWithFilter(suffix, TEXT_GETTER);
    }

    public Filter matches(String regex) {
        return new StringMatchesFilter(regex, TEXT_GETTER);
    }
}

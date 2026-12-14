package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public final class DescFilters {

    public static final DescFilters INSTANCE = new DescFilters();

    private DescFilters() {
    }

    private static final KeyGetter DESC_GETTER = new KeyGetter() {
        @Override
        public String getKey(UiObject nodeInfo) {
            CharSequence charSequence = nodeInfo.getContentDescription();
            return charSequence != null ? charSequence.toString() : null;
        }

        @Override
        public String toString() {
            return "desc";
        }
    };

    public Filter equals(String text) {
        return new StringEqualsFilter(text, DESC_GETTER);
    }

    public Filter contains(String str) {
        return new StringContainsFilter(str, DESC_GETTER);
    }

    public Filter startsWith(String prefix) {
        return new StringStartsWithFilter(prefix, DESC_GETTER);
    }

    public Filter endsWith(String suffix) {
        return new StringEndsWithFilter(suffix, DESC_GETTER);
    }

    public Filter matches(String regex) {
        return new StringMatchesFilter(regex, DESC_GETTER);
    }
}

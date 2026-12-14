package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public final class IdFilter {

    public static final IdFilter INSTANCE = new IdFilter();

    private IdFilter() {
    }

    private static final KeyGetter ID_GETTER = new KeyGetter() {

        @Override
        public String getKey(UiObject nodeInfo) {
            return nodeInfo.getViewIdResourceName();
        }

        @Override
        public String toString() {
            return "id";
        }
    };

    public StringEqualsFilter equals(String id) {
        return new StringEqualsFilter(id, ID_GETTER);
    }

    public StringStartsWithFilter startsWith(String prefix) {
        return new StringStartsWithFilter(prefix, ID_GETTER);
    }

    public StringEndsWithFilter endsWith(String suffix) {
        return new StringEndsWithFilter(suffix, ID_GETTER);
    }

    public StringContainsFilter contains(String contains) {
        return new StringContainsFilter(contains, ID_GETTER);
    }

    public StringMatchesFilter matches(String regex) {
        return new StringMatchesFilter(regex, ID_GETTER);
    }

}

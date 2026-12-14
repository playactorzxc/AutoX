package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public final class PackageNameFilter {

    public static final PackageNameFilter INSTANCE = new PackageNameFilter();

    private PackageNameFilter() {
    }

    private static final KeyGetter PACKAGE_NAME_GETTER = new KeyGetter() {
        @Override
        public String getKey(UiObject nodeInfo) {
            CharSequence charSequence = nodeInfo.getPackageName();
            return charSequence != null ? charSequence.toString() : null;
        }

        @Override
        public String toString() {
            return "packageName";
        }
    };

    public Filter equals(String text) {
        return new StringEqualsFilter(text, PACKAGE_NAME_GETTER);
    }

    public Filter contains(String str) {
        return new StringContainsFilter(str, PACKAGE_NAME_GETTER);
    }

    public Filter startsWith(String prefix) {
        return new StringStartsWithFilter(prefix, PACKAGE_NAME_GETTER);
    }

    public Filter endsWith(String suffix) {
        return new StringEndsWithFilter(suffix, PACKAGE_NAME_GETTER);
    }

    public Filter matches(String regex) {
        return new StringMatchesFilter(regex, PACKAGE_NAME_GETTER);
    }
}

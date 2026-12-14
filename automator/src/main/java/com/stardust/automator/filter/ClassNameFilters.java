package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

/**
 * Created by Stardust on 2017/3/9.
 */

public final class ClassNameFilters {

    public static final ClassNameFilters INSTANCE = new ClassNameFilters();

    private ClassNameFilters() {
    }

    private static final KeyGetter CLASS_NAME_GETTER = new KeyGetter() {
        @Override
        public String getKey(UiObject nodeInfo) {
            CharSequence charSequence = nodeInfo.getClassName();
            return charSequence != null ? charSequence.toString() : null;
        }

        @Override
        public String toString() {
            return "className";
        }
    };

    public Filter equals(String text) {
        String className = text;
        if (!className.contains(".")) {
            className = "android.widget." + className;
        }
        return new StringEqualsFilter(className, CLASS_NAME_GETTER);
    }

    public Filter contains(String str) {
        return new StringContainsFilter(str, CLASS_NAME_GETTER);
    }

    public Filter startsWith(String prefix) {
        return new StringStartsWithFilter(prefix, CLASS_NAME_GETTER);
    }

    public Filter endsWith(String suffix) {
        return new StringEndsWithFilter(suffix, CLASS_NAME_GETTER);
    }

    public Filter matches(String regex) {
        return new StringMatchesFilter(regex, CLASS_NAME_GETTER);
    }
}

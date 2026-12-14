package com.stardust.automator.filter;

import com.stardust.automator.UiObject;

import java.util.LinkedList;

public class Selector implements Filter {

    private final LinkedList<Filter> mFilters = new LinkedList<>();

    @Override
    public boolean filter(UiObject node) {
        for (Filter filter : mFilters) {
            if (!filter.filter(node)) {
                return false;
            }
        }
        return true;
    }

    public void add(Filter filter) {
        mFilters.add(filter);
    }

    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        for (Filter filter : mFilters) {
            str.append(filter.toString()).append(".");
        }
        if (str.length() > 0) {
            str.deleteCharAt(str.length() - 1);
        }
        return str.toString();
    }

}

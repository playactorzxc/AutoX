package com.stardust.automator.search;

import com.stardust.automator.UiObject;
import com.stardust.automator.filter.Filter;

import java.util.ArrayList;

public interface SearchAlgorithm {

    ArrayList<UiObject> search(UiObject root, Filter filter, int limit);
}

package com.stardust.automator;

import android.graphics.Rect;
import android.os.Build;

import com.stardust.automator.filter.BooleanFilter;
import com.stardust.automator.filter.BoundsFilter;
import com.stardust.automator.filter.ClassNameFilters;
import com.stardust.automator.filter.DescFilters;
import com.stardust.automator.filter.Filter;
import com.stardust.automator.filter.IdFilter;
import com.stardust.automator.filter.IntFilter;
import com.stardust.automator.filter.PackageNameFilter;
import com.stardust.automator.filter.Selector;
import com.stardust.automator.filter.TextFilters;
import com.stardust.automator.search.BFS;
import com.stardust.automator.search.DFS;
import com.stardust.automator.search.SearchAlgorithm;

import java.lang.IllegalArgumentException;
import java.util.List;

/**
 * Created by Stardust on 2017/3/8.
 */

public class UiGlobalSelector {

    private final Selector mSelector = new Selector();

    private SearchAlgorithm mSearchAlgorithm = DFS.INSTANCE;

    //// 第一类筛选条件

    public UiGlobalSelector id(String id) {
        mSelector.add(IdFilter.INSTANCE.equals(id));
        return this;
    }

    public UiGlobalSelector idContains(String str) {
        mSelector.add(IdFilter.INSTANCE.contains(str));
        return this;
    }

    public UiGlobalSelector idStartsWith(String prefix) {
        mSelector.add(IdFilter.INSTANCE.startsWith(prefix));
        return this;
    }

    public UiGlobalSelector idEndsWith(String suffix) {
        mSelector.add(IdFilter.INSTANCE.endsWith(suffix));
        return this;
    }

    public UiGlobalSelector idMatches(String regex) {
        mSelector.add(IdFilter.INSTANCE.matches(regex));
        return this;
    }

    public UiGlobalSelector text(String text) {
        mSelector.add(TextFilters.INSTANCE.equals(text));
        return this;
    }

    public UiGlobalSelector textContains(String str) {
        mSelector.add(TextFilters.INSTANCE.contains(str));
        return this;
    }

    public UiGlobalSelector textStartsWith(String prefix) {
        mSelector.add(TextFilters.INSTANCE.startsWith(prefix));
        return this;
    }

    public UiGlobalSelector textEndsWith(String suffix) {
        mSelector.add(TextFilters.INSTANCE.endsWith(suffix));
        return this;
    }

    public UiGlobalSelector textMatches(String regex) {
        mSelector.add(TextFilters.INSTANCE.matches(regex));
        return this;
    }

    public UiGlobalSelector desc(String desc) {
        mSelector.add(DescFilters.INSTANCE.equals(desc));
        return this;
    }

    public UiGlobalSelector descContains(String str) {
        mSelector.add(DescFilters.INSTANCE.contains(str));
        return this;
    }

    public UiGlobalSelector descStartsWith(String prefix) {
        mSelector.add(DescFilters.INSTANCE.startsWith(prefix));
        return this;
    }

    public UiGlobalSelector descEndsWith(String suffix) {
        mSelector.add(DescFilters.INSTANCE.endsWith(suffix));
        return this;
    }

    public UiGlobalSelector descMatches(String regex) {
        mSelector.add(DescFilters.INSTANCE.matches(regex));
        return this;
    }

    public UiGlobalSelector className(String className) {
        mSelector.add(ClassNameFilters.INSTANCE.equals(className));
        return this;
    }

    public UiGlobalSelector classNameContains(String str) {
        mSelector.add(ClassNameFilters.INSTANCE.contains(str));
        return this;
    }

    public UiGlobalSelector classNameStartsWith(String prefix) {
        mSelector.add(ClassNameFilters.INSTANCE.startsWith(prefix));
        return this;
    }

    public UiGlobalSelector classNameEndsWith(String suffix) {
        mSelector.add(ClassNameFilters.INSTANCE.endsWith(suffix));
        return this;
    }

    public UiGlobalSelector classNameMatches(String regex) {
        mSelector.add(ClassNameFilters.INSTANCE.matches(regex));
        return this;
    }

    public UiGlobalSelector packageName(String packageName) {
        mSelector.add(PackageNameFilter.INSTANCE.equals(packageName));
        return this;
    }

    public UiGlobalSelector packageNameContains(String str) {
        mSelector.add(PackageNameFilter.INSTANCE.contains(str));
        return this;
    }

    public UiGlobalSelector packageNameStartsWith(String prefix) {
        mSelector.add(PackageNameFilter.INSTANCE.startsWith(prefix));
        return this;
    }

    public UiGlobalSelector packageNameEndsWith(String suffix) {
        mSelector.add(PackageNameFilter.INSTANCE.endsWith(suffix));
        return this;
    }

    public UiGlobalSelector packageNameMatches(String regex) {
        mSelector.add(PackageNameFilter.INSTANCE.matches(regex));
        return this;
    }

    public UiGlobalSelector bounds(int l, int t, int r, int b) {
        mSelector.add(new BoundsFilter(new Rect(l, t, r, b), BoundsFilter.TYPE_EQUALS));
        return this;
    }

    public UiGlobalSelector boundsInside(int l, int t, int r, int b) {
        mSelector.add(new BoundsFilter(new Rect(l, t, r, b), BoundsFilter.TYPE_INSIDE));
        return this;
    }

    public UiGlobalSelector boundsContains(int l, int t, int r, int b) {
        mSelector.add(new BoundsFilter(new Rect(l, t, r, b), BoundsFilter.TYPE_CONTAINS));
        return this;
    }

    public UiGlobalSelector drawingOrder(int order) {
        mSelector.add(new Filter() {
            @Override
            public boolean filter(UiObject node) {
                return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && node.getDrawingOrder() == order;
            }

            @Override
            public String toString() {
                return "drawingOrder(" + order + ")";
            }
        });
        return this;
    }

    //// 第二类筛选条件 -able

    public UiGlobalSelector checkable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCHECKABLE(), b));
        return this;
    }

    public UiGlobalSelector checked(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCHECKED(), b));
        return this;
    }

    public UiGlobalSelector focusable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getFOCUSABLE(), b));
        return this;
    }

    public UiGlobalSelector focused(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getFOCUSED(), b));
        return this;
    }

    public UiGlobalSelector visibleToUser(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getVISIBLE_TO_USER(), b));
        return this;
    }

    public UiGlobalSelector accessibilityFocused(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getACCESSIBILITY_FOCUSED(), b));
        return this;
    }

    public UiGlobalSelector selected(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getSELECTED(), b));
        return this;
    }

    public UiGlobalSelector clickable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCLICKABLE(), b));
        return this;
    }

    public UiGlobalSelector longClickable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getLONG_CLICKABLE(), b));
        return this;
    }

    public UiGlobalSelector enabled(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getENABLED(), b));
        return this;
    }

    public UiGlobalSelector password(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getPASSWORD(), b));
        return this;
    }

    public UiGlobalSelector scrollable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getSCROLLABLE(), b));
        return this;
    }

    public UiGlobalSelector editable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getEDITABLE(), b));
        return this;
    }

    public UiGlobalSelector contentInvalid(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCONTENT_INVALID(), b));
        return this;
    }

    public UiGlobalSelector contextClickable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCONTEXT_CLICKABLE(), b));
        return this;
    }

    public UiGlobalSelector multiLine(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getMULTI_LINE(), b));
        return this;
    }

    public UiGlobalSelector dismissable(boolean b) {
        mSelector.add(BooleanFilter.get(BooleanFilter.getDISMISSABLE(), b));
        return this;
    }

    public UiGlobalSelector checkable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCHECKABLE(), true));
        return this;
    }

    public UiGlobalSelector checked() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCHECKED(), true));
        return this;
    }

    public UiGlobalSelector focusable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getFOCUSABLE(), true));
        return this;
    }

    public UiGlobalSelector focused() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getFOCUSED(), true));
        return this;
    }

    public UiGlobalSelector visibleToUser() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getVISIBLE_TO_USER(), true));
        return this;
    }

    public UiGlobalSelector accessibilityFocused() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getACCESSIBILITY_FOCUSED(), true));
        return this;
    }

    public UiGlobalSelector selected() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getSELECTED(), true));
        return this;
    }

    public UiGlobalSelector clickable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCLICKABLE(), true));
        return this;
    }

    public UiGlobalSelector longClickable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getLONG_CLICKABLE(), true));
        return this;
    }

    public UiGlobalSelector enabled() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getENABLED(), true));
        return this;
    }

    public UiGlobalSelector password() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getPASSWORD(), true));
        return this;
    }

    public UiGlobalSelector scrollable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getSCROLLABLE(), true));
        return this;
    }

    public UiGlobalSelector editable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getEDITABLE(), true));
        return this;
    }

    public UiGlobalSelector contentInvalid() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCONTENT_INVALID(), true));
        return this;
    }

    public UiGlobalSelector contextClickable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getCONTEXT_CLICKABLE(), true));
        return this;
    }

    public UiGlobalSelector multiLine() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getMULTI_LINE(), true));
        return this;
    }

    public UiGlobalSelector dismissable() {
        mSelector.add(BooleanFilter.get(BooleanFilter.getDISMISSABLE(), true));
        return this;
    }


    //第三类 int
    public UiGlobalSelector depth(int d) {
        mSelector.add(new IntFilter(IntFilter.getDEPTH(), d));
        return this;
    }

    public UiGlobalSelector row(int d) {
        mSelector.add(new IntFilter(IntFilter.getROW(), d));
        return this;
    }

    public UiGlobalSelector rowCount(int d) {
        mSelector.add(new IntFilter(IntFilter.getROW_COUNT(), d));
        return this;
    }

    public UiGlobalSelector rowSpan(int d) {
        mSelector.add(new IntFilter(IntFilter.getROW_SPAN(), d));
        return this;
    }

    public UiGlobalSelector column(int d) {
        mSelector.add(new IntFilter(IntFilter.getCOLUMN(), d));
        return this;
    }

    public UiGlobalSelector columnCount(int d) {
        mSelector.add(new IntFilter(IntFilter.getCOLUMN_COUNT(), d));
        return this;
    }

    public UiGlobalSelector columnSpan(int d) {
        mSelector.add(new IntFilter(IntFilter.getCOLUMN_SPAN(), d));
        return this;
    }

    public UiGlobalSelector indexInParent(int index) {
        mSelector.add(new IntFilter(IntFilter.getINDEX_IN_PARENT(), index));
        return this;
    }


    public UiGlobalSelector filter(final BooleanFilter.BooleanSupplier filter) {
        mSelector.add(new Filter() {
            @Override
            public boolean filter(UiObject node) {
                return filter.get(node);
            }
        });
        return this;
    }

    public UiObjectCollection findOf(UiObject node, int max) {
        return UiObjectCollection.of(findAndReturnList(node, max));
    }

    public UiObjectCollection findOf(UiObject node) {
        return findOf(node, Integer.MAX_VALUE);
    }


    public UiObject findOneOf(UiObject node) {
        UiObjectCollection collection = findOf(node, 1);
        if (collection.size() == 0) {
            return null;
        } else {
            return collection.get(0);
        }
    }

    public UiGlobalSelector addFilter(Filter filter) {
        mSelector.add(filter);
        return this;
    }

    public UiGlobalSelector algorithm(String algorithm) {
        if (algorithm.equalsIgnoreCase("BFS")) {
            mSearchAlgorithm = BFS.INSTANCE;
            return this;
        }
        if (algorithm.equalsIgnoreCase("DFS")) {
            mSearchAlgorithm = DFS.INSTANCE;
            return this;
        }
        throw new IllegalArgumentException("unknown algorithm: " + algorithm);
    }

    public List<UiObject> findAndReturnList(UiObject node, int max) {
        return mSearchAlgorithm.search(node, mSelector, max);
    }

    public List<UiObject> findAndReturnList(UiObject node) {
        return findAndReturnList(node, Integer.MAX_VALUE);
    }


    @Override
    public String toString() {
        return mSelector.toString();
    }
}

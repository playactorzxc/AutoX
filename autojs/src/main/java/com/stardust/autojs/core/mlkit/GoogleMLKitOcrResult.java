package com.stardust.autojs.core.mlkit;

import android.graphics.Rect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import kotlin.jvm.functions.Function1;

/**
 * 等价于 Kotlin 的 {@code data class GoogleMLKitOcrResult}。
 */
public class GoogleMLKitOcrResult implements Comparable<GoogleMLKitOcrResult> {

    private final int level;
    private final float confidence;
    private String text;
    private final String language;
    private final Rect bounds;
    private List<GoogleMLKitOcrResult> children;

    public GoogleMLKitOcrResult(int level, float confidence, String text, String language,
                                Rect bounds, List<GoogleMLKitOcrResult> children) {
        this.level = level;
        this.confidence = confidence;
        this.text = text;
        this.language = language;
        this.bounds = bounds;
        this.children = children;
    }

    public GoogleMLKitOcrResult(int level, String text) {
        this(level, -1f, text, null, null, null);
    }

    public GoogleMLKitOcrResult(int level, float confidence, String text) {
        this(level, confidence, text, null, null, null);
    }

    public GoogleMLKitOcrResult(int level, String text, String language, Rect bounds,
                                List<GoogleMLKitOcrResult> children) {
        this(level, -1f, text, language, bounds, children);
    }

    public int getLevel() {
        return level;
    }

    public float getConfidence() {
        return confidence;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getLanguage() {
        return language;
    }

    public Rect getBounds() {
        return bounds;
    }

    public List<GoogleMLKitOcrResult> getChildren() {
        return children;
    }

    public void setChildren(List<GoogleMLKitOcrResult> children) {
        this.children = children;
    }

    public GoogleMLKitOcrResult find(Function1<GoogleMLKitOcrResult, Boolean> predicate) {
        return Companion.recursiveFind(this, predicate);
    }

    public GoogleMLKitOcrResult find(int level,
                                     Function1<GoogleMLKitOcrResult, Boolean> predicate) {
        return find(item -> item.getLevel() == level && predicate.invoke(item));
    }

    public List<GoogleMLKitOcrResult> filter(
            Function1<GoogleMLKitOcrResult, Boolean> predicate) {
        List<GoogleMLKitOcrResult> filterList = new ArrayList<>();
        Companion.recursiveFilter(filterList, this, false, predicate);
        return filterList;
    }

    public List<GoogleMLKitOcrResult> filter(
            int level, Function1<GoogleMLKitOcrResult, Boolean> predicate) {
        return filter(item -> item.getLevel() == level && predicate.invoke(item));
    }

    public List<GoogleMLKitOcrResult> toArray(int level) {
        List<GoogleMLKitOcrResult> filterList = new ArrayList<>();
        Companion.recursiveFilter(filterList, this, true, item -> item.getLevel() == level);
        return filterList;
    }

    public List<GoogleMLKitOcrResult> toArray() {
        List<GoogleMLKitOcrResult> filterList = new ArrayList<>();
        Companion.recursiveFilter(filterList, this, true, item -> true);
        return filterList;
    }

    public void sort() {
        if (getChildren() != null && !getChildren().isEmpty()) {
            Companion.recursiveSort(this);
        }
    }

    public GoogleMLKitOcrResult sorted() {
        GoogleMLKitOcrResult newResult = copy();
        if (getChildren() != null && !getChildren().isEmpty()) {
            Companion.recursiveSort(newResult);
        }
        return newResult;
    }

    /**
     * 等价于 Kotlin data class 生成的 copy()。
     */
    public GoogleMLKitOcrResult copy() {
        return new GoogleMLKitOcrResult(level, confidence, text, language, bounds, children);
    }

    public GoogleMLKitOcrResult copy(int level, float confidence, String text, String language,
                                     Rect bounds, List<GoogleMLKitOcrResult> children) {
        return new GoogleMLKitOcrResult(level, confidence, text, language, bounds, children);
    }

    public GoogleMLKitOcrResult copyWithChildren(List<GoogleMLKitOcrResult> children) {
        return new GoogleMLKitOcrResult(level, confidence, text, language, bounds, children);
    }

    @Override
    public int compareTo(GoogleMLKitOcrResult other) {
        float deviation = Math.max(getBounds().height() / 2f, other.getBounds().height() / 2f);
        if (Math.abs((getBounds().top + getBounds().bottom) / 2f
                - (other.getBounds().top + other.getBounds().bottom) / 2f) < deviation) {
            return getBounds().left - other.getBounds().left;
        } else {
            return getBounds().bottom - other.getBounds().bottom;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GoogleMLKitOcrResult that = (GoogleMLKitOcrResult) o;
        return level == that.level
                && Float.compare(that.confidence, confidence) == 0
                && Objects.equals(text, that.text)
                && Objects.equals(language, that.language)
                && Objects.equals(bounds, that.bounds)
                && Objects.equals(children, that.children);
    }

    @Override
    public int hashCode() {
        return Objects.hash(level, confidence, text, language, bounds, children);
    }

    @Override
    public String toString() {
        return "GoogleMLKitOcrResult(level=" + level
                + ", confidence=" + confidence
                + ", text=" + text
                + ", language=" + language
                + ", bounds=" + bounds
                + ", children=" + children + ")";
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        static GoogleMLKitOcrResult recursiveFind(
                GoogleMLKitOcrResult mlKitOcrResult,
                Function1<GoogleMLKitOcrResult, Boolean> predicate) {
            if (predicate.invoke(mlKitOcrResult) && mlKitOcrResult.getLevel() > 0)
                return mlKitOcrResult;
            List<GoogleMLKitOcrResult> children = mlKitOcrResult.getChildren();
            if (children != null && !children.isEmpty()) {
                for (GoogleMLKitOcrResult child : children) {
                    GoogleMLKitOcrResult result = recursiveFind(child, predicate);
                    if (result != null) return result;
                }
            }
            return null;
        }

        static void recursiveFilter(List<GoogleMLKitOcrResult> filterList,
                                     GoogleMLKitOcrResult mlKitOcrResult,
                                     boolean childToNull,
                                     Function1<GoogleMLKitOcrResult, Boolean> predicate) {
            if (predicate.invoke(mlKitOcrResult) && mlKitOcrResult.getLevel() > 0) {
                filterList.add(childToNull
                        ? mlKitOcrResult.copyWithChildren(null)
                        : mlKitOcrResult);
            }
            List<GoogleMLKitOcrResult> children = mlKitOcrResult.getChildren();
            if (children != null && !children.isEmpty()) {
                for (GoogleMLKitOcrResult child : children) {
                    recursiveFilter(filterList, child, childToNull, predicate);
                }
            }
        }

        static void recursiveSort(GoogleMLKitOcrResult mlKitOcrResult) {
            List<GoogleMLKitOcrResult> children = mlKitOcrResult.getChildren();
            if (children != null && !children.isEmpty()) {
                List<GoogleMLKitOcrResult> sorted = new ArrayList<>(children);
                Collections.sort(sorted);
                mlKitOcrResult.setChildren(sorted);

                StringBuilder stringBuilder = new StringBuilder();
                List<GoogleMLKitOcrResult> current = mlKitOcrResult.getChildren();
                for (int index = 0; index < current.size(); index++) {
                    GoogleMLKitOcrResult child = current.get(index);
                    GoogleMLKitOcrResult lastElement = index - 1 >= 0 ? current.get(index - 1) : null;
                    if (lastElement != null) {
                        if (child.getBounds().top
                                >= lastElement.getBounds().bottom
                                - lastElement.getBounds().height() / 4f) {
                            stringBuilder.append("\n");
                        }
                    }
                    stringBuilder.append(child.getText());
                }
                mlKitOcrResult.setText(stringBuilder.toString());

                for (GoogleMLKitOcrResult child : mlKitOcrResult.getChildren()) {
                    recursiveSort(child);
                }
            }
        }
    }
}

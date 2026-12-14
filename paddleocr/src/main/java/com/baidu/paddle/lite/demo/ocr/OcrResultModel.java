package com.baidu.paddle.lite.demo.ocr;

import android.graphics.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * 由 Kotlin {@code data class OcrResultModel(...)} 转换而来。
 */
public final class OcrResultModel {

    private final List<Point> points;
    private final List<Integer> wordIndex;
    private String label;
    private float confidence;

    public OcrResultModel() {
        this(new ArrayList<Point>(), new ArrayList<Integer>(), null, 0f);
    }

    public OcrResultModel(List<Point> points, List<Integer> wordIndex, String label, float confidence) {
        this.points = points;
        this.wordIndex = wordIndex;
        this.label = label;
        this.confidence = confidence;
    }

    public List<Point> getPoints() {
        return points;
    }

    public List<Integer> getWordIndex() {
        return wordIndex;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public float getConfidence() {
        return confidence;
    }

    public void setConfidence(float confidence) {
        this.confidence = confidence;
    }

    public void addPoints(int x, int y) {
        Point point = new Point(x, y);
        points.add(point);
    }

    public void addWordIndex(int index) {
        wordIndex.add(index);
    }

    public List<Point> component1() {
        return points;
    }

    public List<Integer> component2() {
        return wordIndex;
    }

    public String component3() {
        return label;
    }

    public float component4() {
        return confidence;
    }

    public OcrResultModel copy(List<Point> points, List<Integer> wordIndex, String label, float confidence) {
        return new OcrResultModel(points, wordIndex, label, confidence);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OcrResultModel)) {
            return false;
        }
        OcrResultModel that = (OcrResultModel) o;
        if (points != null ? !points.equals(that.points) : that.points != null) {
            return false;
        }
        if (wordIndex != null ? !wordIndex.equals(that.wordIndex) : that.wordIndex != null) {
            return false;
        }
        if (label != null ? !label.equals(that.label) : that.label != null) {
            return false;
        }
        return Float.compare(confidence, that.confidence) == 0;
    }

    @Override
    public int hashCode() {
        int result = points != null ? points.hashCode() : 0;
        result = 31 * result + (wordIndex != null ? wordIndex.hashCode() : 0);
        result = 31 * result + (label != null ? label.hashCode() : 0);
        result = 31 * result + Float.valueOf(confidence).hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "OcrResultModel(points=" + points
                + ", wordIndex=" + wordIndex
                + ", label=" + label
                + ", confidence=" + confidence
                + ")";
    }
}

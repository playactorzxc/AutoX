package com.baidu.paddle.lite.demo.ocr;

import android.graphics.Rect;

/**
 * 由 Kotlin {@code data class OcrResult(...)} 转换而来。
 * <p>
 * 原本使用 {@code @JvmField} 暴露 public final 字段，此处保持一致，
 * 以便 Rhino / JS 侧按字段名读取。
 */
public final class OcrResult implements Comparable<OcrResult> {

    public final float confidence;
    public final float preprocessTime;
    public final float inferenceTime;
    public final String text;
    public final Rect bounds;

    @Deprecated
    public final String words;

    public OcrResult(float confidence, float preprocessTime, float inferenceTime, String text, Rect bounds) {
        this.confidence = confidence;
        this.preprocessTime = preprocessTime;
        this.inferenceTime = inferenceTime;
        this.text = text;
        this.bounds = bounds;
        this.words = text;
    }

    public float component1() {
        return confidence;
    }

    public float component2() {
        return preprocessTime;
    }

    public float component3() {
        return inferenceTime;
    }

    public String component4() {
        return text;
    }

    public Rect component5() {
        return bounds;
    }

    public OcrResult copy(float confidence, float preprocessTime, float inferenceTime, String text, Rect bounds) {
        return new OcrResult(confidence, preprocessTime, inferenceTime, text, bounds);
    }

    @Deprecated
    public String getWords() {
        return text;
    }

    @Deprecated
    public float getConfidence() {
        return confidence;
    }

    @Deprecated
    public float getPreprocessTime() {
        return preprocessTime;
    }

    @Deprecated
    public float getInferenceTime() {
        return inferenceTime;
    }

    @Deprecated
    public Rect getBounds() {
        return bounds;
    }

    @Override
    public int compareTo(OcrResult other) {
        float deviation = Math.max(bounds.height() / 2f, other.bounds.height() / 2f);
        if (Math.abs((bounds.top + bounds.bottom) / 2f - (other.bounds.top + other.bounds.bottom) / 2f) < deviation) {
            return bounds.left - other.bounds.left;
        } else {
            return bounds.bottom - other.bounds.bottom;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OcrResult)) {
            return false;
        }
        OcrResult that = (OcrResult) o;
        if (Float.compare(confidence, that.confidence) != 0) {
            return false;
        }
        if (Float.compare(preprocessTime, that.preprocessTime) != 0) {
            return false;
        }
        if (Float.compare(inferenceTime, that.inferenceTime) != 0) {
            return false;
        }
        if (text != null ? !text.equals(that.text) : that.text != null) {
            return false;
        }
        return bounds != null ? bounds.equals(that.bounds) : that.bounds == null;
    }

    @Override
    public int hashCode() {
        int result = Float.valueOf(confidence).hashCode();
        result = 31 * result + Float.valueOf(preprocessTime).hashCode();
        result = 31 * result + Float.valueOf(inferenceTime).hashCode();
        result = 31 * result + (text != null ? text.hashCode() : 0);
        result = 31 * result + (bounds != null ? bounds.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        return "OcrResult(confidence=" + confidence
                + ", preprocessTime=" + preprocessTime
                + ", inferenceTime=" + inferenceTime
                + ", text=" + text
                + ", bounds=" + bounds
                + ")";
    }
}

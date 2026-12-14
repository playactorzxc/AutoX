package com.stardust.autojs.project;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Modified by wilinz on 2022/5/23
 */
public class ScriptConfig {

    public static final String FEATURE_CONTINUATION = "continuation";

    @SerializedName("useFeatures")
    private List<String> features;

    @SerializedName("uiMode")
    private boolean uiMode;

    public ScriptConfig() {
        this(Collections.emptyList(), false);
    }

    public ScriptConfig(List<String> features, boolean uiMode) {
        this.features = features;
        this.uiMode = uiMode;
    }

    public List<String> getFeatures() {
        return features;
    }

    public void setFeatures(List<String> features) {
        this.features = features;
    }

    public boolean getUiMode() {
        return uiMode;
    }

    public void setUiMode(boolean uiMode) {
        this.uiMode = uiMode;
    }

    public boolean hasFeature(String feature) {
        return features.contains(feature);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScriptConfig that = (ScriptConfig) o;
        return uiMode == that.uiMode && Objects.equals(features, that.features);
    }

    @Override
    public int hashCode() {
        return Objects.hash(features, uiMode);
    }

    @Override
    public String toString() {
        return "ScriptConfig(features=" + features + ", uiMode=" + uiMode + ")";
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static String getFEATURE_CONTINUATION() {
            return FEATURE_CONTINUATION;
        }
    }

    public static String getFEATURE_CONTINUATION() {
        return FEATURE_CONTINUATION;
    }
}

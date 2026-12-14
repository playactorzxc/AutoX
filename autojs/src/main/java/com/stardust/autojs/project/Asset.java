package com.stardust.autojs.project;

import androidx.annotation.Keep;

import java.util.Objects;

/**
 * Modified by wilinz on 2022/5/23
 */
@Keep
public class Asset {

    private String form;
    private String to;

    public Asset(String form, String to) {
        this.form = form;
        this.to = to;
    }

    public String getForm() {
        return form;
    }

    public void setForm(String form) {
        this.form = form;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Asset asset = (Asset) o;
        return Objects.equals(form, asset.form) && Objects.equals(to, asset.to);
    }

    @Override
    public int hashCode() {
        return Objects.hash(form, to);
    }

    @Override
    public String toString() {
        return "Asset(form=" + form + ", to=" + to + ")";
    }
}

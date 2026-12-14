package com.stardust.autojs.project;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

/**
 * Modified by wilinz on 2022/5/23
 */
public class SigningConfig {

    @SerializedName("alias")
    private String alias;

    @SerializedName("keystore")
    private String keyStore;

    public SigningConfig() {
    }

    public SigningConfig(String alias, String keyStore) {
        this.alias = alias;
        this.keyStore = keyStore;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getKeyStore() {
        return keyStore;
    }

    public void setKeyStore(String keyStore) {
        this.keyStore = keyStore;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SigningConfig that = (SigningConfig) o;
        return Objects.equals(alias, that.alias) && Objects.equals(keyStore, that.keyStore);
    }

    @Override
    public int hashCode() {
        return Objects.hash(alias, keyStore);
    }

    @Override
    public String toString() {
        return "SigningConfig(alias=" + alias + ", keyStore=" + keyStore + ")";
    }
}

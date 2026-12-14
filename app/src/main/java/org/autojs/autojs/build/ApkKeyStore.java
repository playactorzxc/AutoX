package org.autojs.autojs.build;

import java.io.Serializable;

/**
 * @author wilinz
 * @date 2022/5/23
 * <p>
 * 由 Kotlin {@code data class ApkKeyStore(...) : Serializable} 转换而来，
 * 补齐了 {@code equals/hashCode/toString/copy/componentN} 等 data class 生成的方法。
 */
public class ApkKeyStore implements Serializable {

    private String path = null;

    private String name = null;

    private String alias = null;

    private String password = null;

    private boolean isVerified = false;

    public ApkKeyStore() {
    }

    public ApkKeyStore(String path, String name, String alias, String password, boolean isVerified) {
        this.path = path;
        this.name = name;
        this.alias = alias;
        this.password = password;
        this.isVerified = isVerified;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public void setVerified(boolean verified) {
        isVerified = verified;
    }

    public String component1() {
        return path;
    }

    public String component2() {
        return name;
    }

    public String component3() {
        return alias;
    }

    public String component4() {
        return password;
    }

    public boolean component5() {
        return isVerified;
    }

    public ApkKeyStore copy(String path, String name, String alias, String password, boolean isVerified) {
        return new ApkKeyStore(path, name, alias, password, isVerified);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ApkKeyStore)) {
            return false;
        }
        ApkKeyStore that = (ApkKeyStore) o;
        if (isVerified != that.isVerified) {
            return false;
        }
        if (path != null ? !path.equals(that.path) : that.path != null) {
            return false;
        }
        if (name != null ? !name.equals(that.name) : that.name != null) {
            return false;
        }
        if (alias != null ? !alias.equals(that.alias) : that.alias != null) {
            return false;
        }
        return password != null ? password.equals(that.password) : that.password == null;
    }

    @Override
    public int hashCode() {
        int result = path != null ? path.hashCode() : 0;
        result = 31 * result + (name != null ? name.hashCode() : 0);
        result = 31 * result + (alias != null ? alias.hashCode() : 0);
        result = 31 * result + (password != null ? password.hashCode() : 0);
        result = 31 * result + (isVerified ? 1 : 0);
        return result;
    }

    @Override
    public String toString() {
        return "ApkKeyStore(" +
                "path=" + path +
                ", name=" + name +
                ", alias=" + alias +
                ", password=" + password +
                ", isVerified=" + isVerified +
                ")";
    }
}

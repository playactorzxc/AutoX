package com.stardust.autojs.project;

import androidx.annotation.Keep;

import com.google.gson.annotations.SerializedName;
import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.R;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Modified by wilinz on 2022/5/23
 */
@Keep
public class LaunchConfig {

    @SerializedName("displaySplash")
    private boolean displaySplash = true;
    @SerializedName("hideLogs")
    private boolean isHideLogs = false;
    @SerializedName("permissions")
    private List<String> permissions = Collections.emptyList();
    @SerializedName("serviceDesc")
    private String serviceDesc = GlobalAppContext.get()
            .getString(R.string.text_accessibility_service_description);
    @SerializedName("splashIcon")
    private String splashIcon;
    @SerializedName("splashText")
    private String splashText = "Powered by Autoxjs.com";
    @SerializedName("stableMode")
    private boolean isStableMode = false;
    @SerializedName("volumeUpcontrol")
    private boolean isVolumeUpControl = false;
    @SerializedName("hideLauncher")
    private boolean isHideLauncher = false;
    @SerializedName("hideAccessibilityServices")
    private boolean isHideAccessibilityServices = false;

    public LaunchConfig() {
    }

    public LaunchConfig(boolean displaySplash, boolean isHideLogs, List<String> permissions,
                        String serviceDesc, String splashIcon, String splashText,
                        boolean isStableMode, boolean isVolumeUpControl, boolean isHideLauncher,
                        boolean isHideAccessibilityServices) {
        this.displaySplash = displaySplash;
        this.isHideLogs = isHideLogs;
        this.permissions = permissions;
        this.serviceDesc = serviceDesc;
        this.splashIcon = splashIcon;
        this.splashText = splashText;
        this.isStableMode = isStableMode;
        this.isVolumeUpControl = isVolumeUpControl;
        this.isHideLauncher = isHideLauncher;
        this.isHideAccessibilityServices = isHideAccessibilityServices;
    }

    public boolean getDisplaySplash() {
        return displaySplash;
    }

    public void setDisplaySplash(boolean displaySplash) {
        this.displaySplash = displaySplash;
    }

    public boolean isHideLogs() {
        return isHideLogs;
    }

    public void setHideLogs(boolean hideLogs) {
        isHideLogs = hideLogs;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }

    public String getServiceDesc() {
        return serviceDesc;
    }

    public void setServiceDesc(String serviceDesc) {
        this.serviceDesc = serviceDesc;
    }

    public String getSplashIcon() {
        return splashIcon;
    }

    public void setSplashIcon(String splashIcon) {
        this.splashIcon = splashIcon;
    }

    public String getSplashText() {
        return splashText;
    }

    public void setSplashText(String splashText) {
        this.splashText = splashText;
    }

    public boolean isStableMode() {
        return isStableMode;
    }

    public void setStableMode(boolean stableMode) {
        isStableMode = stableMode;
    }

    public boolean isVolumeUpControl() {
        return isVolumeUpControl;
    }

    public void setVolumeUpControl(boolean volumeUpControl) {
        isVolumeUpControl = volumeUpControl;
    }

    public boolean isHideLauncher() {
        return isHideLauncher;
    }

    public void setHideLauncher(boolean hideLauncher) {
        isHideLauncher = hideLauncher;
    }

    public boolean isHideAccessibilityServices() {
        return isHideAccessibilityServices;
    }

    public void setHideAccessibilityServices(boolean hideAccessibilityServices) {
        isHideAccessibilityServices = hideAccessibilityServices;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LaunchConfig that = (LaunchConfig) o;
        return displaySplash == that.displaySplash
                && isHideLogs == that.isHideLogs
                && isStableMode == that.isStableMode
                && isVolumeUpControl == that.isVolumeUpControl
                && isHideLauncher == that.isHideLauncher
                && isHideAccessibilityServices == that.isHideAccessibilityServices
                && Objects.equals(permissions, that.permissions)
                && Objects.equals(serviceDesc, that.serviceDesc)
                && Objects.equals(splashIcon, that.splashIcon)
                && Objects.equals(splashText, that.splashText);
    }

    @Override
    public int hashCode() {
        return Objects.hash(displaySplash, isHideLogs, permissions, serviceDesc, splashIcon,
                splashText, isStableMode, isVolumeUpControl, isHideLauncher,
                isHideAccessibilityServices);
    }

    @Override
    public String toString() {
        return "LaunchConfig(displaySplash=" + displaySplash
                + ", isHideLogs=" + isHideLogs
                + ", permissions=" + permissions
                + ", serviceDesc=" + serviceDesc
                + ", splashIcon=" + splashIcon
                + ", splashText=" + splashText
                + ", isStableMode=" + isStableMode
                + ", isVolumeUpControl=" + isVolumeUpControl
                + ", isHideLauncher=" + isHideLauncher
                + ", isHideAccessibilityServices=" + isHideAccessibilityServices + ")";
    }
}

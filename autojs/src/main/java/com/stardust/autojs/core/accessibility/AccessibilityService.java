package com.stardust.autojs.core.accessibility;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.os.Build;

import com.stardust.autojs.core.pref.Pref;

public class AccessibilityService extends com.stardust.view.accessibility.AccessibilityService {

    @Override
    public void onServiceConnected() {
        AccessibilityServiceInfo serviceInfo = getServiceInfo();
        if (Pref.INSTANCE.isStableModeEnabled()) {
            serviceInfo.flags = serviceInfo.flags
                    & ~AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        } else {
            serviceInfo.flags = serviceInfo.flags
                    | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (Pref.INSTANCE.isGestureObservingEnabled()) {
                serviceInfo.flags = serviceInfo.flags
                        | AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE;
            } else {
                serviceInfo.flags = serviceInfo.flags
                        & ~AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE;
            }
        }
        serviceInfo.flags = serviceInfo.flags
                | AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY;
        setServiceInfo(serviceInfo);
        super.onServiceConnected();
    }
}

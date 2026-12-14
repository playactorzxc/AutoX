package com.stardust.view.accessibility;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Created by Stardust on 2017/7/13.
 */

public class LayoutInspectService extends AccessibilityService {


    @Override
    public void onServiceConnected() {
        AccessibilityServiceInfo info = getServiceInfo();
        info.flags = info.flags | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        setServiceInfo(info);
        super.onServiceConnected();
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        public static final LayoutInspectService instance = null;
    }

    public static LayoutInspectService getInstance() {
        return Companion.instance;
    }
}

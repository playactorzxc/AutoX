package com.stardust.view.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

import java.util.Set;

/**
 * Created by Stardust on 2017/2/14.
 */

public interface AccessibilityDelegate {

    /**
     * 返回调用onAccessibilityEvent时的EventType的集合。如果需要对所有EventType都有效，返回null。
     *
     * @return
     */
    Set<Integer> getEventTypes();

    boolean onAccessibilityEvent(AccessibilityService service, AccessibilityEvent event);

    Companion Companion = new Companion();

    public static final class Companion {

        public static final Set<Integer> ALL_EVENT_TYPES = null;
    }

    public static Set<Integer> getALL_EVENT_TYPES() {
        return Companion.ALL_EVENT_TYPES;
    }

}

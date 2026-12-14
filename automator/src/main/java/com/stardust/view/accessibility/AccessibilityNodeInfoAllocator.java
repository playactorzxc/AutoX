package com.stardust.view.accessibility;

import android.os.Build;

import androidx.annotation.RequiresApi;

import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import android.util.Log;
import android.view.accessibility.AccessibilityNodeInfo;

import com.stardust.automator.BuildConfig;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by Stardust on 2017/3/22.
 */

public class AccessibilityNodeInfoAllocator {

    private final HashMap<AccessibilityNodeInfo, String> mAccessibilityNodeInfoList = new HashMap<>();

    public AccessibilityNodeInfo getChild(AccessibilityNodeInfo parent, int i) {
        return add(parent.getChild(i));
    }

    public AccessibilityNodeInfoCompat getChild(AccessibilityNodeInfoCompat parent, int i) {
        AccessibilityNodeInfoCompat compat = parent.getChild(i);
        add((AccessibilityNodeInfo) compat.getInfo());
        return compat;
    }

    public AccessibilityNodeInfo getParent(AccessibilityNodeInfo n) {
        return add(n.getParent());
    }


    public AccessibilityNodeInfoCompat getParent(AccessibilityNodeInfoCompat n) {
        AccessibilityNodeInfoCompat compat = n.getParent();
        add((AccessibilityNodeInfo) compat.getInfo());
        return compat;
    }

    public List<AccessibilityNodeInfo> findAccessibilityNodeInfosByText(AccessibilityNodeInfo root, String text) {
        List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByText(text);
        addAll(list);
        return list;
    }


    public List<AccessibilityNodeInfoCompat> findAccessibilityNodeInfosByText(AccessibilityNodeInfoCompat root, String text) {
        List<AccessibilityNodeInfoCompat> list = root.findAccessibilityNodeInfosByText(text);
        addAll(list);
        return list;
    }

    @RequiresApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
    public List<AccessibilityNodeInfo> findAccessibilityNodeInfosByViewId(AccessibilityNodeInfo root, String id) {
        List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByViewId(id);
        addAll(list);
        return list;
    }


    public List<AccessibilityNodeInfoCompat> findAccessibilityNodeInfosByViewId(AccessibilityNodeInfoCompat root, String id) {
        List<AccessibilityNodeInfoCompat> list = root.findAccessibilityNodeInfosByViewId(id);
        addAll(list);
        return list;
    }

    public void recycle(AccessibilityNodeInfo nodeInfo) {
        nodeInfo.recycle();
        mAccessibilityNodeInfoList.remove(nodeInfo);
    }

    public void recycle(AccessibilityNodeInfoCompat nodeInfo) {
        recycle((AccessibilityNodeInfo) nodeInfo.getInfo());
    }

    public int recycleAll() {
        int notRecycledCount = 0;
        int size = mAccessibilityNodeInfoList.size();
        for (Map.Entry<AccessibilityNodeInfo, String> entry : mAccessibilityNodeInfoList.entrySet()) {
            try {
                entry.getKey().recycle();
                notRecycledCount++;
                if (Companion.DEBUG) {
                    String value = entry.getValue();
                    if (value != null) {
                        Log.w(Companion.TAG, value);
                    }
                }
            } catch (IllegalStateException ignored) {
            }

        }
        Log.v(Companion.TAG, "Total: " + size + " Not recycled: " + notRecycledCount);
        return notRecycledCount;
    }

    public AccessibilityNodeInfo add(AccessibilityNodeInfo nodeInfo) {
        String stackTrace = Companion.DEBUG ? Arrays.toString(Thread.currentThread().getStackTrace()) : null;
        if (nodeInfo != null) {
            mAccessibilityNodeInfoList.put(nodeInfo, stackTrace);
        }
        return nodeInfo;
    }

    private void addAll(Collection<?> nodeInfos) {
        String stackTrace = Companion.DEBUG ? Arrays.toString(Thread.currentThread().getStackTrace()) : null;
        for (Object nodeInfo : nodeInfos) {
            if (nodeInfo instanceof AccessibilityNodeInfo) {
                mAccessibilityNodeInfoList.put((AccessibilityNodeInfo) nodeInfo, stackTrace);
            } else if (nodeInfo instanceof AccessibilityNodeInfoCompat) {
                mAccessibilityNodeInfoList.put((AccessibilityNodeInfo) ((AccessibilityNodeInfoCompat) nodeInfo).getInfo(), stackTrace);
            }
        }
    }

    private static class NoOpAllocator extends AccessibilityNodeInfoAllocator {

        @Override
        public AccessibilityNodeInfoCompat getParent(AccessibilityNodeInfoCompat n) {
            return n.getParent();
        }

        @Override
        public AccessibilityNodeInfo getParent(AccessibilityNodeInfo n) {
            return n.getParent();
        }

        @Override
        public AccessibilityNodeInfoCompat getChild(AccessibilityNodeInfoCompat parent, int i) {
            return parent.getChild(i);
        }

        @Override
        public AccessibilityNodeInfo getChild(AccessibilityNodeInfo parent, int i) {
            return parent.getChild(i);
        }

        @Override
        public List<AccessibilityNodeInfoCompat> findAccessibilityNodeInfosByViewId(AccessibilityNodeInfoCompat root, String id) {
            return root.findAccessibilityNodeInfosByViewId(id);
        }


        @RequiresApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
        @Override
        public List<AccessibilityNodeInfo> findAccessibilityNodeInfosByViewId(AccessibilityNodeInfo root, String id) {
            return root.findAccessibilityNodeInfosByViewId(id);
        }

        @Override
        public List<AccessibilityNodeInfo> findAccessibilityNodeInfosByText(AccessibilityNodeInfo root, String text) {
            return root.findAccessibilityNodeInfosByText(text);
        }

        @Override
        public List<AccessibilityNodeInfoCompat> findAccessibilityNodeInfosByText(AccessibilityNodeInfoCompat root, String text) {
            return root.findAccessibilityNodeInfosByText(text);
        }

        @Override
        public void recycle(AccessibilityNodeInfo nodeInfo) {
            super.recycle(nodeInfo);
        }

        @Override
        public void recycle(AccessibilityNodeInfoCompat nodeInfo) {
            super.recycle(nodeInfo);
        }

        @Override
        public int recycleAll() {
            return -1;
        }


    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        public static final AccessibilityNodeInfoAllocator NONE = new NoOpAllocator();

        private static final String TAG = "AccessibilityAllocator";

        private static final boolean DEBUG = BuildConfig.DEBUG;

        public static final AccessibilityNodeInfoAllocator global = new AccessibilityNodeInfoAllocator();

        public static AccessibilityNodeInfoAllocator getNONE() {
            return NONE;
        }

        public static AccessibilityNodeInfoAllocator getGlobal() {
            return global;
        }

        public static void recycleList(AccessibilityNodeInfo root, List<AccessibilityNodeInfo> list) {
            for (AccessibilityNodeInfo nodeInfo : list) {
                if (nodeInfo != root && nodeInfo != null) {
                    //// FIXME: 2017/5/1 Issue #180
                    nodeInfo.recycle();
                }
            }
        }
    }

    public static AccessibilityNodeInfoAllocator getNONE() {
        return Companion.getNONE();
    }

    public static AccessibilityNodeInfoAllocator getGlobal() {
        return Companion.getGlobal();
    }

    public static void recycleList(AccessibilityNodeInfo root, List<AccessibilityNodeInfo> list) {
        Companion.recycleList(root, list);
    }

}

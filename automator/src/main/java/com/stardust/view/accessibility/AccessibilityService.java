package com.stardust.view.accessibility;

import android.os.Build;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import com.stardust.event.EventDispatcher;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Created by Stardust on 2017/5/2.
 */


public class AccessibilityService extends android.accessibilityservice.AccessibilityService {

    public interface GestureListener {
        void onGesture(int gestureId);
    }

    private final OnKeyListener.Observer onKeyObserver = new OnKeyListener.Observer();

    private final KeyInterceptor.Observer keyInterrupterObserver = new KeyInterceptor.Observer();

    private final EventDispatcher<GestureListener> gestureEventDispatcher = new EventDispatcher<>();

    private ExecutorService mEventExecutor = null;

    private AccessibilityNodeInfo mFastRootInActiveWindow = null;

    private ExecutorService getEventExecutor() {
        if (mEventExecutor != null) {
            return mEventExecutor;
        }
        ExecutorService executor = Executors.newSingleThreadExecutor();
        mEventExecutor = executor;
        return executor;
    }

    public OnKeyListener.Observer getOnKeyObserver() {
        return onKeyObserver;
    }

    public KeyInterceptor.Observer getKeyInterrupterObserver() {
        return keyInterrupterObserver;
    }

    public EventDispatcher<GestureListener> getGestureEventDispatcher() {
        return gestureEventDispatcher;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        Companion.setInstance(this);
        // Log.v(TAG, "onAccessibilityEvent: $event");
        if (!Companion.containsAllEventTypes && !Companion.eventTypes.contains(event.getEventType()))
            return;
        int type = event.getEventType();
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || type == AccessibilityEvent.TYPE_VIEW_FOCUSED) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                mFastRootInActiveWindow = root;
            }
        }

        for (Map.Entry<Integer, AccessibilityDelegate> entry : Companion.mDelegates.entrySet()) {
            AccessibilityDelegate delegate = entry.getValue();
            Set<Integer> types = delegate.getEventTypes();
            if (types != null && !types.contains(event.getEventType()))
                continue;
            //long start = System.currentTimeMillis();
            if (delegate.onAccessibilityEvent(this, event))
                break;
            //Log.v(TAG, "millis: " + (System.currentTimeMillis() - start) + " delegate: " + entry.getValue().getClass().getName());
        }
    }


    @Override
    public void onInterrupt() {

    }

    @Override
    public boolean onKeyEvent(KeyEvent event) {
        getEventExecutor().execute(new Runnable() {
            @Override
            public void run() {
                Companion.getStickOnKeyObserver().onKeyEvent(event.getKeyCode(), event);
                onKeyObserver.onKeyEvent(event.getKeyCode(), event);
            }
        });
        return keyInterrupterObserver.onInterceptKeyEvent(event);
    }

    @Override
    public boolean onGesture(final int gestureId) {
        getEventExecutor().execute(new Runnable() {
            @Override
            public void run() {
                gestureEventDispatcher.dispatchEvent(new EventDispatcher.Event<GestureListener>() {
                    @Override
                    public void notify(GestureListener l) {
                        l.onGesture(gestureId);
                    }
                });
            }
        });
        return false;
    }

    @Override
    public AccessibilityNodeInfo getRootInActiveWindow() {
        try {
            return super.getRootInActiveWindow();
        } catch (Exception e) {
            return null;
        }

    }

    @Override
    public void onDestroy() {
        Log.v(Companion.TAG, "onDestroy: " + Companion.getInstance());
        Companion.setInstance(null);
        if (mEventExecutor != null) {
            mEventExecutor.shutdownNow();
        }
        super.onDestroy();
    }


    @Override
    public void onServiceConnected() {
        Log.v(Companion.TAG, "onServiceConnected: " + getServiceInfo().toString());
        Companion.setInstance(this);
        super.onServiceConnected();
        Companion.LOCK.lock();
        Companion.ENABLED.signalAll();
        Companion.LOCK.unlock();
        // FIXME: 2017/2/12 有时在无障碍中开启服务后这里不会调用服务也不会运行，安卓的BUG???
    }


    public AccessibilityNodeInfo fastRootInActiveWindow() {
        return mFastRootInActiveWindow;
    }

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private static final String TAG = "AccessibilityService";

        private static final TreeMap<Integer, AccessibilityDelegate> mDelegates = new TreeMap<>();

        private static final ReentrantLock LOCK = new ReentrantLock();

        private static final Condition ENABLED = LOCK.newCondition();

        private static AccessibilityService instance = null;

        private static final OnKeyListener.Observer stickOnKeyObserver = new OnKeyListener.Observer();

        private static boolean containsAllEventTypes = false;

        private static final HashSet<Integer> eventTypes = new HashSet<>();

        public static AccessibilityService getInstance() {
            return instance;
        }

        private static void setInstance(AccessibilityService service) {
            instance = service;
        }

        public static OnKeyListener.Observer getStickOnKeyObserver() {
            return stickOnKeyObserver;
        }

        public static void addDelegate(int uniquePriority, AccessibilityDelegate delegate) {
            mDelegates.put(uniquePriority, delegate);
            Set<Integer> set = delegate.getEventTypes();
            if (set == null) {
                containsAllEventTypes = true;
            } else {
                eventTypes.addAll(set);
            }
        }

        public static boolean disable() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                AccessibilityService service = instance;
                if (service != null) {
                    service.disableSelf();
                }
                return true;
            }
            return false;
        }

        public static boolean waitForEnabled(long timeOut) {
            if (instance != null)
                return true;
            LOCK.lock();
            try {
                if (instance != null)
                    return true;
                if (timeOut == -1L) {
                    ENABLED.await();
                    return true;
                }
                return ENABLED.await(timeOut, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                e.printStackTrace();
                return false;
            } finally {
                LOCK.unlock();
            }
        }
    }

    public static AccessibilityService getInstance() {
        return Companion.getInstance();
    }

    public static OnKeyListener.Observer getStickOnKeyObserver() {
        return Companion.getStickOnKeyObserver();
    }

    public static void addDelegate(int uniquePriority, AccessibilityDelegate delegate) {
        Companion.addDelegate(uniquePriority, delegate);
    }

    public static boolean disable() {
        return Companion.disable();
    }

    public static boolean waitForEnabled(long timeOut) {
        return Companion.waitForEnabled(timeOut);
    }

}

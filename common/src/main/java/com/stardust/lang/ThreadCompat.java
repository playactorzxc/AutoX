package com.stardust.lang;

/**
 * Created by Stardust on 2017/4/30.
 * <p>
 * 由 Kotlin {@code open class ThreadCompat : Thread} 转换而来。
 */
public class ThreadCompat extends Thread {

    public ThreadCompat() {
        super();
    }

    public ThreadCompat(Runnable target) {
        super(target);
    }

    public ThreadCompat(ThreadGroup group, Runnable target) {
        super(group, target);
    }

    public ThreadCompat(String name) {
        super(name);
    }

    public ThreadCompat(ThreadGroup group, String name) {
        super(group, name);
    }

    public ThreadCompat(Runnable target, String name) {
        super(target, name);
    }

    public ThreadCompat(ThreadGroup group, Runnable target, String name) {
        super(group, target, name);
    }

    public ThreadCompat(ThreadGroup group, Runnable target, String name, long stackSize) {
        super(group, target, name, stackSize);
    }
}

package org.autojs.autojs.timing.work;

import android.app.Application;

import org.autojs.autojs.timing.TimedTask;

/**
 * Created by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 * <p>
 * 由 Kotlin {@code interface WorkProvider} 转换而来。
 */
public interface WorkProvider {

    /**
     * 创建定时执行的任务
     *
     * @param timedTask 任务信息
     * @param timeWindow 延迟时间
     */
    void enqueueWork(TimedTask timedTask, long timeWindow);

    /**
     * 创建定期执行的任务
     *
     * @param delay 延迟启动时间
     */
    void enqueuePeriodicWork(int delay);

    /**
     * 取消定时任务
     *
     * @param timedTask
     */
    void cancel(Application context, TimedTask timedTask);

    void cancelAllWorks();

    boolean isCheckWorkFine();

    void checkTasks(Application context, boolean force);

    void scheduleTaskIfNeeded(Application context, TimedTask timedTask, boolean force);

    void scheduleTask(Application context, TimedTask timedTask, long millis, boolean force);
}

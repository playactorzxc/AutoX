package org.autojs.autojs.timing;

import android.annotation.SuppressLint;
import android.app.Application;
import android.text.TextUtils;

import io.reactivex.Flowable;
import io.reactivex.Observable;

import org.autojs.autojs.App;
import org.autojs.autojs.storage.database.IntentTaskDatabase;
import org.autojs.autojs.storage.database.ModelChange;
import org.autojs.autojs.storage.database.TimedTaskDatabase;
import org.autojs.autojs.tool.Observers;

import java.util.List;

/**
 * Created by Stardust on 2017/11/27.
 * <p>
 * 由 Kotlin {@code object TimedTaskManager} 转换而来。
 * <p>
 * 成员保持为<b>实例方法</b>，并保留 {@code public static final TimedTaskManager INSTANCE}，
 * 以便既有 Java 调用点 {@code TimedTaskManager.INSTANCE.xxx()} 零改动。
 */
public final class TimedTaskManager {

    public static final TimedTaskManager INSTANCE = new TimedTaskManager();

    private Application context = App.getApp();

    private final TimedTaskDatabase timedTaskDatabase = new TimedTaskDatabase(context);

    private final IntentTaskDatabase intentTaskDatabase = new IntentTaskDatabase(context);

    private TimedTaskManager() {
    }

    @SuppressLint("CheckResult")
    public void notifyTaskFinished(long id) {
        TimedTask task = getTimedTask(id);
        if (task.isDisposable()) {
            timedTaskDatabase.delete(task)
                    .subscribe(Observers.emptyConsumer(), obj -> obj.printStackTrace());
        } else {
            task.setScheduled(false);
            task.setExecuted(true);
            timedTaskDatabase.update(task)
                    .subscribe(Observers.emptyConsumer(), obj -> obj.printStackTrace());
        }
    }

    @SuppressLint("CheckResult")
    public void removeTask(TimedTask timedTask) {
        TimedTaskScheduler.getWorkProvider(context).cancel(context, timedTask);
        timedTaskDatabase.delete(timedTask)
                .subscribe(Observers.emptyConsumer(), obj -> obj.printStackTrace());
    }

    @SuppressLint("CheckResult")
    public void addTask(TimedTask timedTask) {
        timedTaskDatabase.insert(timedTask)
                .subscribe(id -> {
                    timedTask.setId(id);
                    TimedTaskScheduler.getWorkProvider(context).scheduleTaskIfNeeded(context, timedTask, false);
                }, obj -> obj.printStackTrace());
    }

    @SuppressLint("CheckResult")
    public void addTask(IntentTask intentTask) {
        intentTaskDatabase.insert(intentTask)
                .subscribe(i -> {
                    if (!TextUtils.isEmpty(intentTask.getAction())) {
                        App.getApp().getDynamicBroadcastReceivers()
                                .register(intentTask);
                    }
                }, obj -> obj.printStackTrace());
    }

    @SuppressLint("CheckResult")
    public void removeTask(IntentTask intentTask) {
        intentTaskDatabase.delete(intentTask)
                .subscribe(i -> {
                    if (!TextUtils.isEmpty(intentTask.getAction())) {
                        App.getApp().getDynamicBroadcastReceivers()
                                .unregister(intentTask.getAction());
                    }
                }, obj -> obj.printStackTrace());
    }

    public Flowable<TimedTask> getAllTasks() {
        return timedTaskDatabase.queryAllAsFlowable();
    }

    public Flowable<IntentTask> getIntentTaskOfAction(String action) {
        return intentTaskDatabase.query("action = ?", action);
    }

    public Observable<ModelChange<TimedTask>> getTimeTaskChanges() {
        return timedTaskDatabase.getModelChange();
    }

    @SuppressLint("CheckResult")
    public void notifyTaskScheduled(TimedTask timedTask) {
        timedTask.setScheduled(true);
        timedTaskDatabase.update(timedTask)
                .subscribe(Observers.emptyConsumer(), obj -> obj.printStackTrace());
    }

    public List<TimedTask> getAllTasksAsList() {
        return timedTaskDatabase.queryAll();
    }

    public TimedTask getTimedTask(long taskId) {
        return timedTaskDatabase.queryById(taskId);
    }

    @SuppressLint("CheckResult")
    public void updateTask(TimedTask task) {
        timedTaskDatabase.update(task)
                .subscribe(Observers.emptyConsumer(), obj -> obj.printStackTrace());
        TimedTaskScheduler.getWorkProvider(context).cancel(context, task);
        TimedTaskScheduler.getWorkProvider(context).scheduleTaskIfNeeded(context, task, false);
    }

    @SuppressLint("CheckResult")
    public void updateTaskWithoutReScheduling(TimedTask task) {
        timedTaskDatabase.update(task)
                .subscribe(Observers.emptyConsumer(), obj -> obj.printStackTrace());
    }

    @SuppressLint("CheckResult")
    public void updateTask(IntentTask task) {
        intentTaskDatabase.update(task)
                .subscribe(i -> {
                    if (i > 0 && !TextUtils.isEmpty(task.getAction())) {
                        App.getApp().getDynamicBroadcastReceivers()
                                .register(task);
                    }
                }, obj -> obj.printStackTrace());
    }

    public long countTasks() {
        return timedTaskDatabase.count();
    }

    public List<IntentTask> getAllIntentTasksAsList() {
        return intentTaskDatabase.queryAll();
    }

    public Observable<ModelChange<IntentTask>> getIntentTaskChanges() {
        return intentTaskDatabase.getModelChange();
    }

    public IntentTask getIntentTask(long intentTaskId) {
        return intentTaskDatabase.queryById(intentTaskId);
    }

    public Flowable<IntentTask> getAllIntentTasks() {
        return intentTaskDatabase.queryAllAsFlowable();
    }

}

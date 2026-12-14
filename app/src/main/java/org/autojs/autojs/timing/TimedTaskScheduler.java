package org.autojs.autojs.timing;

import android.annotation.SuppressLint;
import android.app.Application;
import android.util.Log;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;

import org.autojs.autojs.App;
import org.autojs.autojs.Pref;
import org.autojs.autojs.autojs.AutoJs;
import org.autojs.autojs.external.ScriptIntents;
import org.autojs.autojs.timing.work.AlarmManagerProvider;
import org.autojs.autojs.timing.work.AndroidJobProvider;
import org.autojs.autojs.timing.work.WorkManagerProvider;
import org.autojs.autojs.timing.work.WorkProvider;

import java.util.concurrent.TimeUnit;

/**
 * Created by Stardust on 2017/11/27.
 * Improvedd by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 * <p>
 * 由 Kotlin {@code abstract class TimedTaskScheduler : WorkProvider} 转换而来。
 * <p>
 * Kotlin {@code companion object} 转换为嵌套的 {@link Companion}（成员为 static），
 * 并在外层类提供同名静态转发方法；同时保留 {@code public static final TimedTaskScheduler Companion} 字段。
 * <p>
 * <b>行为等价性说明</b>：原 Kotlin 中 {@code companion.runTask(...)} 是静态方法，
 * 子类 {@code AlarmManagerProvider.runTask(...)} 是另一个互不相关的实例方法。
 * 转成 Java 后静态方法会与实例方法在"同签名"时冲突，因此这里把基类实现保留为
 * <b>protected 实例方法</b> {@link #runTask(Application, TimedTask)}（供子类继承/覆写），
 * 并把真正的实现放在私有的 {@link #runTaskImpl(Application, TimedTask)} 中，
 * 由 {@link #scheduleTaskIfNeeded} 直接调用，从而保持 Kotlin 中"在声明处静态绑定"的语义。
 */
public abstract class TimedTaskScheduler implements WorkProvider {

    public static final String LOG_TAG = "TimedTaskScheduler";

    private static final long SCHEDULE_TASK_MIN_TIME = TimeUnit.DAYS.toMillis(2);

    protected static final String JOB_TAG_CHECK_TASKS = "checkTasks";

    @SuppressLint("CheckResult")
    @Override
    public void checkTasks(Application context, boolean force) {
        autoJsLog("check tasks: force = " + force);
        TimedTaskManager.INSTANCE.getAllTasks()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(timedTask -> scheduleTaskIfNeeded(context, timedTask, force));
    }

    @Override
    public void scheduleTaskIfNeeded(Application context, TimedTask timedTask, boolean force) {
        long millis = timedTask.getNextTime();
        if (millis <= System.currentTimeMillis()) {
            autoJsLog("task out date, just run it: " + timedTask);
            runTaskImpl(context, timedTask);
            return;
        }
        if ((!force && timedTask.isScheduled()) || millis - System.currentTimeMillis() > SCHEDULE_TASK_MIN_TIME) {
            return;
        }
        scheduleTask(context, timedTask, millis, force);
        TimedTaskManager.INSTANCE.notifyTaskScheduled(timedTask);
    }

    /**
     * only available in WorkManagerProvider and AndroidJobProvider
     *
     * @param context
     * @param timedTask
     * @param millis
     * @param force
     */
    @Override
    public synchronized void scheduleTask(Application context, TimedTask timedTask, long millis, boolean force) {
        if (!force && timedTask.isScheduled()) {
            return;
        }
        long timeWindow = millis - System.currentTimeMillis();
        timedTask.setScheduled(true);
        TimedTaskManager.INSTANCE.updateTaskWithoutReScheduling(timedTask);
        autoJsLog("schedule task: task = " + timedTask + ", millis = " + millis + ", timeWindow = " + timeWindow);
        getWorkProvider(context).enqueueWork(timedTask, timeWindow);
    }

    public void autoJsLog(String content) {
        AutoJs.getInstance().debugInfo(content);
    }

    /**
     * 原 Kotlin {@code companion object} 中 {@code protected fun runTask(...)} 的等价实现。
     * <p>
     * 该实例方法可被子类覆写（{@link AlarmManagerProvider} 即覆写了它），
     * 但基类内部一律调用 {@link #runTaskImpl(Application, TimedTask)}，以保持 Kotlin 的静态绑定语义。
     */
    protected void runTask(Application context, TimedTask task) {
        runTaskImpl(context, task);
    }

    /**
     * 原 Kotlin {@code TimedTaskScheduler.Companion.runTask(...)} 的真实实现。
     */
    private static void runTaskImpl(Application context, TimedTask task) {
        TimedTaskScheduler.Companion.autoJsLog("run task: task = " + task);
        android.content.Intent intent = task.createIntent();
        ScriptIntents.handleIntent(context, intent);
        TimedTaskManager.INSTANCE.notifyTaskFinished(task.getId());
        // 如果队列中有任务正在等待，直接取消
        getWorkProvider(context).cancel(context, task);
    }

    /**
     * 原 Kotlin {@code companion object}。
     */
    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static void init(Application context) {
            createCheckWorker(context, 20);
            getWorkProvider(context).checkTasks(context, true);
        }

        private static void createCheckWorker(Application context, int delay) {
            autoJsLog("创建定期检测任务");
            getWorkProvider(context).enqueuePeriodicWork(delay);
        }

        public static void runTask(Application context, TimedTask task) {
            runTaskImpl(context, task);
        }

        public static synchronized void ensureCheckTaskWorks(Application context) {
            try {
                boolean workFine = getWorkProvider(context).isCheckWorkFine();
                // 校验是否有超时未执行的
                long currentMillis = System.currentTimeMillis();
                boolean anyLost = TimedTaskManager.INSTANCE.getAllTasks().any(task -> {
                    if (task.getNextTime() < currentMillis) {
                        autoJsLog("task timeout: " + task + " nextTime:" + task.getNextTime() + " current millis:" + currentMillis);
                        return true;
                    } else {
                        return false;
                    }
                }).blockingGet();
                if (!workFine || anyLost) {
                    autoJsLog("ensureCheckTaskWorks: " + (workFine ? "PeriodicWork works fine, but missed some work" : "PeriodicWork died"));
                    createCheckWorker(context, 0);
                    getWorkProvider(context).checkTasks(context, true);
                }
            } catch (Exception e) {
                Log.e(LOG_TAG, "获取定时校验任务失败");
            }
        }

        public static WorkProvider getWorkProvider(Application context) {
            switch (Pref.getTaskManager()) {
                case 0:
                    Log.d(LOG_TAG, "The currently enabled scheduled task method is Work Manager");
                    return WorkManagerProvider.INSTANCE;
                case 1:
                    Log.d(LOG_TAG, "The currently enabled scheduled task method is Android Job");
                    return AndroidJobProvider.INSTANCE;
                default:
                    Log.d(LOG_TAG, "The currently enabled scheduled task mode is Alarm Manager");
                    return AlarmManagerProvider.INSTANCE;
            }
        }

        public static WorkProvider getWorkProvider() {
            return getWorkProvider(App.getApp());
        }

        private static void autoJsLog(String content) {
            Log.d(LOG_TAG, content);
            AutoJs.getInstance().debugInfo(content);
        }
    }

    public static final Companion Companion = new Companion();

    /**
     * 静态转发方法，等价于原 Kotlin 的 {@code TimedTaskScheduler.init(...)}。
     */
    public static void init(Application context) {
        TimedTaskScheduler.Companion.init(context);
    }

    /**
     * 静态转发方法，等价于原 Kotlin 的 {@code TimedTaskScheduler.ensureCheckTaskWorks(...)}。
     */
    public static void ensureCheckTaskWorks(Application context) {
        TimedTaskScheduler.Companion.ensureCheckTaskWorks(context);
    }

    /**
     * 静态转发方法，等价于原 Kotlin 的 {@code TimedTaskScheduler.getWorkProvider(context)}。
     */
    public static WorkProvider getWorkProvider(Application context) {
        return TimedTaskScheduler.Companion.getWorkProvider(context);
    }

    /**
     * 静态转发方法，等价于原 Kotlin 中 {@code getWorkProvider()} 的默认参数 {@code context = App.app}。
     */
    public static WorkProvider getWorkProvider() {
        return TimedTaskScheduler.Companion.getWorkProvider();
    }

}

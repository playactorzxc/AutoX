package org.autojs.autojs.timing.work;

import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.util.Log;

import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.autojs.autojs.App;
import org.autojs.autojs.autojs.AutoJs;
import org.autojs.autojs.timing.TimedTask;
import org.autojs.autojs.timing.TimedTaskManager;
import org.autojs.autojs.timing.TimedTaskScheduler;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Created by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 * <p>
 * 由 Kotlin {@code object WorkManagerProvider : TimedTaskScheduler()} 转换而来。
 */
public final class WorkManagerProvider extends TimedTaskScheduler {

    public static final WorkManagerProvider INSTANCE = new WorkManagerProvider();

    private Application context = App.getApp();

    private WorkManagerProvider() {
    }

    @Override
    public void enqueueWork(TimedTask timedTask, long timeWindow) {
        autoJsLog("enqueue task:" + timedTask);
        WorkManager.getInstance(context).enqueueUniqueWork(
                timedTask.getId() + "",
                ExistingWorkPolicy.KEEP,
                new OneTimeWorkRequest.Builder(TimedTaskWorker.class)
                        .addTag(timedTask.getId() + "")
                        .setInputData(new Data.Builder().putLong("taskId", timedTask.getId()).build())
                        .setInitialDelay(timeWindow, TimeUnit.MILLISECONDS)
                        .build()
        );
    }

    @Override
    public void enqueuePeriodicWork(int delay) {
        autoJsLog("enqueueUniquePeriodicWork");
        PeriodicWorkRequest.Builder builder = new PeriodicWorkRequest.Builder(CheckTaskWorker.class, 20, TimeUnit.MINUTES);
        if (delay > 0) {
            builder.setInitialDelay(delay, TimeUnit.MINUTES);
        }
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                JOB_TAG_CHECK_TASKS,
                ExistingPeriodicWorkPolicy.REPLACE,
                builder.build()
        );
    }

    @Override
    public void cancel(Application context, TimedTask timedTask) {
        WorkManager.getInstance(context).cancelAllWorkByTag(timedTask.getId() + "").getResult();
        autoJsLog("cancel task: task = " + timedTask);
    }

    @SuppressLint("CheckResult")
    @Override
    public void cancelAllWorks() {
        autoJsLog("cancel all tasks");
        WorkManager.getInstance(context).cancelAllWork().getResult();
        TimedTaskManager.INSTANCE.getAllTasks()
                .filter(timedTask -> timedTask.isScheduled())
                .forEach(timedTask -> {
                    timedTask.setScheduled(false);
                    timedTask.setExecuted(false);
                    TimedTaskManager.INSTANCE.updateTaskWithoutReScheduling(timedTask);
                });
    }

    @Override
    public boolean isCheckWorkFine() {
        boolean workFine = false;
        List<WorkInfo> workInfoList = null;
        try {
            workInfoList = WorkManager.getInstance(context).getWorkInfosForUniqueWork(
                    JOB_TAG_CHECK_TASKS
            ).get();
        } catch (Exception e) {
            Log.d(TimedTaskScheduler.LOG_TAG, "获取校验线程失败");
        }
        if (workInfoList != null && !workInfoList.isEmpty()) {
            for (WorkInfo workInfo : workInfoList) {
                if (workInfo.getState() == WorkInfo.State.ENQUEUED) {
                    workFine = true;
                    break;
                }
            }
        }
        return workFine;
    }

    @Override
    public void autoJsLog(String content) {
        // 原 Kotlin 中 WorkManagerProvider 未声明自己的 LOG_TAG，
        // 这里沿用继承自 TimedTaskScheduler.Companion 的 LOG_TAG（"TimedTaskScheduler"）。
        Log.d(TimedTaskScheduler.LOG_TAG, content);
        super.autoJsLog(content);
    }

    public static class TimedTaskWorker extends Worker {

        private static final String DONE_TIME = "DONE_TIME";

        public TimedTaskWorker(Context context, WorkerParameters workerParams) {
            super(context, workerParams);
        }

        @Override
        public Result doWork() {
            if (isStopped()) {
                return Result.success();
            }
            long id = getInputData().getLong("taskId", -1);
            if (id > -1) {
                TimedTask task = TimedTaskManager.INSTANCE.getTimedTask(id);
                WorkManagerProvider.INSTANCE.autoJsLog("onRunJob: id = " + id + ", task = " + task + ", currentMillis=" + System.currentTimeMillis());
                // 原 Kotlin 中构造参数 context: Context 在成员函数内不可见，
                // 这里实际使用的是外层 object 的 context: Application。
                WorkManagerProvider.INSTANCE.runTask(WorkManagerProvider.INSTANCE.context, task);
                return Result.success(
                        new Data.Builder()
                                .putString(
                                        DONE_TIME,
                                        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(
                                                new Date()
                                        )
                                )
                                .build()
                );
            }
            return Result.failure();
        }

        /**
         * 原 Kotlin {@code companion object}。
         */
        public static final class Companion {

            private static final String DONE_TIME = "DONE_TIME";

            private Companion() {
            }
        }

        public static final Companion Companion = new Companion();
    }

    public static class CheckTaskWorker extends Worker {

        public CheckTaskWorker(Context context, WorkerParameters workerParams) {
            super(context, workerParams);
        }

        @Override
        public Result doWork() {
            if (isStopped()) {
                return Result.success();
            }
            Log.d(TimedTaskScheduler.LOG_TAG, "定期检测任务运行中");
            AutoJs.getInstance().debugInfo("定期检测任务运行中");
            // 原 Kotlin 中构造参数 context: Context 在成员函数内不可见，
            // 这里实际使用的是外层 object 的 context: Application。
            TimedTaskScheduler.getWorkProvider(WorkManagerProvider.INSTANCE.context)
                    .checkTasks(WorkManagerProvider.INSTANCE.context, false);
            return Result.success();
        }
    }

}

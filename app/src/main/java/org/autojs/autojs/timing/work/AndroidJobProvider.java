package org.autojs.autojs.timing.work;

import android.annotation.SuppressLint;
import android.app.Application;
import android.util.Log;

import com.evernote.android.job.Job;
import com.evernote.android.job.JobManager;
import com.evernote.android.job.JobRequest;

import org.autojs.autojs.App;
import org.autojs.autojs.timing.TimedTask;
import org.autojs.autojs.timing.TimedTaskManager;
import org.autojs.autojs.timing.TimedTaskScheduler;

import java.util.concurrent.TimeUnit;

/**
 * Created by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 * <p>
 * 由 Kotlin {@code object AndroidJobProvider : TimedTaskScheduler()} 转换而来。
 */
public final class AndroidJobProvider extends TimedTaskScheduler {

    public static final AndroidJobProvider INSTANCE = new AndroidJobProvider();

    private static final String LOG_TAG = "AndroidJobProvider";

    private Application context = App.getApp();

    private AndroidJobProvider() {
        JobManager.create(context).addJobCreator(tag -> {
            if (tag.equals(JOB_TAG_CHECK_TASKS)) {
                return new CheckTasksJob(context);
            } else {
                return new TimedTaskJob(context);
            }
        });
    }

    @Override
    public void enqueueWork(TimedTask timedTask, long timeWindow) {
        new JobRequest.Builder(timedTask.getId() + "")
                .setExact(timeWindow)
                .build()
                .schedule();
    }

    @Override
    public void enqueuePeriodicWork(int delay) {
        new JobRequest.Builder(JOB_TAG_CHECK_TASKS)
                .setPeriodic(TimeUnit.MINUTES.toMillis(20))
                .build()
                .scheduleAsync();
    }

    @Override
    public void cancel(Application context, TimedTask timedTask) {
        int cancelCount = JobManager.instance().cancelAllForTag(timedTask.getId() + "");
        Log.d(LOG_TAG, "cancel task: task = " + timedTask + ", cancel = " + cancelCount);
    }

    @SuppressLint("CheckResult")
    @Override
    public void cancelAllWorks() {
        JobManager.instance().cancelAll();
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
        java.util.Set<Job> jobSet = JobManager.instance().getAllJobsForTag(JOB_TAG_CHECK_TASKS);
        if (jobSet.isEmpty()) {
            return false;
        }
        boolean workFine = false;
        for (Job job : jobSet) {
            if (!job.isFinished()) {
                workFine = true;
                break;
            }
        }
        return workFine;
    }

    private static class TimedTaskJob extends Job {

        private final Application context;

        TimedTaskJob(Application context) {
            this.context = context;
        }

        @Override
        public Result onRunJob(Params params) {
            long id = Long.parseLong(params.getTag());
            TimedTask task = TimedTaskManager.INSTANCE.getTimedTask(id);
            Log.d(LOG_TAG, "onRunJob: id = " + id + ", task = " + task);
            AndroidJobProvider.INSTANCE.runTask(context, task);
            return Result.SUCCESS;
        }
    }

    private static class CheckTasksJob extends Job {

        private final Application context;

        CheckTasksJob(Application context) {
            this.context = context;
        }

        @Override
        public Result onRunJob(Params params) {
            getWorkProvider(context).checkTasks(context, false);
            return Result.SUCCESS;
        }
    }

}

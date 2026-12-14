package org.autojs.autojs.timing.work;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.AlarmManager.AlarmClockInfo;
import android.app.Application;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

import org.autojs.autojs.App;
import org.autojs.autojs.external.ScriptIntents;
import org.autojs.autojs.timing.TimedTask;
import org.autojs.autojs.timing.TimedTaskManager;
import org.autojs.autojs.timing.TimedTaskScheduler;
import org.autojs.autoxjs.BuildConfig;

import java.util.concurrent.TimeUnit;

/**
 * Created by TonyJiangWJ(https://github.com/TonyJiangWJ).
 * From [TonyJiangWJ/Auto.js](https://github.com/TonyJiangWJ/Auto.js)
 * <p>
 * 由 Kotlin {@code object AlarmManagerProvider : TimedTaskScheduler()} 转换而来。
 * <p>
 * <b>注意</b>：嵌套类 {@link AlarmManagerBroadcastReceiver} 在 AndroidManifest.xml 中注册为
 * {@code org.autojs.autojs.timing.work.AlarmManagerProvider$AlarmManagerBroadcastReceiver}，
 * 二进制名不可更改，故此处必须是 {@code public static class}。
 */
public final class AlarmManagerProvider extends TimedTaskScheduler {

    public static final AlarmManagerProvider INSTANCE = new AlarmManagerProvider();

    private static final String ACTION_CHECK_TASK = "org.autojs.autojs.action.check_task";

    private static final String LOG_TAG = "AlarmManagerProvider";

    private static final int REQUEST_CODE_CHECK_TASK_REPEATEDLY = 4000;

    private static final long INTERVAL = TimeUnit.MINUTES.toMillis(15);

    private static final long MIN_INTERVAL_GAP = TimeUnit.MINUTES.toMillis(5);

    private static final long SCHEDULE_TASK_MIN_TIME = TimeUnit.DAYS.toMillis(2);

    private PendingIntent sCheckTasksPendingIntent = null;

    private Application context = App.getApp();

    private AlarmManagerProvider() {
    }

    /**
     * 原 Kotlin {@code internal class AlarmManagerBroadcastReceiver : BroadcastReceiver()}。
     */
    public static class AlarmManagerBroadcastReceiver extends BroadcastReceiver {

        @Override
        public void onReceive(Context context, Intent intent) {
            AlarmManagerProvider.INSTANCE.autoJsLog("onReceiveRtcWakeUp");
            AlarmManagerProvider.INSTANCE.checkTasks(AlarmManagerProvider.INSTANCE.context, false);
            AlarmManagerProvider.INSTANCE.setupNextRtcWakeup(context, System.currentTimeMillis() + INTERVAL);
        }
    }

    @Override
    public void enqueueWork(TimedTask timedTask, long timeWindow) {
        autoJsLog("enqueue task:" + timedTask);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent op = timedTask.createPendingIntent(context);
        setExactCompat(alarmManager, op, System.currentTimeMillis() + timeWindow);
    }

    @Override
    public void enqueuePeriodicWork(int delay) {
        autoJsLog("checkTasksRepeatedlyIfNeeded");
        checkTasksRepeatedlyIfNeeded(context);
    }

    @Override
    public void cancel(Application context, TimedTask timedTask) {
        autoJsLog("cancel task:" + timedTask);
        AlarmManager alarmManager = getAlarmManager(context);
        alarmManager.cancel(timedTask.createPendingIntent(context));
    }

    @SuppressLint("CheckResult")
    @Override
    public void cancelAllWorks() {
        autoJsLog("cancel all tasks");
        stopRtcRepeating(context);
        TimedTaskManager.INSTANCE.getAllTasks()
                .filter(timedTask -> timedTask.isScheduled())
                .forEach(timedTask -> {
                    cancel(context, timedTask);
                    timedTask.setScheduled(false);
                    timedTask.setExecuted(false);
                    TimedTaskManager.INSTANCE.updateTaskWithoutReScheduling(timedTask);
                });
    }

    @Override
    public boolean isCheckWorkFine() {
        return true;
    }

    @Override
    public void runTask(Application context, TimedTask task) {
        Log.d(LOG_TAG, "run task: task = " + task);
        Intent intent = task.createIntent();
        ScriptIntents.handleIntent(context, intent);
        TimedTaskManager.INSTANCE.notifyTaskFinished(task.getId());
        // 如果队列中有任务正在等待，直接取消
        cancel(context, task);
    }

    private void setExactCompat(AlarmManager alarmManager, PendingIntent op, long millis) {
        long targetMillis = millis;
        int type = AlarmManager.RTC_WAKEUP;
        long gapMillis = targetMillis - System.currentTimeMillis();
        if (gapMillis <= MIN_INTERVAL_GAP) {
            long oldMillis = targetMillis;
            // 目标时间修改为真实时间
            // elapsedRealtime() and elapsedRealtimeNanos() 返回系统启动到现在的时间，
            // 包含设备深度休眠的时间。该时钟被保证是单调的，即使CPU在省电模式下，该时间也会继续计时。
            // 该时钟可以被使用在当测量时间间隔可能跨越系统睡眠的时间段。
            targetMillis = SystemClock.elapsedRealtime() + gapMillis;
            type = AlarmManager.ELAPSED_REALTIME_WAKEUP;
            autoJsLog("less then 5 minutes, millis changed from " + oldMillis + " to " + targetMillis);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(type, targetMillis, op);
        } else {
            alarmManager.setAlarmClock(new AlarmClockInfo(targetMillis, null), op);
        }
    }

    private void checkTasksRepeatedlyIfNeeded(Context context) {
        autoJsLog("checkTasksRepeatedlyIfNeeded count:" + TimedTaskManager.INSTANCE.countTasks());
        if (TimedTaskManager.INSTANCE.countTasks() > 0) {
            // 设置周期性时间6分钟
            setupNextRtcWakeup(context, System.currentTimeMillis() + INTERVAL);
        }
    }

    private void setupNextRtcWakeup(Context context, long millis) {
        autoJsLog("setupNextRtcWakeup: at " + millis);
        if (millis <= 0) {
            throw new IllegalArgumentException("millis <= 0: " + millis);
        }
        AlarmManager alarmManager = getAlarmManager(context);
        setExactCompat(alarmManager, createTaskCheckPendingIntent(context), millis);
    }

    private void stopRtcRepeating(Context context) {
        autoJsLog("stopRtcRepeating");
        AlarmManager alarmManager = getAlarmManager(context);
        alarmManager.cancel(createTaskCheckPendingIntent(context));
    }

    private AlarmManager getAlarmManager(Context context) {
        return (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    private PendingIntent createTaskCheckPendingIntent(Context context) {
        if (sCheckTasksPendingIntent == null) {
            int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
            sCheckTasksPendingIntent = PendingIntent.getBroadcast(
                    context, REQUEST_CODE_CHECK_TASK_REPEATEDLY,
                    new Intent(ACTION_CHECK_TASK)
                            .setComponent(
                                    new ComponentName(
                                            BuildConfig.APPLICATION_ID,
                                            "org.autojs.autojs.timing.work.AlarmManagerProvider"
                                    )
                            ),
                    flags
            );
        }
        return sCheckTasksPendingIntent;
    }

    @Override
    public void autoJsLog(String content) {
        Log.d(LOG_TAG, content);
        super.autoJsLog(content);
    }

}

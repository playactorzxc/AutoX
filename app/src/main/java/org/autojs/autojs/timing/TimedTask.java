package org.autojs.autojs.timing;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.stardust.autojs.execution.ExecutionConfig;

import org.autojs.autojs.external.ScriptIntents;
import org.autojs.autojs.storage.database.BaseModel;
import org.autojs.autoxjs.BuildConfig;
import org.joda.time.DateTime;
import org.joda.time.DateTimeConstants;
import org.joda.time.LocalDateTime;
import org.joda.time.LocalTime;

import java.util.concurrent.TimeUnit;

/**
 * 由 Kotlin {@code class TimedTask : BaseModel} 转换而来。
 * <p>
 * Kotlin {@code companion object} 中带 {@code @JvmStatic} 的成员保持为外层类的静态方法；
 * {@code const val} 保持为外层类的 {@code public static final} 字段。
 */
public class TimedTask extends BaseModel {

    public static final String TABLE = "TimedTask";

    private static final int FLAG_DISPOSABLE = 0;

    public static final int FLAG_SUNDAY = 0x1;

    public static final int FLAG_MONDAY = 0x2;

    public static final int FLAG_TUESDAY = 0x4;

    public static final int FLAG_WEDNESDAY = 0x8;

    public static final int FLAG_THURSDAY = 0x10;

    public static final int FLAG_FRIDAY = 0x20;

    public static final int FLAG_SATURDAY = 0x40;

    private static final int FLAG_EVERYDAY = 0x7F;

    private static final int REQUEST_CODE = 2000;

    private long timeFlag = 0;

    private boolean isScheduled = false;

    private long delay = 0;

    private long interval = 0;

    private int loopTimes = 1;

    private long millis = 0;

    /**
     * 目标执行时间
     */
    private long targetExecuteMillis = 0;

    /**
     * 已执行过
     */
    private boolean executed = false;

    private String scriptPath = null;

    public TimedTask() {
    }

    public TimedTask(long millis, long timeFlag, String scriptPath, ExecutionConfig config) {
        this.millis = millis;
        this.timeFlag = timeFlag;
        this.scriptPath = scriptPath;
        delay = config.getDelay();
        loopTimes = config.getLoopTimes();
        interval = config.getInterval();
        executed = false;
        targetExecuteMillis = 0;
        // 重新计算目标执行时间点
        getNextTime();
    }

    public long getTimeFlag() {
        return timeFlag;
    }

    public void setTimeFlag(long timeFlag) {
        this.timeFlag = timeFlag;
    }

    public boolean isScheduled() {
        return isScheduled;
    }

    public void setScheduled(boolean scheduled) {
        isScheduled = scheduled;
    }

    public long getDelay() {
        return delay;
    }

    public void setDelay(long delay) {
        this.delay = delay;
    }

    public long getInterval() {
        return interval;
    }

    public void setInterval(long interval) {
        this.interval = interval;
    }

    public int getLoopTimes() {
        return loopTimes;
    }

    public void setLoopTimes(int loopTimes) {
        this.loopTimes = loopTimes;
    }

    public long getMillis() {
        return millis;
    }

    public void setMillis(long millis) {
        this.millis = millis;
    }

    public long getTargetExecuteMillis() {
        return targetExecuteMillis;
    }

    public void setTargetExecuteMillis(long targetExecuteMillis) {
        this.targetExecuteMillis = targetExecuteMillis;
    }

    public boolean getExecuted() {
        return executed;
    }

    public void setExecuted(boolean executed) {
        this.executed = executed;
    }

    public String getScriptPath() {
        return scriptPath;
    }

    public void setScriptPath(String scriptPath) {
        this.scriptPath = scriptPath;
    }

    public boolean isDisposable() {
        return timeFlag == (long) FLAG_DISPOSABLE;
    }

    // 更新目标执行时间，并标记为未执行
    public long getNextTime() {
        if (isDisposable()) {
            targetExecuteMillis = millis;
            return millis;
        }
        if (targetExecuteMillis < 10 || (targetExecuteMillis < System.currentTimeMillis() && executed)) {
            // 更新目标执行时间，并标记为未执行
            executed = false;
            targetExecuteMillis = isDaily() ? getNextTimeOfDailyTask() : getNextTimeOfWeeklyTask();
        }
        return targetExecuteMillis;
    }

    private long getNextTimeOfDailyTask() {
        LocalTime time = LocalTime.fromMillisOfDay(millis);
        long nextTimeMillis = time.toDateTimeToday().getMillis();
        return System.currentTimeMillis() > nextTimeMillis
                ? nextTimeMillis + TimeUnit.DAYS.toMillis(1)
                : nextTimeMillis;
    }

    private long getNextTimeOfWeeklyTask() {
        int dayOfWeek = DateTime.now().getDayOfWeek();
        long nextTimeMillis = LocalTime.fromMillisOfDay(millis).toDateTimeToday().getMillis();
        for (int i = 0; i <= 7; i++) {
            if ((getDayOfWeekTimeFlag(dayOfWeek) & timeFlag) != 0L) {
                if (System.currentTimeMillis() <= nextTimeMillis) {
                    return nextTimeMillis;
                }
            }
            dayOfWeek++;
            nextTimeMillis += TimeUnit.DAYS.toMillis(1);
        }
        throw new IllegalStateException("Should not happen! timeFlag = " + timeFlag + ", dayOfWeek = " + DateTime.now().getDayOfWeek());
    }

    public boolean isDaily() {
        return timeFlag == (long) FLAG_EVERYDAY;
    }

    public Intent createIntent() {
        return new Intent(TaskReceiver.ACTION_TASK)
                .setComponent(
                        new ComponentName(
                                BuildConfig.APPLICATION_ID,
                                TaskReceiver.class.getName()
                        )
                )
                .putExtra(TaskReceiver.EXTRA_TASK_ID, getId())
                .putExtra(ScriptIntents.EXTRA_KEY_PATH, scriptPath)
                .putExtra(ScriptIntents.EXTRA_KEY_DELAY, delay)
                .putExtra(ScriptIntents.EXTRA_KEY_LOOP_TIMES, loopTimes)
                .putExtra(ScriptIntents.EXTRA_KEY_LOOP_INTERVAL, interval)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    public PendingIntent createPendingIntent(Context context) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags = flags | PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(
                context, (int) ((REQUEST_CODE + 1 + getId()) % 65535),
                createIntent(), flags
        );
    }

    @Override
    public String toString() {
        return "TimedTask{" +
                "mId=" + getId() +
                ", mTimeFlag=" + timeFlag +
                ", mScheduled=" + isScheduled +
                ", mDelay=" + delay +
                ", mInterval=" + interval +
                ", mLoopTimes=" + loopTimes +
                ", mMillis=" + millis +
                ", targetExecuteMillis=" + targetExecuteMillis +
                ", executed=" + executed +
                ", mScriptPath='" + scriptPath + '\'' +
                '}';
    }

    public boolean hasDayOfWeek(int dayOfWeek) {
        return (timeFlag & getDayOfWeekTimeFlag(dayOfWeek)) != 0L;
    }

    public static long getDayOfWeekTimeFlag(int dayOfWeek) {
        dayOfWeek = (dayOfWeek - 1) % 7 + 1;
        switch (dayOfWeek) {
            case DateTimeConstants.SUNDAY:
                return FLAG_SUNDAY;
            case DateTimeConstants.MONDAY:
                return FLAG_MONDAY;
            case DateTimeConstants.SATURDAY:
                return FLAG_SATURDAY;
            case DateTimeConstants.WEDNESDAY:
                return FLAG_WEDNESDAY;
            case DateTimeConstants.TUESDAY:
                return FLAG_TUESDAY;
            case DateTimeConstants.THURSDAY:
                return FLAG_THURSDAY;
            case DateTimeConstants.FRIDAY:
                return FLAG_FRIDAY;
        }
        throw new IllegalArgumentException("dayOfWeek = " + dayOfWeek);
    }

    public static TimedTask dailyTask(LocalTime time, String scriptPath, ExecutionConfig config) {
        return new TimedTask(
                time.getMillisOfDay(), FLAG_EVERYDAY, scriptPath, config
        );
    }

    public static TimedTask disposableTask(
            LocalDateTime dateTime,
            String scriptPath,
            ExecutionConfig config
    ) {
        return new TimedTask(
                dateTime.toDateTime().getMillis(),
                FLAG_DISPOSABLE,
                scriptPath,
                config
        );
    }

    public static TimedTask weeklyTask(
            LocalTime time,
            long timeFlag,
            String scriptPath,
            ExecutionConfig config
    ) {
        return new TimedTask(time.getMillisOfDay(), timeFlag, scriptPath, config);
    }

    /**
     * 原 Kotlin {@code companion object}。
     */
    public static final class Companion {

        public static final String TABLE = "TimedTask";

        private static final int FLAG_DISPOSABLE = 0;

        public static final int FLAG_SUNDAY = 0x1;

        public static final int FLAG_MONDAY = 0x2;

        public static final int FLAG_TUESDAY = 0x4;

        public static final int FLAG_WEDNESDAY = 0x8;

        public static final int FLAG_THURSDAY = 0x10;

        public static final int FLAG_FRIDAY = 0x20;

        public static final int FLAG_SATURDAY = 0x40;

        private static final int FLAG_EVERYDAY = 0x7F;

        private static final int REQUEST_CODE = 2000;

        private Companion() {
        }

        public static long getDayOfWeekTimeFlag(int dayOfWeek) {
            return TimedTask.getDayOfWeekTimeFlag(dayOfWeek);
        }

        public static TimedTask dailyTask(LocalTime time, String scriptPath, ExecutionConfig config) {
            return TimedTask.dailyTask(time, scriptPath, config);
        }

        public static TimedTask disposableTask(LocalDateTime dateTime, String scriptPath, ExecutionConfig config) {
            return TimedTask.disposableTask(dateTime, scriptPath, config);
        }

        public static TimedTask weeklyTask(LocalTime time, long timeFlag, String scriptPath, ExecutionConfig config) {
            return TimedTask.weeklyTask(time, timeFlag, scriptPath, config);
        }
    }

    public static final Companion Companion = new Companion();

}

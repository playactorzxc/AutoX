package org.autojs.autojs.autojs.api.timing;

import com.stardust.autojs.execution.ExecutionConfig;

import org.autojs.autojs.timing.TimedTask;
import org.autojs.autojs.timing.TimedTaskManager;

import org.joda.time.LocalDateTime;
import org.joda.time.LocalTime;

public final class TimedTasks {

    public static final TimedTasks INSTANCE = new TimedTasks();

    private TimedTasks() {
    }

    public void daily(String path, int hour, int minute) {
        TimedTaskManager.INSTANCE.addTask(
                TimedTask.dailyTask(
                        new LocalTime(hour, minute),
                        path,
                        new ExecutionConfig()
                )
        );
    }

    public void disposable(String path, long millis) {
        TimedTaskManager.INSTANCE.addTask(
                TimedTask.disposableTask(
                        new LocalDateTime(millis),
                        path,
                        new ExecutionConfig()
                )
        );
    }

    public void weekly(String path, long millis, long timeFlag) {
        TimedTaskManager.INSTANCE.addTask(
                TimedTask.weeklyTask(
                        new LocalDateTime(millis).toLocalTime(),
                        timeFlag,
                        path,
                        new ExecutionConfig()
                )
        );
    }

}

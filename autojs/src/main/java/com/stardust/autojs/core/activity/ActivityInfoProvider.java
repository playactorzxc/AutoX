package com.stardust.autojs.core.activity;

import android.accessibilityservice.AccessibilityService;
import android.app.AppOpsManager;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityWindowInfo;

import androidx.annotation.RequiresApi;

import com.stardust.app.AppOpsKt;
import com.stardust.autojs.core.util.Shell;
import com.stardust.view.accessibility.AccessibilityDelegate;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by Stardust on 2017/3/9.
 */
public class ActivityInfoProvider implements AccessibilityDelegate {

    private static final Pattern WINDOW_PATTERN =
            Pattern.compile("Window\\{\\S+\\s\\S+\\s([^\\/]+)\\/?([^}]+)?\\}");

    private static final String DUMP_WINDOW_COMMAND =
            "oldActivity=\"\"\n"
                    + "currentActivity=`dumpsys window windows | grep -E 'mCurrentFocus'`\n"
                    + "while true\n"
                    + "do\n"
                    + "    if [[ $oldActivity != $currentActivity && $currentActivity != *\"=null\"* ]]; then\n"
                    + "        echo $currentActivity\n"
                    + "        oldActivity=$currentActivity\n"
                    + "    fi\n"
                    + "    currentActivity=`dumpsys window windows | grep -E 'mCurrentFocus'`\n"
                    + "done";

    private static final String LOG_TAG = "ActivityInfoProvider";

    private final Context context;

    private final PackageManager mPackageManager;

    private volatile String mLatestPackage = "";
    private volatile String mLatestActivity = "";
    private ComponentName mLatestComponentFromShell = null;

    private Shell mShell = null;
    private boolean mUseShell = false;

    private boolean useUsageStats = false;

    public ActivityInfoProvider(Context context) {
        this.context = context;
        this.mPackageManager = context.getPackageManager();
    }

    public String getLatestPackage() {
        ComponentName compFromShell = mLatestComponentFromShell;
        if (getUseShell() && compFromShell != null) {
            return compFromShell.getPackageName();
        }
        if (getUseUsageStats() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            mLatestPackage = getLatestPackageByUsageStats();
        }
        return mLatestPackage;
    }

    public String getLatestActivity() {
        ComponentName compFromShell = mLatestComponentFromShell;
        if (getUseShell() && compFromShell != null) {
            return compFromShell.getClassName();
        }
        return mLatestActivity;
    }

    public boolean getUseUsageStats() {
        return useUsageStats;
    }

    public void setUseUsageStats(boolean useUsageStats) {
        this.useUsageStats = useUsageStats;
    }

    public boolean getUseShell() {
        return mUseShell;
    }

    public void setUseShell(boolean value) {
        if (value) {
            if (mShell == null) {
                mShell = createShell(200);
            }
        } else {
            if (mShell != null) mShell.exit();
            mShell = null;
        }
        mUseShell = value;
    }

    @Override
    public Set<Integer> getEventTypes() {
        return AccessibilityDelegate.getALL_EVENT_TYPES();
    }

    @Override
    public boolean onAccessibilityEvent(AccessibilityService service, AccessibilityEvent event) {
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || event.getEventType() == AccessibilityEvent.WINDOWS_CHANGE_ACTIVE) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                AccessibilityWindowInfo window = getWindow(service, event.getWindowId());
                if (window == null || window.isFocused()) {
                    setLatestComponent(event.getPackageName(), event.getClassName());
                    return false;
                }
            }
        }
        return false;
    }

    public String getLatestPackageByUsageStatsIfGranted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1
                && AppOpsKt.isOpPermissionGranted(context, AppOpsManager.OPSTR_GET_USAGE_STATS)) {
            return getLatestPackageByUsageStats();
        }
        return mLatestPackage;
    }

    private void setLatestComponentFromShellOutput(String output) {
        Matcher matcher = WINDOW_PATTERN.matcher(output);
        if (!matcher.find() || matcher.groupCount() < 1) {
            Log.w(LOG_TAG, "invalid format: " + output);
            return;
        }
        String latestPackage = matcher.group(1);
        if (latestPackage.contains(":")) {
            return;
        }
        String latestActivity;
        if (matcher.groupCount() >= 2) {
            latestActivity = matcher.group(2) != null ? matcher.group(2) : "";
        } else {
            latestActivity = "";
        }
        Log.d(LOG_TAG, "setLatestComponent: output = " + output + ", comp = "
                + latestPackage + "/" + latestActivity);
        mLatestComponentFromShell = new ComponentName(latestPackage, latestActivity);
    }

    private Shell createShell(int dumpInterval) {
        Shell shell = new Shell(true);
        shell.setCallback(new Shell.Callback() {
            @Override
            public void onOutput(String str) {

            }

            @Override
            public void onNewLine(String line) {
                setLatestComponentFromShellOutput(line);
            }

            @Override
            public void onInitialized() {
            }

            @Override
            public void onInterrupted(InterruptedException e) {

            }
        });
        shell.exec(String.format(DUMP_WINDOW_COMMAND, dumpInterval));
        return shell;
    }

    @RequiresApi(Build.VERSION_CODES.LOLLIPOP_MR1)
    public String getLatestPackageByUsageStats() {
        UsageStatsManager usageStatsManager =
                (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        long current = System.currentTimeMillis();
        List<android.app.usage.UsageStats> usageStats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST, current - 60 * 60 * 1000, current);
        if (usageStats == null || usageStats.isEmpty()) {
            return mLatestPackage;
        }
        Collections.sort(usageStats,
                (o1, o2) -> Long.compare(o1.getLastTimeStamp(), o2.getLastTimeStamp()));
        return usageStats.get(usageStats.size() - 1).getPackageName();
    }

    private void setLatestComponent(CharSequence latestPackage, CharSequence latestClass) {
        if (latestPackage == null)
            return;
        String latestPackageStr = latestPackage.toString();
        String latestClassStr = (latestClass != null ? latestClass : "").toString();
        if (isPackageExists(latestPackageStr)) {
            mLatestPackage = latestPackage.toString();
            mLatestActivity = latestClassStr;
        }
        Log.d(LOG_TAG, "setLatestComponent: " + latestPackage + "/" + latestClassStr + " "
                + mLatestPackage + "/" + mLatestActivity);
    }

    private boolean isPackageExists(String packageName) {
        try {
            mPackageManager.getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * 等价于 Kotlin 文件私有扩展函数 {@code AccessibilityService.getWindow(windowId)}。
     */
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    private static AccessibilityWindowInfo getWindow(AccessibilityService service, int windowId) {
        for (AccessibilityWindowInfo it : service.getWindows()) {
            if (it.getId() == windowId) {
                return it;
            }
        }
        return null;
    }
}

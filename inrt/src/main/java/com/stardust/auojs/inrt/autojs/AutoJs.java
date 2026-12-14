package com.stardust.auojs.inrt.autojs;

import android.app.Application;
import android.content.Context;

import com.stardust.app.GlobalAppContext;
import com.stardust.auojs.inrt.LogActivity;
import com.stardust.auojs.inrt.Pref;
import com.stardust.auojs.inrt.SettingsActivity;
import com.stardust.auojs.inrt.pluginclient.DevPluginService;
import com.stardust.autojs.core.console.GlobalConsole;
import com.stardust.autojs.runtime.ScriptRuntime;
import com.stardust.autojs.runtime.api.AppUtils;
import com.stardust.autojs.runtime.exception.ScriptException;
import com.stardust.autojs.runtime.exception.ScriptInterruptedException;
import com.stardust.autojs.script.JavaScriptSource;
import com.stardust.view.accessibility.AccessibilityService;
import com.stardust.view.accessibility.AccessibilityServiceUtils;

import org.autojs.autoxjs.inrt.R;

/**
 * Created by Stardust on 2017/4/2.
 * <p>
 * 由 Kotlin {@code class AutoJs private constructor(application: Application) :
 * com.stardust.autojs.AutoJs(application)} + {@code companion object} 转换而来。
 * <ul>
 *     <li>原 Kotlin 是「普通类 + companion object」，<b>不是</b> {@code object}，
 *         因此编译产物中本来就不存在 {@code INSTANCE} 字段；单例由 companion 中的
 *         {@code lateinit var instance} 持有。</li>
 *     <li>按转换规约 §2，companion object 落地为嵌套 {@code public static final class Companion}
 *         （成员为 static）+ 外层 {@code public static final Companion Companion} 字段 +
 *         外层 static 转发方法。</li>
 *     <li>因此既有 Java 调用点 {@code AutoJs.Companion.getInstance()} 与
 *         {@code AutoJs.getInstance()} 均成立，且返回的是<b>同一个</b>单例实例。</li>
 * </ul>
 */
public class AutoJs extends com.stardust.autojs.AutoJs {

    private AutoJs(Application application) {
        super(application);
        // 原 Kotlin init { } 块，位于 super 构造之后
        getScriptEngineService().registerGlobalScriptExecutionListener(new ScriptExecutionGlobalListener());
    }

    @Override
    protected AppUtils createAppUtils(Context context) {
        return new AppUtils(context, context.getPackageName() + ".fileprovider");
    }

    @Override
    public void ensureAccessibilityServiceEnabled() {
        if (AccessibilityService.getInstance() != null) {
            return;
        }
        String errorMessage = null;
        if (AccessibilityServiceUtils.INSTANCE.isAccessibilityServiceEnabled(
                getApplication(), AccessibilityService.class)) {
            errorMessage = GlobalAppContext.getString(R.string.text_auto_operate_service_enabled_but_not_running);
        } else {
            if (Pref.shouldEnableAccessibilityServiceByRoot()) {
                if (!AccessibilityServiceTool.INSTANCE.enableAccessibilityServiceByRootAndWaitFor(
                        getApplication(), 2000L)) {
                    errorMessage = GlobalAppContext.getString(R.string.text_enable_accessibility_service_by_root_timeout);
                }
            } else {
                errorMessage = GlobalAppContext.getString(R.string.text_no_accessibility_permission);
            }
        }
        if (errorMessage != null) {
            AccessibilityServiceTool.INSTANCE.goToAccessibilitySetting();
            throw new ScriptException(errorMessage);
        }
    }

    @Override
    public void waitForAccessibilityServiceEnabled() {
        if (AccessibilityService.getInstance() != null) {
            return;
        }
        String errorMessage = null;
        if (AccessibilityServiceUtils.INSTANCE.isAccessibilityServiceEnabled(
                getApplication(), AccessibilityService.class)) {
            errorMessage = GlobalAppContext.getString(R.string.text_auto_operate_service_enabled_but_not_running);
        } else {
            if (Pref.shouldEnableAccessibilityServiceByRoot()) {
                if (!AccessibilityServiceTool.INSTANCE.enableAccessibilityServiceByRootAndWaitFor(
                        getApplication(), 2000L)) {
                    errorMessage = GlobalAppContext.getString(R.string.text_enable_accessibility_service_by_root_timeout);
                }
            } else {
                errorMessage = GlobalAppContext.getString(R.string.text_no_accessibility_permission);
            }
        }
        if (errorMessage != null) {
            AccessibilityServiceTool.INSTANCE.goToAccessibilitySetting();
            if (!AccessibilityService.waitForEnabled(-1L)) {
                throw new ScriptInterruptedException();
            }
        }
    }

    @Override
    protected GlobalConsole createGlobalConsole() {
        return new GlobalConsole(getUiHandler()) {
            @Override
            public String println(int level, CharSequence charSequence) {
                String log = super.println(level, charSequence);
                DevPluginService.getInstance().log(log);
                return log;
            }
        };
    }

    @Override
    protected void initScriptEngineManager() {
        super.initScriptEngineManager();
        getScriptEngineManager().registerEngine(JavaScriptSource.ENGINE, () -> {
            XJavaScriptEngine engine = new XJavaScriptEngine(getApplication());
            engine.setRuntime(createRuntime());
            return engine;
        });
    }

    @Override
    protected ScriptRuntime createRuntime() {
        ScriptRuntime runtime = super.createRuntime();
        runtime.putProperty("class.settings", SettingsActivity.class);
        runtime.putProperty("class.console", LogActivity.class);
        return runtime;
    }

    /**
     * 原 Kotlin {@code companion object} 的编译产物形态：外层静态字段 + 嵌套 Companion 类。
     */
    public static final Companion Companion = new Companion();

    public static final class Companion {

        private Companion() {
        }

        /**
         * 原 Kotlin {@code lateinit var instance: AutoJs}（private set）。
         */
        public static AutoJs getInstance() {
            return instance;
        }

        private static void setInstance(AutoJs autoJs) {
            instance = autoJs;
        }

        /**
         * 原 Kotlin {@code fun initInstance(application: Application)}。
         */
        public static void initInstance(Application application) {
            setInstance(new AutoJs(application));
        }

        private static AutoJs instance = null;
    }

    /**
     * 外层 static 转发：等价于 Kotlin 侧 {@code AutoJs.instance}。
     */
    public static AutoJs getInstance() {
        return Companion.getInstance();
    }

    /**
     * 外层 static 转发：等价于 Kotlin 侧 {@code AutoJs.initInstance(application)}。
     */
    public static void initInstance(Application application) {
        Companion.initInstance(application);
    }
}

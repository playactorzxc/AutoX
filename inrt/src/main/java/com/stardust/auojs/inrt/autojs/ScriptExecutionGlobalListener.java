package com.stardust.auojs.inrt.autojs;

import com.stardust.app.GlobalAppContext;
import com.stardust.autojs.execution.ScriptExecution;
import com.stardust.autojs.execution.ScriptExecutionListener;

import org.autojs.autoxjs.inrt.R;

/**
 * Created by Stardust on 2017/5/3.
 * <p>
 * 由 Kotlin {@code class ScriptExecutionGlobalListener : ScriptExecutionListener} 转换而来。
 */
public class ScriptExecutionGlobalListener implements ScriptExecutionListener {

    private static final String ENGINE_TAG_START_TIME = "start_time";

    @Override
    public void onStart(ScriptExecution execution) {
        execution.getEngine().setTag(ENGINE_TAG_START_TIME, System.currentTimeMillis());
    }

    @Override
    public void onSuccess(ScriptExecution execution, Object result) {
        onFinish(execution);
    }

    private void onFinish(ScriptExecution execution) {
        Object tag = execution.getEngine().getTag(ENGINE_TAG_START_TIME);
        // 原 Kotlin: execution.engine.getTag(ENGINE_TAG_START_TIME) as Long? ?: return
        if (!(tag instanceof Long)) {
            return;
        }
        long millis = (Long) tag;
        double seconds = (System.currentTimeMillis() - millis) / 1000.0;
        AutoJs.getInstance().getScriptEngineService().getGlobalConsole()
                .verbose(GlobalAppContext.getString(R.string.text_execution_finished),
                        execution.getSource().toString(), seconds);
    }

    @Override
    public void onException(ScriptExecution execution, Throwable e) {
        onFinish(execution);
    }
}

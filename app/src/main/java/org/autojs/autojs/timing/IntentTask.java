package org.autojs.autojs.timing;

import android.content.IntentFilter;
import android.content.IntentFilter.MalformedMimeTypeException;

import org.autojs.autojs.storage.database.BaseModel;

/**
 * 由 Kotlin {@code class IntentTask : BaseModel()} 转换而来。
 * <p>
 * Kotlin 的 {@code companion object { const val TABLE = "IntentTask" }} 中的
 * {@code const val} 会被编译为外层类的静态常量，故此处保持 {@code public static final String TABLE}。
 */
public class IntentTask extends BaseModel {

    public static final String TABLE = "IntentTask";

    private String scriptPath = null;

    private String action = null;

    private String category = null;

    private String dataType = null;

    private boolean isLocal = false;

    public String getScriptPath() {
        return scriptPath;
    }

    public void setScriptPath(String scriptPath) {
        this.scriptPath = scriptPath;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public boolean isLocal() {
        return isLocal;
    }

    public void setLocal(boolean local) {
        isLocal = local;
    }

    public IntentFilter getIntentFilter() {
        IntentFilter filter = new IntentFilter();
        if (action != null) {
            filter.addAction(action);
        }
        if (category != null) {
            filter.addCategory(category);
        }
        try {
            if (dataType != null) {
                filter.addDataType(dataType);
            }
        } catch (MalformedMimeTypeException e) {
            e.printStackTrace();
        }
        return filter;
    }

    /**
     * 原 Kotlin {@code companion object}。
     */
    public static final class Companion {

        public static final String TABLE = "IntentTask";

        private Companion() {
        }
    }

    public static final Companion Companion = new Companion();

}

package org.autojs.autojs.model.script;

import com.stardust.autojs.script.AutoFileSource;
import com.stardust.autojs.script.JavaScriptFileSource;
import com.stardust.autojs.script.ScriptSource;
import com.stardust.pio.PFile;

import java.io.File;

/**
 * Created by Stardust on 2017/1/23.
 */
public class ScriptFile extends PFile {

    private int mType = -1;

    public ScriptFile(String path) {
        super(path);
    }

    public ScriptFile(String parent, String name) {
        super(parent, name);
    }

    public ScriptFile(File parent, String child) {
        super(parent, child);
    }

    public ScriptFile(File file) {
        super(file.getPath());
    }

    public int getType() {
        if (mType == -1) {
            if (getName().endsWith(".js")) {
                mType = TYPE_JAVA_SCRIPT;
            } else if (getName().endsWith(".auto")) {
                mType = TYPE_AUTO;
            } else {
                mType = TYPE_UNKNOWN;
            }
        }
        return mType;
    }

    @Override
    public ScriptFile getParentFile() {
        String p = getParent();
        if (p == null) {
            return null;
        }
        return new ScriptFile(p);
    }

    public ScriptSource toSource() {
        return getType() == TYPE_JAVA_SCRIPT
                ? new JavaScriptFileSource(this)
                : new AutoFileSource(this);
    }

    public static final int TYPE_UNKNOWN = 0;
    public static final int TYPE_AUTO = 1;
    public static final int TYPE_JAVA_SCRIPT = 2;
}

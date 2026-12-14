package com.stardust.autojs.script;

import java.io.File;

/**
 * Created by Stardust on 2017/8/2.
 */
public class AutoFileSource extends ScriptSource {

    public static final String ENGINE = AutoFileSource.class.getName() + ".Engine";

    private final File file;

    public AutoFileSource(File file) {
        super(JavaScriptFileSource.nameWithoutExtension(file));
        this.file = file;
    }

    public AutoFileSource(String path) {
        this(new File(path));
    }

    public File getFile() {
        return file;
    }

    @Override
    public String getEngineName() {
        return ENGINE;
    }

    @Override
    public String toString() {
        return file.toString();
    }
}

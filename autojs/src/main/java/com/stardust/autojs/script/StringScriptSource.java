package com.stardust.autojs.script;

import java.io.Reader;

/**
 * Created by Stardust on 2017/4/2.
 */
public class StringScriptSource extends JavaScriptSource {

    private String script;

    public StringScriptSource(String script) {
        super("Tmp");
        this.script = script;
    }

    public StringScriptSource(String name, String script) {
        super(name);
        this.script = script;
    }

    @Override
    public String getScript() {
        return script;
    }

    @Override
    public Reader getScriptReader() {
        return null;
    }
}

package com.stardust.autojs.script;

import java.io.Serializable;

/**
 * Created by Stardust on 2017/4/2.
 */
public abstract class ScriptSource implements Serializable {

    private final String name;

    protected ScriptSource(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public abstract String getEngineName();
}

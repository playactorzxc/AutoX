package com.stardust.autojs.script;

import com.stardust.io.ConcatReader;

import java.io.Reader;
import java.io.StringReader;
import java.util.Objects;

/**
 * Created by Stardust on 2017/4/2.
 */
public class SequenceScriptSource extends JavaScriptSource {

    private final JavaScriptSource mFirstScriptSource;
    private final JavaScriptSource mSecondScriptSource;

    private String mScript = null;

    public SequenceScriptSource(String name, JavaScriptSource mFirstScriptSource,
                                JavaScriptSource mSecondScriptSource) {
        super(Objects.requireNonNull(name, "name"));
        this.mFirstScriptSource = mFirstScriptSource;
        this.mSecondScriptSource = mSecondScriptSource;
    }

    @Override
    public String getScript() {
        concatScriptsIfNeeded();
        return mScript;
    }

    private void concatScriptsIfNeeded() {
        if (mScript != null) return;
        mScript = mFirstScriptSource.getScript() + mSecondScriptSource.getScript();
    }

    @Override
    public Reader getScriptReader() {
        return mScript != null
                ? new StringReader(mScript)
                : new ConcatReader(mFirstScriptSource.getNonNullScriptReader(),
                mSecondScriptSource.getNonNullScriptReader());
    }

    @Override
    public String toString() {
        return mSecondScriptSource.toString();
    }
}

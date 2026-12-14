package com.stardust.autojs.rhino;

import com.stardust.autojs.engine.RhinoJavaScriptEngine;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.ContinuationPending;
import org.mozilla.javascript.Scriptable;

import java.util.HashSet;

public class AutoJsContext extends Context {

    private final HashSet<Object> mContinuations = new HashSet<>();

    private RhinoJavaScriptEngine rhinoJavaScriptEngine = null;

    public AutoJsContext(ContextFactory factory) {
        super(factory);
    }

    @Override
    public ContinuationPending captureContinuation() {
        ContinuationPending continuationPending = super.captureContinuation();
        mContinuations.add(continuationPending.getContinuation());
        return continuationPending;
    }

    @Override
    public Object resumeContinuation(Object continuation, Scriptable scope, Object functionResult) {
        mContinuations.remove(continuation);
        return super.resumeContinuation(continuation, scope, functionResult);
    }

    public boolean hasPendingContinuation() {
        return !mContinuations.isEmpty();
    }

    public RhinoJavaScriptEngine getRhinoJavaScriptEngine() {
        return rhinoJavaScriptEngine;
    }

    public void setRhinoJavaScriptEngine(RhinoJavaScriptEngine rhinoJavaScriptEngine) {
        this.rhinoJavaScriptEngine = rhinoJavaScriptEngine;
    }
}

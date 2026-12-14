package com.stardust.autojs.rhino;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Scriptable;

import kotlin.jvm.functions.Function4;

/**
 * 等价于 Kotlin 中的文件私有 typealias：
 * {@code typealias RhinoFunction = (Context?, Scriptable?, Scriptable?, Array<out Any>?) -> Any?}
 */
public class RhinoFunctionAdapter extends BaseFunction {

    private final String name;
    private final int length;
    private final Function4<Context, Scriptable, Scriptable, Object[], Object> rhinoFunction;

    public RhinoFunctionAdapter(
            Function4<Context, Scriptable, Scriptable, Object[], Object> rhinoFunction) {
        this("RhinoFunctionAdapter", 0, rhinoFunction);
    }

    public RhinoFunctionAdapter(
            String name,
            Function4<Context, Scriptable, Scriptable, Object[], Object> rhinoFunction) {
        this(name, 0, rhinoFunction);
    }

    public RhinoFunctionAdapter(
            String name,
            int length,
            Function4<Context, Scriptable, Scriptable, Object[], Object> rhinoFunction) {
        this.name = name;
        this.length = length;
        this.rhinoFunction = rhinoFunction;
    }

    @Override
    public Object call(Context cx, Scriptable scope, Scriptable thisObj, Object[] args) {
        try {
            return rhinoFunction.invoke(cx, scope, thisObj, args);
        } catch (Exception err) {
            throw Context.throwAsScriptRuntimeEx(err);
        }
    }

    @Override
    public String getFunctionName() {
        return name;
    }

    @Override
    public int getArity() {
        return 1;
    }

    @Override
    public int getLength() {
        return length;
    }
}

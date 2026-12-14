package com.stardust.autojs.runtime;

import android.os.Looper;

import com.stardust.autojs.engine.RhinoJavaScriptEngine;
import com.stardust.automator.UiObjectCollection;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.BoundFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.NativeJavaMethod;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.Undefined;
import org.mozilla.javascript.annotations.JSFunction;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import kotlin.jvm.functions.Function1;

/**
 * Created by Stardust on 2017/7/21.
 */
public class ScriptBridges {

    private RhinoJavaScriptEngine engine = null;

    public RhinoJavaScriptEngine getEngine() {
        return engine;
    }

    public void setEngine(RhinoJavaScriptEngine engine) {
        this.engine = engine;
    }

    public void setup(RhinoJavaScriptEngine engine) {
        this.engine = engine;
    }

    private <T> T useJsContext(Function1<Context, T> f) {
        Context context = Context.getCurrentContext();
        Context cx = context;
        if (cx == null) {
            cx = Context.enter();
            if (engine != null) {
                engine.setupContext(cx);
            }
        }
        try {
            return f.invoke(cx);
        } finally {
            if (context == null) {
                Context.exit();
            }
        }
    }

    public Object callFunction(Object func, Object target, Object[] args) {
        return useJsContext(context -> {
            BaseFunction jsFn = (BaseFunction) func;
            Scriptable scope = jsFn.getParentScope();
            Object[] arg = new Object[args != null ? args.length : 0];
            for (int i = 0; i < arg.length; i++) {
                arg[i] = Context.javaToJS(args[i], scope);
            }
            try {
                Object jsTarget = Context.javaToJS(target, scope);
                return jsFn.call(context, scope,
                        jsTarget instanceof Scriptable ? (Scriptable) jsTarget
                                : Undefined.SCRIPTABLE_UNDEFINED,
                        arg);
            } catch (Exception e) {
                if (Looper.getMainLooper() == Looper.myLooper()) {
                    RhinoJavaScriptEngine engine = this.engine;
                    if (engine != null && engine.getRuntime() != null) {
                        engine.getRuntime().exit(e);
                        return null;
                    }
                    throw e;
                } else throw e;
            }
        });
    }

    @JSFunction
    public Scriptable toArray(Iterable<?> c) {
        return useJsContext(context -> {
            Scriptable scope = context.initStandardObjects();
            List<Object> elements = new ArrayList<>();
            for (Object o : c) {
                elements.add(Context.javaToJS(o, scope));
            }
            return context.newArray(scope, elements.toArray());
        });
    }

    public String toString(Object obj) {
        return Context.toString(obj);
    }

    public Object asArray(UiObjectCollection obj) {
        return useJsContext(context -> {
            Scriptable arr = toArray(obj.getMNodes());
            Scriptable thzs = (Scriptable) Context.javaToJS(obj, arr);
            for (Method it : obj.getClass().getMethods()) {
                String name = it.getName();
                NativeJavaMethod method = new NativeJavaMethod(it, name);
                BoundFunction bound = new BoundFunction(context, arr, method, thzs, new Object[0]);
                arr.put(name, arr, bound);
            }
            return arr;
        });
    }
}

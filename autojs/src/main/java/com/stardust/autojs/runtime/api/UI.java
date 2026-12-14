package com.stardust.autojs.runtime.api;

import android.content.Context;
import android.graphics.drawable.Drawable;

import com.stardust.autojs.core.graphics.ScriptCanvasView;
import com.stardust.autojs.core.ui.inflater.DynamicLayoutInflater;
import com.stardust.autojs.core.ui.inflater.ResourceParser;
import com.stardust.autojs.core.ui.inflater.inflaters.CanvasViewInflater;
import com.stardust.autojs.core.ui.inflater.inflaters.JsGridViewInflater;
import com.stardust.autojs.core.ui.inflater.inflaters.JsImageViewInflater;
import com.stardust.autojs.core.ui.inflater.inflaters.JsListViewInflater;
import com.stardust.autojs.core.ui.widget.JsGridView;
import com.stardust.autojs.core.ui.widget.JsImageView;
import com.stardust.autojs.core.ui.widget.JsListView;
import com.stardust.autojs.rhino.ProxyObject;
import com.stardust.autojs.runtime.ScriptRuntime;

import org.mozilla.javascript.Scriptable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Created by Stardust on 2017/5/14.
 */
public class UI extends ProxyObject {

    private final Context mContext;
    private final ScriptRuntime mRuntime;

    private final Map<String, Object> mProperties = new ConcurrentHashMap<>();

    private final ResourceParser resourceParser;
    private final DynamicLayoutInflater layoutInflater;

    public UI(Context mContext, ScriptRuntime mRuntime) {
        this.mContext = mContext;
        this.mRuntime = mRuntime;
        this.resourceParser = new ResourceParser(new Drawables());
        this.layoutInflater = new DynamicLayoutInflater(resourceParser);

        layoutInflater.setContext(mContext);
        layoutInflater.registerViewAttrSetter(
                JsImageView.class.getName(),
                new JsImageViewInflater(resourceParser)
        );
        layoutInflater.registerViewAttrSetter(
                JsListView.class.getName(),
                new JsListViewInflater<JsListView>(resourceParser, mRuntime)
        );
        layoutInflater.registerViewAttrSetter(
                JsGridView.class.getName(),
                new JsGridViewInflater<JsGridView>(resourceParser, mRuntime)
        );
        layoutInflater.registerViewAttrSetter(
                ScriptCanvasView.class.getName(),
                new CanvasViewInflater(resourceParser, mRuntime)
        );
        mProperties.put("layoutInflater", layoutInflater);
    }

    public ResourceParser getResourceParser() {
        return resourceParser;
    }

    public DynamicLayoutInflater getLayoutInflater() {
        return layoutInflater;
    }

    public Object getBindingContext() {
        return mProperties.get("bindingContext");
    }

    public void setBindingContext(Object context) {
        if (context == null) {
            mProperties.remove("bindingContext");
        } else {
            mProperties.put("bindingContext", context);
        }
    }

    @Override
    public String getClassName() {
        return UI.class.getSimpleName();
    }

    @Override
    public Object get(String name, Scriptable start) {
        Object value = mProperties.get(name);
        return value != null ? value : super.get(name, start);
    }

    @Override
    public void put(String name, Scriptable start, Object value) {
        if (mProperties.containsKey(name)) {
            mProperties.put(name, value);
        } else {
            super.put(name, start, value);
        }
    }

    public void recycle() {
        layoutInflater.setContext(null);
    }

    private class Drawables extends com.stardust.autojs.core.ui.inflater.util.Drawables {
        @Override
        public Drawable decodeImage(String path) {
            return super.decodeImage(mRuntime.files.path(path));
        }
    }
}

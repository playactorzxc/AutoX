package com.stardust.autojs.core.util;

/**
 * Created by Stardust on 2017/8/2.
 */
public class ScriptPromiseAdapter {

    public interface Callback {
        void call(Object arg);
    }

    private static final Object UNSET = new Object();

    private Callback mResolveCallback = null;
    private Callback mRejectCallback = null;
    private Object mResult = UNSET;
    private Object mError = UNSET;

    public ScriptPromiseAdapter onResolve(Callback callback) {
        mResolveCallback = callback;
        Object it = mResult;
        if (it != UNSET) {
            callback.call(it);
        }
        return this;
    }

    public ScriptPromiseAdapter onReject(Callback callback) {
        mRejectCallback = callback;
        Object it = mError;
        if (it != UNSET) {
            callback.call(it);
        }
        return this;
    }

    public void resolve(Object result) {
        mResult = result;
        if (mResolveCallback != null) mResolveCallback.call(result);
    }

    public void reject(Object error) {
        mError = error;
        if (mRejectCallback != null) mRejectCallback.call(error);
    }
}

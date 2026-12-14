package com.stardust.autojs.rhino.continuation;

import com.stardust.autojs.core.looper.Timer;
import com.stardust.autojs.rhino.AutoJsContext;
import com.stardust.autojs.runtime.ScriptRuntime;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContinuationPending;
import org.mozilla.javascript.Scriptable;

public class Continuation {

    private final AutoJsContext context;
    private final Scriptable scope;
    private final Timer mTimer;

    private ContinuationPending pending = null;

    private final Thread mThread = Thread.currentThread();

    public Continuation(AutoJsContext context, Scriptable scope, Timer mTimer) {
        this.context = context;
        this.scope = scope;
        this.mTimer = mTimer;
    }

    public AutoJsContext getContext() {
        return context;
    }

    public Scriptable getScope() {
        return scope;
    }

    public ContinuationPending getPending() {
        return pending;
    }

    private void setPending(ContinuationPending pending) {
        this.pending = pending;
    }

    public void suspend() {
        if (pending != null) {
            throw new IllegalStateException("call suspend twice!");
        }
        ContinuationPending it = context.captureContinuation();
        setPending(it);
        throw it;
    }

    public void resumeWith(Result result) {
        ContinuationPending pending = this.pending;
        if (pending == null) {
            throw new IllegalStateException("call resume() without suspend()!");
        }
        final Object continuation = pending.getContinuation();
        if (mThread == Thread.currentThread()) {
            context.resumeContinuation(continuation, scope, result);
        } else {
            mTimer.postDelayed(() -> context.resumeContinuation(continuation, scope, result), 0);
        }
    }

    public static class Result {

        private final Object result;
        private final Object error;

        public Result(Object result, Object error) {
            this.result = result;
            this.error = error;
        }

        public Object getResult() {
            return result;
        }

        public Object getError() {
            return error;
        }

        public static final class Companion {

            public static final Companion Companion = new Companion();

            private Companion() {
            }

            public static Result success(Object result) {
                return new Result(result, null);
            }

            public static Result failure(Object error) {
                return new Result(null, error);
            }
        }

        public static Result success(Object result) {
            return Companion.success(result);
        }

        public static Result failure(Object error) {
            return Companion.failure(error);
        }
    }

    public static final class Companion {

        public static final Companion Companion = new Companion();

        private Companion() {
        }

        public static Continuation create(ScriptRuntime runtime, Scriptable scope) {
            Context context = Context.getCurrentContext();
            AutoJsContext autoJsContext = (AutoJsContext) context;
            return new Continuation(autoJsContext, scope,
                    runtime.timers.getTimerForCurrentThread());
        }
    }

    public static Continuation create(ScriptRuntime runtime, Scriptable scope) {
        return Companion.create(runtime, scope);
    }
}

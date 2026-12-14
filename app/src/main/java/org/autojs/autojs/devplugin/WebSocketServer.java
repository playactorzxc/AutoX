package org.autojs.autojs.devplugin;

import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import io.ktor.server.application.Application;
import io.ktor.server.application.ApplicationPluginKt;
import io.ktor.server.application.DefaultApplicationEventsKt;
import io.ktor.server.engine.ApplicationEngine;
import io.ktor.server.engine.EmbeddedServerKt;
import io.ktor.server.netty.Netty;
import io.ktor.server.routing.RoutingKt;
import io.ktor.server.websocket.WebSockets;
import io.ktor.websocket.CloseReason;
import io.ktor.websocket.Frame;
import io.ktor.websocket.FrameCommonKt;
import io.ktor.websocket.WebSocketSessionKt;
import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CompletableDeferred;
import kotlinx.coroutines.CompletableDeferredKt;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.Job;
import kotlinx.coroutines.channels.ChannelsKt;
import kotlin.Unit;
import kotlin.coroutines.Continuation;

/**
 * 由 Kotlin {@code class WebSocketServer} 转换而来。
 *
 * <p>服务端仍然使用 Ktor Netty（OkHttp 没有服务端实现）：
 * Kotlin 的 {@code embeddedServer(Netty, port, host) { install(WebSockets) { ... }; routing { webSocket(path) { ... } } } }
 * 在 Java 侧展开为 {@code EmbeddedServerKt.embeddedServer(...)} 的
 * 「引擎配置 lambda + Application module lambda」两个参数，
 * 挂起式的 {@code webSocket(path) { ... }} 处理器通过
 * 「传入 continuation + 挂起等待会话结束」的方式表达。</p>
 */
public class WebSocketServer {

    public static final String TAG = "WebSocketServer";

    public long timeoutMillis = 10000L;

    public long pingInterval = 10000L;

    private volatile ApplicationEngine engine;

    private volatile boolean isActive = false;

    /**
     * 等价于 Kotlin {@code onConnect: suspend DefaultWebSocketServerSession.() -> Unit}。
     */
    public interface OnConnect {

        void onConnect(DevPlugin.Session session);
    }

    public void listen(int port, String path, String host, OnConnect onConnect) {
        engine = EmbeddedServerKt.embeddedServer(
                Netty.INSTANCE,
                port,
                host,
                watchPaths(),
                configuration -> Unit.INSTANCE,
                application -> {
                    ApplicationPluginKt.install(application, WebSockets.Plugin, options -> {
                        options.setPingPeriodMillis(pingInterval);
                        options.setTimeoutMillis(timeoutMillis);
                        options.setMaxFrameSize(Long.MAX_VALUE);
                        options.setMasking(false);
                        return Unit.INSTANCE;
                    });
                    RoutingKt.routing(application, routing -> {
                        io.ktor.server.websocket.RoutingKt.webSocket(routing, path, (session, cont) -> {
                            KtorServerSession adapter = new KtorServerSession(session);
                            adapter.startReading();
                            onConnect.onConnect(adapter);
                            // 保持处理器挂起直到会话结束（与原 Kotlin 行为一致：
                            // 原实现的 onConnect 内部协程作用域在整个会话期间不返回）
                            return adapter.awaitClosed(cont);
                        });
                        return Unit.INSTANCE;
                    });
                    return Unit.INSTANCE;
                });
        engine.getEnvironment().getMonitor().subscribe(DefaultApplicationEventsKt.getApplicationStarted(),
                application -> {
                    isActive = true;
                    return Unit.INSTANCE;
                });
        engine.getEnvironment().getMonitor().subscribe(DefaultApplicationEventsKt.getApplicationStopped(),
                application -> {
                    isActive = false;
                    return Unit.INSTANCE;
                });
        engine.start(false);
    }

    public void stop(long gracePeriodMillis, long timeoutMillis) {
        ApplicationEngine current = engine;
        if (current != null) {
            current.stop(gracePeriodMillis, timeoutMillis);
        }
    }

    public boolean isActive() {
        return isActive;
    }

    /**
     * 等价于 Kotlin {@code embeddedServer} 的默认参数 {@code watchPaths = listOf(File(".").canonicalPath)}。
     */
    private static List<String> watchPaths() {
        try {
            return Collections.singletonList(new File(".").getCanonicalPath());
        } catch (IOException e) {
            return Collections.singletonList(".");
        }
    }

    /**
     * Ktor 服务端会话适配器：把 {@code DefaultWebSocketServerSession} 包装成 {@link DevPlugin.Session}。
     */
    static final class KtorServerSession extends DevPlugin.Session {

        private final io.ktor.server.websocket.DefaultWebSocketServerSession session;

        private final CompletableDeferred<Unit> closed =
                CompletableDeferredKt.CompletableDeferred((Job) null);

        private volatile boolean active = true;

        KtorServerSession(io.ktor.server.websocket.DefaultWebSocketServerSession session) {
            this.session = session;
        }

        /**
         * 启动读循环线程：逐帧读取并投递给监听器。
         */
        void startReading() {
            Thread thread = new Thread(this::readLoop, "DevPlugin-ktor-ws-reader");
            thread.setDaemon(true);
            thread.start();
        }

        private void readLoop() {
            try {
                BuildersKt.<Unit>runBlocking(Dispatchers.getIO(), (scope, cont) -> {
                    Object result = ChannelsKt.consumeEach(session.getIncoming(), frame -> {
                        handleFrame(frame);
                        return Unit.INSTANCE;
                    }, cont);
                    return result == DevPlugin.COROUTINE_SUSPENDED ? result : Unit.INSTANCE;
                });
            } catch (Throwable t) {
                Log.i(TAG, "onError: " + t.getMessage());
                t.printStackTrace();
            }
            active = false;
            deliverClosed(null);
            closed.complete(Unit.INSTANCE);
        }

        private void handleFrame(Frame frame) {
            if (frame instanceof Frame.Text) {
                deliverText(FrameCommonKt.readText((Frame.Text) frame));
            } else if (frame instanceof Frame.Binary) {
                deliverBinary(FrameCommonKt.readBytes(frame));
            }
        }

        /**
         * 挂起等待会话结束（用于让 Ktor 的 webSocket 处理器保持挂起）。
         */
        Object awaitClosed(Continuation<? super Unit> cont) {
            return closed.await(cont);
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void sendText(String text) {
            try {
                BuildersKt.<Unit>runBlocking(Dispatchers.getIO(), (scope, cont) -> {
                    Object result = WebSocketSessionKt.send(session, text, cont);
                    return result == DevPlugin.COROUTINE_SUSPENDED ? result : Unit.INSTANCE;
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        @Override
        public void close() {
            active = false;
            try {
                BuildersKt.<Unit>runBlocking(Dispatchers.getIO(), (scope, cont) -> {
                    Object result = WebSocketSessionKt.close(session,
                            new CloseReason(CloseReason.Codes.NORMAL, ""), cont);
                    return result == DevPlugin.COROUTINE_SUSPENDED ? result : Unit.INSTANCE;
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Throwable t) {
                Log.i(TAG, "close: " + t.getMessage());
            }
        }

        @Override
        public void cancel() {
            active = false;
            session.terminate();
        }
    }
}

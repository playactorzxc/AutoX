package org.autojs.autojs.devplugin;

import android.util.Log;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * 由 Kotlin {@code class WebSocketClient} 转换而来。
 *
 * <p><b>实现方式变更</b>：Ktor 客户端 → OkHttp 客户端。
 * OkHttp 没有协程 DSL，但提供了原生 WebSocket 客户端，且 {@code inrt} 模块的
 * {@code com.stardust.auojs.inrt.pluginclient.JsonWebSocket} 已经使用同一套 API。
 * 对外协议保持不变：文本帧承载 JSON（{@code hello} / {@code ping} / {@code pong} /
 * {@code close} / {@code bytes_command} / {@code log} / {@code command}），
 * 二进制帧承载 zip 数据并以 MD5 校验。</p>
 *
 * <p>参数对应关系：</p>
 * <ul>
 *     <li>{@code connectTimeoutMillis} → OkHttp {@code connectTimeout}（默认 10s）</li>
 *     <li>{@code socketTimeoutMillis} → 原 Ktor 读超时（默认 10s）。WebSocket 是长连接，
 *     且协议层每 10s 有 ping/pong 兜底，这里设为 0（不超时），避免误杀空闲连接</li>
 *     <li>{@code pingInterval} → OkHttp {@code pingInterval}（默认 10s，协议级 ping）</li>
 * </ul>
 */
public class WebSocketClient {

    public static final String TAG = "WebSocketClient";

    public long socketTimeoutMillis = 10000L;

    public long pingInterval = 10000L;

    private volatile OkHttpClient client;

    private volatile WebSocket webSocket;

    /**
     * 等价于 Kotlin {@code onConnect: suspend DefaultClientWebSocketSession.() -> Unit}。
     */
    public interface OnConnect {

        DevPlugin.Connection onConnected(DevPlugin.Session session);
    }

    /**
     * 建立连接并阻塞等待握手完成（或失败）。
     *
     * <p>原 Kotlin 实现是挂起函数（{@code client.webSocket(url) { ... }} 会在整个会话期间挂起），
     * 这里改为：阻塞等待 socket 建立 → 建立连接对象 → 交由回调发起握手，
     * 握手应答由 {@link DevPlugin.Connection#awaitHandshake(long)} 等待。</p>
     */
    public void connect(String url, long connectTimeoutMillis, OnConnect onConnect)
            throws IOException, InterruptedException {
        close();
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(connectTimeoutMillis, TimeUnit.MILLISECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(pingInterval, TimeUnit.MILLISECONDS)
                .build();
        this.client = client;
        final CountDownLatch openLatch = new CountDownLatch(1);
        final AtomicReference<Throwable> failure = new AtomicReference<>();
        final AtomicReference<OkHttpSession> sessionRef = new AtomicReference<>();
        Request request = new Request.Builder().url(url).build();
        WebSocket socket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                OkHttpSession session = new OkHttpSession(webSocket);
                sessionRef.set(session);
                try {
                    onConnect.onConnected(session);
                } catch (Throwable t) {
                    t.printStackTrace();
                    failure.compareAndSet(null, t);
                } finally {
                    // 回调完成后再放行，确保调用方拿到的会话已完成握手初始化
                    openLatch.countDown();
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                OkHttpSession session = sessionRef.get();
                if (session != null) {
                    session.deliverText(text);
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, ByteString bytes) {
                OkHttpSession session = sessionRef.get();
                if (session != null) {
                    session.deliverBinary(bytes.toByteArray());
                }
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                webSocket.close(1000, null);
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                OkHttpSession session = sessionRef.get();
                if (session != null) {
                    session.deliverClosed(null);
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                failure.compareAndSet(null, t);
                openLatch.countDown();
                OkHttpSession session = sessionRef.get();
                if (session != null) {
                    session.deliverClosed(t);
                }
            }
        });
        this.webSocket = socket;
        if (!openLatch.await(connectTimeoutMillis, TimeUnit.MILLISECONDS)) {
            close();
            throw new SocketTimeoutException("connect timeout: " + url);
        }
        Throwable error = failure.get();
        if (error != null) {
            close();
            if (error instanceof IOException) {
                throw (IOException) error;
            }
            throw new IOException(error);
        }
    }

    public void close() {
        WebSocket socket = this.webSocket;
        this.webSocket = null;
        if (socket != null) {
            socket.cancel();
        }
        OkHttpClient current = this.client;
        if (current != null) {
            current.dispatcher().cancelAll();
            current.connectionPool().evictAll();
        }
    }

    /**
     * OkHttp 客户端会话适配器。
     */
    static final class OkHttpSession extends DevPlugin.Session {

        private final WebSocket webSocket;

        private volatile boolean active = true;

        OkHttpSession(WebSocket webSocket) {
            this.webSocket = webSocket;
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void sendText(String text) {
            webSocket.send(text);
        }

        @Override
        public void close() {
            active = false;
            webSocket.close(1000, "");
        }

        @Override
        public void cancel() {
            active = false;
            webSocket.cancel();
        }
    }
}

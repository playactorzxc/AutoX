package org.autojs.autojs.devplugin;

/**
 * 原 Kotlin 文件 {@code KtorWebSocket.kt} 声明了两个顶层类
 * {@code WebSocketServer} 与 {@code WebSocketClient}，
 * 转换后它们分别位于 {@link WebSocketServer} 与 {@link WebSocketClient}（同名包、同名类），
 * 本类保留与原文件名对应的门面。
 *
 * <p>说明：客户端实现已由 Ktor 改为 OkHttp，服务端仍为 Ktor Netty。</p>
 */
public final class KtorWebSocket {

    public static final String SERVER_TAG = WebSocketServer.TAG;

    public static final String CLIENT_TAG = WebSocketClient.TAG;

    private KtorWebSocket() {
    }

    public static WebSocketServer newServer() {
        return new WebSocketServer();
    }

    public static WebSocketClient newClient() {
        return new WebSocketClient();
    }
}

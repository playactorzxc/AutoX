package org.autojs.autojs.devplugin;

import android.os.Build;
import android.util.Log;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.stardust.app.GlobalAppContext;

import org.autojs.autojs.devplugin.message.Hello;
import org.autojs.autojs.devplugin.message.HelloResponse;
import org.autojs.autojs.devplugin.message.LogData;
import org.autojs.autojs.devplugin.message.Message;
import org.autojs.autoxjs.BuildConfig;
import org.autojs.autoxjs.R;

import java.io.File;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.CoroutineScopeKt;
import kotlinx.coroutines.CoroutineStart;
import kotlinx.coroutines.Dispatchers;
import kotlinx.coroutines.channels.BufferOverflow;
import kotlinx.coroutines.flow.FlowCollector;
import kotlinx.coroutines.flow.FlowKt;
import kotlinx.coroutines.flow.MutableSharedFlow;
import kotlinx.coroutines.flow.SharedFlow;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;

/**
 * 由 Kotlin {@code object DevPlugin} 转换而来。
 *
 * <p>形态说明（转换规约 §2）：Kotlin object 的成员本来就是实例方法，故全部保留为实例方法，
 * 并保留 {@code public static final DevPlugin INSTANCE}，
 * 以便 {@code DevPlugin.INSTANCE.log(log)} 之类的既有 Java 调用点零改动。</p>
 *
 * <p>协程改造（转换规约 §3）：原本 25 个 {@code suspend fun} 全部改为阻塞实现，
 * 传输层客户端由 Ktor 改为 OkHttp（见 {@link WebSocketClient}），
 * 服务端仍使用 Ktor Netty（见 {@link WebSocketServer}）。</p>
 */
public final class DevPlugin {

    public static final DevPlugin INSTANCE = new DevPlugin();

    public static final int SERVER_PORT = 9317;

    private static final int CLIENT_VERSION = 2;

    private static final String TAG = "DevPlugin";

    private static final String TYPE_HELLO = "hello";

    private static final String TYPE_PING = "ping";

    private static final String TYPE_PONG = "pong";

    private static final String TYPE_CLOSE = "close";

    private static final String TYPE_BYTES_COMMAND = "bytes_command";

    private static final int maxRetry = 3;

    /**
     * 等价于 Ktor 客户端的 {@code connectTimeoutMillis} 默认值。
     */
    private static final long CONNECT_TIMEOUT_MILLIS = 10000L;

    /**
     * 等价于 Ktor 客户端的 {@code socketTimeoutMillis} 默认值（握手等待上限）。
     */
    private static final long HANDSHAKE_TIMEOUT_MILLIS = 10000L;

    static final Object COROUTINE_SUSPENDED = IntrinsicsKt.getCOROUTINE_SUSPENDED();

    /**
     * 连接状态监听器（Java 友好）。原实现只对外暴露 {@code SharedFlow<State>}，
     * Java 调用方用 {@link #addConnectStateListener(ConnectStateListener)} 订阅更方便。
     */
    public interface ConnectStateListener {

        void onConnectState(State state);
    }

    /**
     * WebSocket 会话抽象：屏蔽 Ktor 服务端会话与 OkHttp 客户端会话的差异。
     */
    public abstract static class Session {

        private static final int EVENT_TEXT = 0;

        private static final int EVENT_BINARY = 1;

        private static final int EVENT_CLOSED = 2;

        private final Object lock = new Object();

        private final List<Event> pending = new ArrayList<>();

        private Listener listener;

        public abstract boolean isActive();

        public abstract void sendText(String text);

        public abstract void close();

        public abstract void cancel();

        public final void setListener(Listener listener) {
            List<Event> events;
            synchronized (lock) {
                this.listener = listener;
                events = new ArrayList<>(pending);
                pending.clear();
            }
            for (Event event : events) {
                dispatch(listener, event);
            }
        }

        protected final void deliverText(String text) {
            deliver(new Event(EVENT_TEXT, text));
        }

        protected final void deliverBinary(byte[] bytes) {
            deliver(new Event(EVENT_BINARY, bytes));
        }

        protected final void deliverClosed(Throwable error) {
            deliver(new Event(EVENT_CLOSED, error));
        }

        private void deliver(Event event) {
            Listener current;
            synchronized (lock) {
                if (listener == null) {
                    // 监听器尚未注册（握手消息可能先于 Connection 建立到达），先缓存
                    pending.add(event);
                    return;
                }
                current = listener;
            }
            dispatch(current, event);
        }

        private static void dispatch(Listener listener, Event event) {
            if (listener == null) {
                return;
            }
            switch (event.kind) {
                case EVENT_TEXT:
                    listener.onText((String) event.payload);
                    break;
                case EVENT_BINARY:
                    listener.onBinary((byte[]) event.payload);
                    break;
                case EVENT_CLOSED:
                    listener.onClosed((Throwable) event.payload);
                    break;
                default:
                    break;
            }
        }

        public interface Listener {

            void onText(String text);

            void onBinary(byte[] bytes);

            void onClosed(Throwable error);
        }

        private static final class Event {

            private final int kind;

            private final Object payload;

            Event(int kind, Object payload) {
                this.kind = kind;
                this.payload = payload;
            }
        }
    }

    /**
     * 等价于 Kotlin {@code data class State(val state: Int, val e: Throwable? = null)}。
     */
    public static final class State {

        public static final int DISCONNECTED = 0;

        public static final int CONNECTING = 1;

        public static final int CONNECTED = 2;

        public static final int CONNECTION_FAILED = 3;

        public static final int RECONNECTING = 4;

        public static final int HANDSHAKE_TIMEOUT = 5;

        private final int state;

        private final Throwable e;

        public State(int state) {
            this(state, null);
        }

        public State(int state, Throwable e) {
            this.state = state;
            this.e = e;
        }

        public int getState() {
            return state;
        }

        public Throwable getE() {
            return e;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (other == null || getClass() != other.getClass()) {
                return false;
            }
            State otherState = (State) other;
            if (state != otherState.state) {
                return false;
            }
            return e != null ? e.equals(otherState.e) : otherState.e == null;
        }

        @Override
        public int hashCode() {
            int result = state;
            result = 31 * result + (e != null ? e.hashCode() : 0);
            return result;
        }

        @Override
        public String toString() {
            return "State(state=" + state + ", e=" + e + ")";
        }

        /**
         * 保留 Kotlin {@code companion object} 结构，成员以 static 暴露。
         */
        public static final class Companion {

            private Companion() {
            }

            public static final int DISCONNECTED = State.DISCONNECTED;

            public static final int CONNECTING = State.CONNECTING;

            public static final int CONNECTED = State.CONNECTED;

            public static final int CONNECTION_FAILED = State.CONNECTION_FAILED;

            public static final int RECONNECTING = State.RECONNECTING;

            public static final int HANDSHAKE_TIMEOUT = State.HANDSHAKE_TIMEOUT;
        }

        public static final Companion Companion = new Companion();
    }

    private final MutableSharedFlow<State> _connectState =
            kotlinx.coroutines.flow.SharedFlowKt.MutableSharedFlow(0, 0, BufferOverflow.SUSPEND);

    private final SharedFlow<State> connectState = FlowKt.asSharedFlow(_connectState);

    private final List<ConnectStateListener> connectStateListeners = new CopyOnWriteArrayList<>();

    private final Map<String, Bytes> bytesMap = new HashMap<>();

    private final Map<String, JsonObject> requiredBytesCommands = new HashMap<>();

    private volatile Connection connection;

    private DevPlugin() {
        // 等价于 Kotlin init { CoroutineScope(Dispatchers.IO).launch { collect() } }
        CoroutineScope scope = CoroutineScopeKt.CoroutineScope(Dispatchers.getIO());
        BuildersKt.launch(scope, Dispatchers.getIO(), CoroutineStart.DEFAULT, (coroutineScope, cont) -> {
            Object result = connectState.collect(new StateCollector(), cont);
            return result == COROUTINE_SUSPENDED ? result : Unit.INSTANCE;
        });
    }

    /**
     * 等价于 Kotlin {@code connectState.collect { ... }} 的收集器。
     */
    private final class StateCollector implements FlowCollector<State> {

        @Override
        public Object emit(State value, Continuation<? super Unit> $completion) {
            handleState(value);
            $completion.resumeWith(Unit.INSTANCE);
            return Unit.INSTANCE;
        }
    }

    /**
     * 等价于 Kotlin {@code private val gson get() = GsonBuilder()...create()}（每次访问新建一个 Gson）。
     */
    private static Gson gson() {
        return new GsonBuilder()
                .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
                .create();
    }

    private static final class ClientHolder {

        static final WebSocketClient INSTANCE = new WebSocketClient();
    }

    private static final class ServerHolder {

        static final WebSocketServer INSTANCE = new WebSocketServer();
    }

    private static final class ResponseHandlerHolder {

        static final DevPluginResponseHandler INSTANCE =
                new DevPluginResponseHandler(new File(GlobalAppContext.get().getCacheDir(), "remote_project"));
    }

    private static DevPluginResponseHandler responseHandler() {
        return ResponseHandlerHolder.INSTANCE;
    }

    public boolean isActive() {
        Connection current = connection;
        return current != null && current.isActive();
    }

    public boolean isUSBDebugServiceActive() {
        return ServerHolder.INSTANCE.isActive();
    }

    public SharedFlow<State> getConnectState() {
        return connectState;
    }

    public void addConnectStateListener(ConnectStateListener listener) {
        if (listener != null) {
            connectStateListeners.add(listener);
        }
    }

    public void removeConnectStateListener(ConnectStateListener listener) {
        if (listener != null) {
            connectStateListeners.remove(listener);
        }
    }

    /**
     * 等价于 Kotlin {@code suspend fun connect(url: String)}。
     */
    public void connect(String url) {
        emitState(new State(State.CONNECTING));
        try {
            final Connection[] holder = new Connection[1];
            ClientHolder.INSTANCE.connect(url, CONNECT_TIMEOUT_MILLIS, session -> {
                Connection newConnection = new Connection(session, url);
                holder[0] = newConnection;
                DevPlugin.INSTANCE.connection = newConnection;
                newConnection.init();
                return newConnection;
            });
            Connection newConnection = holder[0];
            if (newConnection == null) {
                throw new IOException("failed to connect: " + url);
            }
            if (!newConnection.awaitHandshake(HANDSHAKE_TIMEOUT_MILLIS)) {
                throw new SocketTimeoutException("handshake timeout");
            }
        } catch (Exception e) {
            emitState(new State(State.CONNECTION_FAILED, e));
            ClientHolder.INSTANCE.close();
            e.printStackTrace();
        }
    }

    /**
     * 等价于 Kotlin {@code fun log(log: String)}（实例方法，既有调用点 {@code DevPlugin.INSTANCE.log(log)} 保持可用）。
     */
    public void log(String log) {
        Connection current = connection;
        if (current != null) {
            current.log(log);
        }
    }

    /**
     * 等价于 Kotlin {@code suspend fun collect()}：订阅连接状态流并处理提示。
     */
    public void collect() {
        try {
            BuildersKt.<Unit>runBlocking(Dispatchers.getIO(), (scope, cont) -> {
                Object result = connectState.collect(new StateCollector(), cont);
                return result == COROUTINE_SUSPENDED ? result : Unit.INSTANCE;
            });
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void handleState(State state) {
        switch (state.getState()) {
            case State.CONNECTING:
                Log.d(TAG, "ConnectComputerSwitch: CONNECTING");
                GlobalAppContext.toast(R.string.text_connecting);
                break;
            case State.RECONNECTING:
                Log.d(TAG, "ConnectComputerSwitch: RECONNECTING");
                GlobalAppContext.toast(R.string.text_reconnecting);
                break;
            case State.CONNECTION_FAILED:
                Log.d(TAG, "ConnectComputerSwitch: CONNECTION_FAILED");
                GlobalAppContext.toast(true, R.string.text_connect_failed,
                        state.getE() != null ? state.getE().getLocalizedMessage() : "");
                if (state.getE() != null) {
                    state.getE().printStackTrace();
                }
                break;
            case State.HANDSHAKE_TIMEOUT:
                GlobalAppContext.toast(R.string.text_handshake_failed);
                break;
            default:
                break;
        }
    }

    /**
     * 等价于 Kotlin {@code suspend fun startUSBDebug()}。
     */
    public void startUSBDebug() {
        ServerHolder.INSTANCE.listen(SERVER_PORT, "/", "127.0.0.1", session -> {
            newConnection(session);
        });
    }

    /**
     * 等价于 Kotlin {@code suspend fun stopUSBDebug()}。
     */
    public void stopUSBDebug() {
        ServerHolder.INSTANCE.stop(0, 0);
    }

    /**
     * 等价于 Kotlin {@code suspend fun close()}。
     */
    public void close() {
        Connection current = connection;
        if (current != null) {
            current.close(null);
        }
    }

    /**
     * 等价于 Kotlin {@code suspend fun newConnection(session: WebSocketSession, serverUrl: String? = null)}。
     */
    public Connection newConnection(Session session, String serverUrl) {
        Connection newConnection = new Connection(session, serverUrl);
        this.connection = newConnection;
        newConnection.init();
        return newConnection;
    }

    /**
     * 等价于 Kotlin 默认参数 {@code serverUrl: String? = null}。
     */
    public Connection newConnection(Session session) {
        return newConnection(session, null);
    }

    /**
     * 等价于 Kotlin {@code suspend fun emitState(state: State)}。
     */
    public void emitState(State state) {
        for (ConnectStateListener listener : connectStateListeners) {
            try {
                listener.onConnectState(state);
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
        try {
            BuildersKt.<Unit>runBlocking(Dispatchers.getIO(), (scope, cont) -> {
                Object result = _connectState.emit(state, cont);
                return result == COROUTINE_SUSPENDED ? result : Unit.INSTANCE;
            });
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    /**
     * 等价于 Kotlin {@code class Connection}：一次 WebSocket 会话的生命周期管理。
     */
    public static final class Connection implements Session.Listener {

        private final Session session;

        private final String serverUrl;

        private volatile long lastPongId = -1L;

        private final CountDownLatch handshakeLatch = new CountDownLatch(1);

        private volatile boolean handshakeSucceeded = false;

        private volatile boolean handshakePending = true;

        public Connection(Session session, String serverUrl) {
            this.session = session;
            this.serverUrl = serverUrl;
        }

        public boolean isActive() {
            return session.isActive();
        }

        /**
         * 等价于 Kotlin {@code suspend fun init()}：发送 hello 并等待对端应答。
         *
         * <p>原实现是挂起等待；这里改为「发送 + 异步等待」，
         * 等待结果由 {@link #awaitHandshake(long)} 阻塞获取。</p>
         */
        public void init() {
            session.setListener(this);
            Message message = new Message(TYPE_HELLO, new Hello(
                    Build.BRAND + " " + Build.MODEL,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                    CLIENT_VERSION));
            session.sendText(gson().toJson(message));
        }

        /**
         * 等待握手结果，返回是否握手成功。
         */
        public boolean awaitHandshake(long timeoutMillis) throws InterruptedException {
            return handshakeLatch.await(timeoutMillis, TimeUnit.MILLISECONDS) && handshakeSucceeded;
        }

        @Override
        public void onText(String text) {
            if (handshakePending) {
                handshakePending = false;
                serveHello(text);
                return;
            }
            JsonElement element = JsonUtil.dispatchJson(text);
            if (element != null) {
                onJsonData(element);
            }
        }

        @Override
        public void onBinary(byte[] bytes) {
            String md5 = md5Hex(bytes);
            Bytes binary = new Bytes(md5, bytes);
            JsonObject command = DevPlugin.INSTANCE.requiredBytesCommands.remove(md5);
            if (command != null) {
                handleBytes(command, binary);
            } else {
                DevPlugin.INSTANCE.bytesMap.put(md5, binary);
            }
        }

        @Override
        public void onClosed(Throwable error) {
            Log.i(TAG, "onClose: " + (error == null ? null : error.getMessage()));
            if (error != null) {
                error.printStackTrace();
            }
            emitDisconnect(session, error);
        }

        /**
         * 等价于 Kotlin {@code private suspend fun onJsonData(element: JsonElement)}。
         */
        private void onJsonData(JsonElement element) {
            if (!element.isJsonObject()) {
                Log.w(TAG, "onSocketData: not json object: " + element);
                return;
            }
            try {
                JsonObject obj = element.getAsJsonObject();
                JsonElement type = obj.get("type");
                if (type == null) {
                    return;
                }
                if (!type.isJsonPrimitive()) {
                    return;
                }
                switch (type.getAsString()) {
                    case TYPE_PONG:
                        lastPongId = obj.get("data").getAsLong();
                        break;
                    case TYPE_CLOSE:
                        close(null);
                        break;
                    case TYPE_BYTES_COMMAND: {
                        String md5 = obj.get("md5").getAsString();
                        Bytes bytes = DevPlugin.INSTANCE.bytesMap.remove(md5);
                        if (bytes != null) {
                            handleBytes(obj, bytes);
                        } else {
                            DevPlugin.INSTANCE.requiredBytesCommands.put(md5, obj);
                        }
                        break;
                    }
                    default:
                        responseHandler().handle(obj);
                        break;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        /**
         * 等价于 Kotlin {@code private suspend fun serveHello(frame, ok, fail)}。
         */
        private void serveHello(String msg) {
            HelloResponse data = null;
            try {
                data = gson().fromJson(msg, HelloResponse.class);
            } catch (Exception e) {
                data = null;
            }
            Log.d(TAG, "serveHello: " + (data == null ? null : data.toString()));
            if (data != null) {
                String okData = data.versionCode() >= 11090 ? "ok" : "连接成功";
                if (TYPE_HELLO.equals(data.getType()) && okData.equals(data.getData())) {
                    onHandshakeSuccess(data);
                    return;
                }
            }
            onHandshakeTimeout();
        }

        private void onHandshakeSuccess(HelloResponse data) {
            handshakeSucceeded = true;
            handshakeLatch.countDown();
            emitState(new State(State.CONNECTED));
            if (data.versionCode() >= 11090) {
                startPing();
            }
        }

        /**
         * 等价于 Kotlin {@code private suspend fun onHandshakeTimeout()}。
         */
        private void onHandshakeTimeout() {
            Log.i(TAG, "onHandshakeTimeout");
            handshakeLatch.countDown();
            emitState(new State(State.HANDSHAKE_TIMEOUT));
            close(new SocketTimeoutException("handshake timeout"));
        }

        /**
         * 等价于 Kotlin {@code private suspend fun handleBytes(obj: JsonObject, bytes: Bytes)}。
         */
        private void handleBytes(JsonObject obj, Bytes bytes) {
            File projectDir = responseHandler().handleBytes1(obj, bytes);
            obj.getAsJsonObject("data").addProperty("dir", projectDir.getPath());
            responseHandler().handle(obj);
        }

        /**
         * 等价于 Kotlin {@code private suspend fun ping()}：每 10 秒发一次应用层 ping，
         * 10 秒内未收到对应 pong 则重连。{@code delay} 按规约 §3-B 换成 {@link Thread#sleep(long)}。
         */
        private void startPing() {
            Thread thread = new Thread(this::ping, "DevPlugin-ping");
            thread.setDaemon(true);
            thread.start();
        }

        private void ping() {
            while (true) {
                Log.d(TAG, "ping");
                long pingData = System.currentTimeMillis();
                Message ping = new Message(TYPE_PING, pingData);
                session.sendText(gson().toJson(ping));
                try {
                    Thread.sleep(10000L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                if (lastPongId != pingData) {
                    Log.d(TAG, "ping: " + lastPongId + " != " + pingData);
                    if (session.isActive()) {
                        reconnect();
                    }
                    break;
                }
            }
        }

        /**
         * 等价于 Kotlin {@code private suspend fun reconnect()}。
         */
        private void reconnect() {
            final String url = serverUrl;
            if (url == null) {
                return;
            }
            Log.i(TAG, "reconnect");
            emitDisconnect(session, null);
            boolean ok = false;
            for (int i = 0; i < maxRetry; i++) {
                emitState(new State(State.RECONNECTING));
                try {
                    final boolean[] connected = new boolean[]{false};
                    ClientHolder.INSTANCE.connect(url, CONNECT_TIMEOUT_MILLIS, session -> {
                        connected[0] = true;
                        DevPlugin.INSTANCE.newConnection(session, url);
                        return null;
                    });
                    ok = connected[0];
                } catch (Exception e) {
                    if (i == maxRetry - 1) {
                        emitState(new State(State.CONNECTION_FAILED, e));
                    }
                    ClientHolder.INSTANCE.close();
                    e.printStackTrace();
                }
                if (ok) {
                    break;
                }
            }
        }

        /**
         * 等价于 Kotlin {@code fun log(log: String)}。
         */
        public void log(String log) {
            if (!session.isActive()) {
                return;
            }
            Message data = new Message("log", new LogData(log));
            session.sendText(gson().toJson(data));
        }

        /**
         * 等价于 Kotlin {@code suspend fun close(reason: CloseReason = ..., e: Throwable? = null)}。
         */
        public void close(Throwable e) {
            Log.i(TAG, "close: ");
            if (e != null) {
                e.printStackTrace();
            }
            emitDisconnect(session, e);
        }

        /**
         * 等价于 Kotlin {@code private suspend fun emitDisconnect(session, e)}。
         */
        private void emitDisconnect(Session session, Throwable e) {
            emitState(new State(State.DISCONNECTED, e));
            if (session != null) {
                session.close();
                session.cancel();
            }
        }

        /**
         * 等价于 Kotlin {@code suspend fun emitState(state: State)}：只有当前连接才广播状态。
         */
        public void emitState(State state) {
            if (DevPlugin.INSTANCE.connection == this) {
                DevPlugin.INSTANCE.emitState(state);
            }
        }
    }

    /**
     * 等价于 Kotlin {@code bytes.toByteString(0, bytes.size).md5().hex()}（小写十六进制 MD5）。
     */
    static String md5Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] result = digest.digest(bytes);
            StringBuilder builder = new StringBuilder(result.length * 2);
            for (byte b : result) {
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) {
                    builder.append('0');
                }
                builder.append(hex);
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}

package com.cosninja.darts.network

import com.cosninja.darts.protocol.GameMessage
import com.cosninja.darts.protocol.GameMessageCodec
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/**
 * WebSocket LAN client used by Phone Controller mode to communicate with CosNinjaHostServer.
 */
class CosNinjaClient {

    sealed interface ConnectionState {
        data object Disconnected : ConnectionState
        data class Connecting(val host: String, val port: Int) : ConnectionState
        data class Connected(val host: String, val port: Int) : ConnectionState
        data class Error(val message: String) : ConnectionState
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<GameMessage>(extraBufferCapacity = 64)
    val incomingMessages: SharedFlow<GameMessage> = _incomingMessages.asSharedFlow()

    fun connect(host: String, port: Int) {
        disconnect()
        val cleanHost = host.trim()
        if (cleanHost.isEmpty() || port !in 1..65535) {
            _connectionState.value = ConnectionState.Error("無效的 IP 或連接埠")
            return
        }

        _connectionState.value = ConnectionState.Connecting(cleanHost, port)
        val request = Request.Builder()
            .url("ws://$cleanHost:$port/cosninja")
            .build()

        val ws = okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    _connectionState.value = ConnectionState.Connected(cleanHost, port)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val decoded = GameMessageCodec.decode(text) ?: return
                    _incomingMessages.tryEmit(decoded)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                    _connectionState.value = ConnectionState.Disconnected
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    _connectionState.value = ConnectionState.Disconnected
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _connectionState.value = ConnectionState.Error(t.message ?: "無法連線至主機")
                }
            }
        )
        webSocket = ws
    }

    fun send(message: GameMessage): Boolean {
        val ws = webSocket ?: return false
        return ws.send(GameMessageCodec.encode(message))
    }

    fun disconnect() {
        val existing = webSocket
        webSocket = null
        existing?.close(1000, "client_disconnect")
        _connectionState.value = ConnectionState.Disconnected
    }
}

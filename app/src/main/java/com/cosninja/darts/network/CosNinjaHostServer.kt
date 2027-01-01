package com.cosninja.darts.network

import android.util.Log
import com.cosninja.darts.model.GameRules
import com.cosninja.darts.protocol.GameMessage
import com.cosninja.darts.protocol.GameMessageCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Dual-protocol LAN Server running on the TV Host.
 * Automatically detects whether each incoming client speaks:
 * 1. RFC 6455 WebSocket (HTTP Upgrade handshake -> WebSocket text frames)
 * 2. Raw TCP NDJSON (newline-delimited JSON frames)
 */
class CosNinjaHostServer {

    sealed interface ServerEvent {
        data class ClientConnected(val clientId: String, val remoteAddress: String) : ServerEvent
        data class MessageReceived(val clientId: String, val message: GameMessage) : ServerEvent
        data class ClientDisconnected(val clientId: String) : ServerEvent
    }

    private enum class ClientTransport {
        WEBSOCKET,
        RAW_TCP
    }

    private class ClientSession(
        val id: String,
        val socket: Socket,
        val transport: ClientTransport,
        val output: OutputStream
    ) {
        val writeLock = Any()

        fun sendText(payload: String): Boolean {
            return runCatching {
                synchronized(writeLock) {
                    when (transport) {
                        ClientTransport.WEBSOCKET -> writeWebSocketFrame(output, 0x1, payload.toByteArray(Charsets.UTF_8))
                        ClientTransport.RAW_TCP -> {
                            output.write((payload + "\n").toByteArray(Charsets.UTF_8))
                            output.flush()
                        }
                    }
                }
                true
            }.getOrDefault(false)
        }

        fun sendPong(data: ByteArray) {
            runCatching {
                synchronized(writeLock) {
                    if (transport == ClientTransport.WEBSOCKET) {
                        writeWebSocketFrame(output, 0xA, data)
                    }
                }
            }
        }

        fun closeQuietly() {
            runCatching { socket.close() }
        }
    }

    private var scope: CoroutineScope? = null
    private var acceptJob: Job? = null
    private var serverSocket: ServerSocket? = null
    private val sessions = ConcurrentHashMap<String, ClientSession>()

    private val _events = MutableSharedFlow<ServerEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ServerEvent> = _events.asSharedFlow()

    private val _boundPort = MutableStateFlow<Int?>(null)
    val boundPort: StateFlow<Int?> = _boundPort.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun start(preferredPort: Int = GameRules.DEFAULT_PORT): Int? {
        stop()
        val server = runCatching { ServerSocket(preferredPort) }
            .recoverCatching { ServerSocket(0) }
            .getOrNull() ?: return null

        serverSocket = server
        val port = server.localPort
        _boundPort.value = port
        _isRunning.value = true

        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serverScope
        acceptJob = serverScope.launch {
            while (isActive && !server.isClosed) {
                val clientSocket = runCatching { server.accept() }.getOrNull() ?: break
                serverScope.launch {
                    handleClient(clientSocket)
                }
            }
        }
        return port
    }

    fun stop() {
        _isRunning.value = false
        _boundPort.value = null
        acceptJob?.cancel()
        acceptJob = null
        sessions.values.forEach { it.closeQuietly() }
        sessions.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope?.cancel()
        scope = null
    }

    fun sendTo(clientId: String, message: GameMessage) {
        val encoded = GameMessageCodec.encode(message)
        val session = sessions[clientId] ?: return
        scope?.launch(Dispatchers.IO) {
            if (!session.sendText(encoded)) {
                session.closeQuietly()
            }
        }
    }

    fun broadcast(message: GameMessage) {
        val encoded = GameMessageCodec.encode(message)
        val currentSessions = sessions.values.toList()
        scope?.launch(Dispatchers.IO) {
            currentSessions.forEach { session ->
                if (!session.sendText(encoded)) {
                    session.closeQuietly()
                }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        val clientId = UUID.randomUUID().toString().take(8)
        val remoteAddress = socket.inetAddress?.hostAddress ?: "unknown"
        try {
            socket.tcpNoDelay = true
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val firstLine = readLineUtf8(input) ?: return
            val session = if (firstLine.startsWith("GET ", ignoreCase = true)) {
                val headers = readHttpHeaders(input)
                val wsKey = headers["sec-websocket-key"] ?: return
                sendWebSocketHandshake(output, wsKey)
                ClientSession(clientId, socket, ClientTransport.WEBSOCKET, output)
            } else {
                ClientSession(clientId, socket, ClientTransport.RAW_TCP, output)
            }

            sessions[clientId] = session
            _events.tryEmit(ServerEvent.ClientConnected(clientId, remoteAddress))

            if (session.transport == ClientTransport.RAW_TCP) {
                dispatchRawLine(clientId, firstLine)
                while (!socket.isClosed) {
                    val line = readLineUtf8(input) ?: break
                    dispatchRawLine(clientId, line)
                }
            } else {
                readWebSocketLoop(session, input)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Client $clientId disconnected: ${e.message}")
        } finally {
            sessions.remove(clientId)?.closeQuietly()
            _events.tryEmit(ServerEvent.ClientDisconnected(clientId))
        }
    }

    private fun dispatchRawLine(clientId: String, rawJson: String) {
        val message = GameMessageCodec.decode(rawJson) ?: return
        _events.tryEmit(ServerEvent.MessageReceived(clientId, message))
    }

    private fun readHttpHeaders(input: InputStream): Map<String, String> {
        val headers = mutableMapOf<String, String>()
        while (true) {
            val line = readLineUtf8(input) ?: break
            if (line.isEmpty()) break
            val idx = line.indexOf(':')
            if (idx > 0) {
                val name = line.substring(0, idx).trim().lowercase()
                val value = line.substring(idx + 1).trim()
                headers[name] = value
            }
        }
        return headers
    }

    private fun sendWebSocketHandshake(output: OutputStream, key: String) {
        val acceptSeed = key.trim() + WS_GUID
        val sha1 = MessageDigest.getInstance("SHA-1").digest(acceptSeed.toByteArray(Charsets.US_ASCII))
        val acceptKey = encodeBase64(sha1)
        val response = buildString {
            append("HTTP/1.1 101 Switching Protocols\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Accept: ")
            append(acceptKey)
            append("\r\n\r\n")
        }
        output.write(response.toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    private fun readWebSocketLoop(session: ClientSession, input: InputStream) {
        while (!session.socket.isClosed) {
            val b0 = input.read()
            if (b0 == -1) break
            val b1 = input.read()
            if (b1 == -1) break

            val opcode = b0 and 0x0F
            val masked = (b1 and 0x80) != 0
            var payloadLen = (b1 and 0x7F).toLong()

            if (payloadLen == 126L) {
                val hi = input.read()
                val lo = input.read()
                if (hi == -1 || lo == -1) break
                payloadLen = ((hi shl 8) or lo).toLong()
            } else if (payloadLen == 127L) {
                var extended = 0L
                for (i in 0 until 8) {
                    val b = input.read()
                    if (b == -1) throw EOFException("Unexpected EOF in 64-bit WS length")
                    extended = (extended shl 8) or (b.toLong() and 0xFF)
                }
                payloadLen = extended
            }

            if (payloadLen > MAX_FRAME_BYTES) break

            val maskKey = if (masked) readFully(input, 4) else null
            val payload = readFully(input, payloadLen.toInt())
            if (maskKey != null) {
                for (i in payload.indices) {
                    payload[i] = (payload[i].toInt() xor maskKey[i % 4].toInt()).toByte()
                }
            }

            when (opcode) {
                0x1 -> { // Text frame
                    val text = payload.toString(Charsets.UTF_8)
                    dispatchRawLine(session.id, text)
                }
                0x8 -> break // Close frame
                0x9 -> session.sendPong(payload) // Ping -> Pong
                0xA -> Unit // Pong
            }
        }
    }

    private fun readLineUtf8(input: InputStream): String? {
        val baos = ByteArrayOutputStream()
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (sawAny) baos.toString(Charsets.UTF_8.name()) else null
            }
            sawAny = true
            if (b == '\n'.code) break
            if (b != '\r'.code) {
                baos.write(b)
            }
            if (baos.size() > MAX_FRAME_BYTES) break
        }
        return baos.toString(Charsets.UTF_8.name())
    }

    private fun readFully(input: InputStream, length: Int): ByteArray {
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(buf, offset, length - offset)
            if (read == -1) throw EOFException("Socket closed mid-frame")
            offset += read
        }
        return buf
    }

    companion object {
        private const val TAG = "CosNinjaServer"
        private const val WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        private const val MAX_FRAME_BYTES = 65_536

        private fun writeWebSocketFrame(output: OutputStream, opcode: Int, payload: ByteArray) {
            output.write(0x80 or (opcode and 0x0F))
            val len = payload.size
            when {
                len <= 125 -> output.write(len)
                len <= 65_535 -> {
                    output.write(126)
                    output.write((len shr 8) and 0xFF)
                    output.write(len and 0xFF)
                }
                else -> {
                    output.write(127)
                    val lenLong = len.toLong()
                    for (shift in 56 downTo 0 step 8) {
                        output.write(((lenLong shr shift) and 0xFF).toInt())
                    }
                }
            }
            output.write(payload)
            output.flush()
        }

        private const val BASE64_TABLE =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

        private fun encodeBase64(bytes: ByteArray): String {
            val out = StringBuilder(((bytes.size + 2) / 3) * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
                val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0

                out.append(BASE64_TABLE[(b0 shr 2) and 0x3F])
                out.append(BASE64_TABLE[((b0 shl 4) or (b1 shr 4)) and 0x3F])
                out.append(if (i + 1 < bytes.size) BASE64_TABLE[((b1 shl 2) or (b2 shr 6)) and 0x3F] else '=')
                out.append(if (i + 2 < bytes.size) BASE64_TABLE[b2 and 0x3F] else '=')
                i += 3
            }
            return out.toString()
        }
    }
}

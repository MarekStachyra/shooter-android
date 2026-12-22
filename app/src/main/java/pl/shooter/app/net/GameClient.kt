package pl.shooter.app.net

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/** Klient WebSocket serwera gry. Nie loguje treści wiadomości ani tokenów. */
class GameClient(private val url: String) {
    private val http = OkHttpClient.Builder().readTimeout(0, TimeUnit.MILLISECONDS).pingInterval(30, TimeUnit.SECONDS).build()
    private val _events = MutableSharedFlow<ServerEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ServerEvent> = _events.asSharedFlow()
    @Volatile private var ws: WebSocket? = null

    fun connect(idToken: String) {
        close()
        val request = Request.Builder().url(url).build()
        ws = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(Protocol.auth(idToken))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (webSocket === ws) Protocol.parse(text)?.let { _events.tryEmit(it) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = lost(webSocket)
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = lost(webSocket)
        })
    }

    private fun lost(webSocket: WebSocket) {
        if (webSocket === ws) {
            ws = null
            _events.tryEmit(ServerEvent.Closed)
        }
    }

    fun send(json: String): Boolean = ws?.send(json) ?: false

    val isOpen: Boolean get() = ws != null

    fun close() {
        val old = ws
        ws = null
        old?.close(1000, null)
    }
}

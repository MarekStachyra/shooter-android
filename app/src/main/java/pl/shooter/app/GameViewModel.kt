package pl.shooter.app

import android.app.Activity
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.shooter.app.auth.GoogleAuth
import pl.shooter.app.game.Msg
import pl.shooter.app.game.Screen
import pl.shooter.app.game.UiState
import pl.shooter.app.game.acceptInvite
import pl.shooter.app.game.backToLobby
import pl.shooter.app.game.declineInvite
import pl.shooter.app.game.reduce
import pl.shooter.app.game.toggle
import pl.shooter.app.net.GameClient
import pl.shooter.app.net.Protocol

class GameViewModel : ViewModel() {
    private val client = GameClient(BuildConfig.WS_URL)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { client.events.collect { e -> _state.update { reduce(it, e) } } }
        viewModelScope.launch {
            while (true) {
                delay(4 * 60_000L) // Gniazdo API Gateway wygasa po 10 min bezczynności
                if (client.isOpen) client.send(Protocol.ping())
            }
        }
    }

    fun signIn(activity: Activity) {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
            _state.update { it.copy(message = "brak_konfiguracji") }
            return
        }
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                val token = GoogleAuth.idToken(activity, BuildConfig.GOOGLE_WEB_CLIENT_ID)
                client.connect(token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                _state.update { it.copy(busy = false) } // użytkownik zamknął okno logowania
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, message = "google") }
            }
        }
    }

    fun setName(name: String) {
        _state.update { it.copy(busy = true) }
        client.send(Protocol.setName(name.trim()))
    }

    fun toggle(id: String) = _state.update { it.toggle(id) }

    fun startGame() {
        val sel = _state.value.selected
        if (sel.isNotEmpty()) client.send(Protocol.startGame(sel))
    }

    fun acceptInvite() {
        val inv = _state.value.invite ?: return
        client.send(Protocol.ready(inv.gameId))
        _state.update { it.acceptInvite() }
    }

    fun declineInvite() {
        val inv = _state.value.invite ?: return
        client.send(Protocol.decline(inv.gameId))
        _state.update { it.declineInvite() }
    }

    fun cancelWaiting() {
        _state.value.game?.let { client.send(Protocol.decline(it.gameId)) }
        _state.update { it.copy(screen = Screen.Lobby, game = null) }
    }

    fun fire(victim: String?) {
        val g = _state.value.game ?: return
        if (!g.myEliminated) client.send(Protocol.hit(g.gameId, victim))
    }

    fun backToLobby() = _state.update { it.backToLobby() }

    fun clearMessage() = _state.update { it.copy(message = null) }

    override fun onCleared() = client.close()
}

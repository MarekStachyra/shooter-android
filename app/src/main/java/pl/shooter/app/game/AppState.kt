package pl.shooter.app.game

import pl.shooter.app.net.Player
import pl.shooter.app.net.ServerEvent

enum class Screen { Login, Name, Lobby, Waiting, Playing, Result }

data class Invite(val gameId: String, val from: String, val players: List<Player>)

data class GameInfo(
    val gameId: String,
    val players: List<Player>,
    val alive: Set<String>,
    val ready: Int = 0,
    val total: Int = 0,
    val myEliminated: Boolean = false,
)

data class RoundResult(val winner: Player?, val iWon: Boolean)

/** Kody komunikatów (mapowane na polskie teksty w UI). */
object Msg {
    const val CANCELLED = "anulowana"
    const val CONNECTION = "polaczenie"
}

data class UiState(
    val screen: Screen = Screen.Login,
    val busy: Boolean = false,
    val myId: String? = null,
    val myName: String = "",
    val lobby: List<Player> = emptyList(),
    val selected: Set<String> = emptySet(),
    val invite: Invite? = null,
    val game: GameInfo? = null,
    val result: RoundResult? = null,
    val message: String? = null,
)

fun UiState.toggle(id: String): UiState {
    val ok = lobby.any { it.id == id && it.status == "lobby" }
    if (!ok) return this
    return copy(selected = if (id in selected) selected - id else selected + id)
}

fun UiState.acceptInvite(): UiState {
    val inv = invite ?: return this
    return copy(
        invite = null, screen = Screen.Waiting,
        game = GameInfo(inv.gameId, inv.players, inv.players.map { it.id }.toSet(), ready = 0, total = inv.players.size),
    )
}

fun UiState.declineInvite(): UiState = copy(invite = null)

fun reduce(s: UiState, e: ServerEvent): UiState = when (e) {
    is ServerEvent.Authed -> s.copy(myId = e.id, myName = e.name ?: s.myName, screen = Screen.Name, busy = false, message = null)
    is ServerEvent.Named -> s.copy(myName = e.name, screen = Screen.Lobby, busy = false, message = null)
    is ServerEvent.Lobby -> {
        val others = e.players.filter { it.id != s.myId }
        s.copy(lobby = others, selected = s.selected.filter { id -> others.any { it.id == id && it.status == "lobby" } }.toSet())
    }
    is ServerEvent.Invite ->
        if (s.screen == Screen.Lobby && s.invite == null) s.copy(invite = Invite(e.gameId, e.from, e.players)) else s
    is ServerEvent.Invited -> s.copy(
        screen = Screen.Waiting, selected = emptySet(), invite = null,
        game = GameInfo(e.gameId, e.players, e.players.map { it.id }.toSet(), ready = 1, total = e.players.size),
    )
    is ServerEvent.ReadyCount -> if (s.game?.gameId == e.gameId) s.copy(game = s.game.copy(ready = e.ready, total = e.total)) else s
    is ServerEvent.GameStart -> s.copy(
        screen = Screen.Playing, invite = null, message = null,
        game = GameInfo(e.gameId, e.players, e.players.map { it.id }.toSet(), total = e.players.size),
    )
    is ServerEvent.GameCancelled ->
        if (s.game?.gameId == e.gameId || s.invite?.gameId == e.gameId) {
            s.copy(screen = Screen.Lobby, game = null, invite = null, message = Msg.CANCELLED)
        } else s
    is ServerEvent.Eliminated -> s.game?.takeIf { it.gameId == e.gameId }?.let { g ->
        s.copy(game = g.copy(alive = g.alive - e.id, myEliminated = g.myEliminated || e.id == s.myId))
    } ?: s
    is ServerEvent.RoundOver -> if (s.game?.gameId == e.gameId) {
        s.copy(screen = Screen.Result, result = RoundResult(e.winner, e.winner?.id == s.myId))
    } else s
    is ServerEvent.Error -> when (e.code) {
        "auth", "inna_sesja" -> UiState(message = e.code)
        else -> s.copy(busy = false, message = e.code)
    }
    ServerEvent.Closed -> UiState(message = Msg.CONNECTION)
}

fun UiState.backToLobby(): UiState = copy(screen = Screen.Lobby, game = null, result = null, message = null)

package pl.shooter.app.net

import org.json.JSONArray
import org.json.JSONObject

data class Player(val id: String, val name: String, val status: String = "lobby")

/** Zdarzenia wysyłane przez serwer gry. */
sealed interface ServerEvent {
    data class Authed(val id: String, val name: String?) : ServerEvent
    data class Named(val name: String) : ServerEvent
    data class Lobby(val players: List<Player>) : ServerEvent
    data class Invite(val gameId: String, val from: String, val players: List<Player>) : ServerEvent
    data class Invited(val gameId: String, val players: List<Player>) : ServerEvent
    data class ReadyCount(val gameId: String, val ready: Int, val total: Int) : ServerEvent
    data class GameStart(val gameId: String, val players: List<Player>) : ServerEvent
    data class GameCancelled(val gameId: String, val reason: String) : ServerEvent
    data class Eliminated(val gameId: String, val id: String, val by: String?) : ServerEvent
    data class RoundOver(val gameId: String, val winner: Player?) : ServerEvent
    data class Error(val code: String) : ServerEvent
    data object Closed : ServerEvent
}

object Protocol {
    fun parse(text: String): ServerEvent? = try {
        val o = JSONObject(text)
        when (o.getString("type")) {
            "authed" -> ServerEvent.Authed(o.getString("id"), o.optStr("name"))
            "named" -> ServerEvent.Named(o.getString("name"))
            "lobby" -> ServerEvent.Lobby(players(o.getJSONArray("players")))
            "invite" -> ServerEvent.Invite(o.getString("gameId"), o.getString("from"), players(o.getJSONArray("players")))
            "invited" -> ServerEvent.Invited(o.getString("gameId"), players(o.getJSONArray("players")))
            "readyCount" -> ServerEvent.ReadyCount(o.getString("gameId"), o.getInt("ready"), o.getInt("total"))
            "gameStart" -> ServerEvent.GameStart(o.getString("gameId"), players(o.getJSONArray("players")))
            "gameCancelled" -> ServerEvent.GameCancelled(o.getString("gameId"), o.optString("reason"))
            "eliminated" -> ServerEvent.Eliminated(o.getString("gameId"), o.getString("id"), o.optStr("by"))
            "roundOver" -> ServerEvent.RoundOver(o.getString("gameId"), o.optJSONObject("winner")?.let { player(it) })
            "error" -> ServerEvent.Error(o.optString("code"))
            else -> null
        }
    } catch (e: Exception) {
        null
    }

    private fun JSONObject.optStr(key: String): String? = if (isNull(key) || !has(key)) null else getString(key)
    private fun player(o: JSONObject) = Player(o.getString("id"), o.getString("name"), o.optString("status", "lobby"))
    private fun players(a: JSONArray) = (0 until a.length()).map { player(a.getJSONObject(it)) }

    fun auth(token: String) = JSONObject().put("action", "auth").put("token", token).toString()
    fun setName(name: String) = JSONObject().put("action", "setName").put("name", name).toString()
    fun startGame(opponents: Collection<String>) =
        JSONObject().put("action", "startGame").put("opponents", JSONArray(opponents.toList())).toString()
    fun ready(gameId: String) = JSONObject().put("action", "ready").put("gameId", gameId).toString()
    fun decline(gameId: String) = JSONObject().put("action", "decline").put("gameId", gameId).toString()
    fun hit(gameId: String, victim: String?) =
        JSONObject().put("action", "hit").put("gameId", gameId).apply { if (victim != null) put("victim", victim) }.toString()
    fun ping() = JSONObject().put("action", "ping").toString()
}

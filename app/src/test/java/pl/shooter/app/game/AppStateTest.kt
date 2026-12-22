package pl.shooter.app.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.shooter.app.net.Player
import pl.shooter.app.net.Protocol
import pl.shooter.app.net.ServerEvent
import pl.shooter.app.vision.Box
import pl.shooter.app.vision.HitLogic

class AppStateTest {
    private val ala = Player("a", "Ala")
    private val olek = Player("o", "Olek")
    private val zosia = Player("z", "Zosia")

    private fun lobby(): UiState {
        var s = reduce(UiState(), ServerEvent.Authed("a", null))
        s = reduce(s, ServerEvent.Named("Ala"))
        return reduce(s, ServerEvent.Lobby(listOf(ala, olek, zosia.copy(status = "playing"))))
    }

    @Test fun logowanie_prowadzi_do_imienia_a_potem_lobby() {
        val s = reduce(UiState(), ServerEvent.Authed("a", "Ala"))
        assertEquals(Screen.Name, s.screen)
        assertEquals(Screen.Lobby, reduce(s, ServerEvent.Named("Ala")).screen)
    }

    @Test fun lobby_nie_zawiera_mnie() {
        assertEquals(listOf("o", "z"), lobby().lobby.map { it.id })
    }

    @Test fun nie_mozna_zaznaczyc_gracza_w_grze() {
        val s = lobby().toggle("z").toggle("o")
        assertEquals(setOf("o"), s.selected)
        assertEquals(emptySet<String>(), s.toggle("o").selected)
    }

    @Test fun zaproszenie_przyjete_prowadzi_do_oczekiwania() {
        var s = reduce(lobby(), ServerEvent.Invite("g1", "Olek", listOf(ala, olek)))
        assertEquals("g1", s.invite?.gameId)
        s = s.acceptInvite()
        assertEquals(Screen.Waiting, s.screen)
        assertNull(s.invite)
    }

    @Test fun pelny_przebieg_rundy() {
        var s = reduce(lobby(), ServerEvent.GameStart("g1", listOf(ala, olek, zosia)))
        assertEquals(Screen.Playing, s.screen)
        s = reduce(s, ServerEvent.Eliminated("g1", "o", "a"))
        assertEquals(setOf("a", "z"), s.game?.alive)
        assertFalse(s.game!!.myEliminated)
        s = reduce(s, ServerEvent.Eliminated("g1", "a", "z"))
        assertTrue(s.game!!.myEliminated)
        s = reduce(s, ServerEvent.RoundOver("g1", zosia))
        assertEquals(Screen.Result, s.screen)
        assertFalse(s.result!!.iWon)
        assertEquals(Screen.Lobby, s.backToLobby().screen)
    }

    @Test fun anulowanie_wraca_do_lobby() {
        val s = reduce(reduce(lobby(), ServerEvent.Invited("g1", listOf(ala, olek))), ServerEvent.GameCancelled("g1", "odrzucone"))
        assertEquals(Screen.Lobby, s.screen)
        assertEquals(Msg.CANCELLED, s.message)
    }

    @Test fun obce_zdarzenia_gry_sa_ignorowane() {
        val s = reduce(lobby(), ServerEvent.GameStart("g1", listOf(ala, olek)))
        assertEquals(s, reduce(s, ServerEvent.RoundOver("inna", olek)))
    }

    @Test fun zamkniecie_polaczenia_wraca_do_logowania() {
        val s = reduce(lobby(), ServerEvent.Closed)
        assertEquals(Screen.Login, s.screen)
        assertEquals(Msg.CONNECTION, s.message)
    }

    @Test fun protokol_parsuje_zdarzenia() {
        val e = Protocol.parse("""{"type":"roundOver","gameId":"g","winner":{"id":"a","name":"Ala"}}""")
        assertEquals(ServerEvent.RoundOver("g", Player("a", "Ala")), e)
        assertEquals(ServerEvent.Authed("a", null), Protocol.parse("""{"type":"authed","id":"a","name":null}"""))
        assertNull(Protocol.parse("nie json"))
        assertNull(Protocol.parse("""{"type":"nieznany"}"""))
    }

    @Test fun trafienie_w_celownik() {
        val srodek = Box(400f, 700f, 600f, 900f)
        assertTrue(HitLogic.isHit(listOf(srodek), 1000, 1600))
        val bok = Box(50f, 100f, 250f, 300f)
        assertFalse(HitLogic.isHit(listOf(bok), 1000, 1600))
        assertFalse(HitLogic.isHit(emptyList(), 1000, 1600))
        val duzy = Box(100f, 200f, 900f, 1400f) // środek kadru wewnątrz ramki
        assertTrue(HitLogic.isHit(listOf(duzy), 1000, 1600))
    }

    @Test fun trafienie_brzegi() {
        assertFalse(HitLogic.isHit(listOf(Box(0f, 0f, 10f, 10f)), 1000, 1600))
        // środek ramki tuż na granicy strefy 15% (dx = 150 px) — jeszcze trafienie
        assertTrue(HitLogic.isHit(listOf(Box(600f, 780f, 700f, 820f)), 1000, 1600))
        assertFalse(HitLogic.isHit(listOf(Box(660f, 780f, 760f, 820f)), 1000, 1600))
    }

    @Test fun protokol_brakujace_pola_i_null() {
        assertNull(Protocol.parse("""{"type":"eliminated","gameId":"g"}"""))
        assertEquals(ServerEvent.Eliminated("g", "o", null), Protocol.parse("""{"type":"eliminated","gameId":"g","id":"o","by":null}"""))
        assertEquals(ServerEvent.RoundOver("g", null), Protocol.parse("""{"type":"roundOver","gameId":"g","winner":null}"""))
    }

    @Test fun komunikaty_klienta_to_poprawny_json() {
        val ready = org.json.JSONObject(Protocol.ready("g1"))
        assertEquals("ready", ready.getString("action"))
        assertEquals("g1", ready.getString("gameId"))
        val hit = org.json.JSONObject(Protocol.hit("g1", null))
        assertFalse(hit.has("victim"))
        assertEquals("o", org.json.JSONObject(Protocol.hit("g1", "o")).getString("victim"))
    }
}

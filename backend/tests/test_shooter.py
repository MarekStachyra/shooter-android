import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "src"))
from shooter import Game  # noqa: E402
from stores import MemoryStore  # noqa: E402


class World:
    def __init__(self):
        self.store = MemoryStore()
        self.out = {}      # connId -> lista wiadomości
        self.dead = set()
        self.t = 1000
        self.n = 0

    def send(self, cid, msg):
        if cid in self.dead:
            return False
        self.out.setdefault(cid, []).append(msg)
        return True

    def call(self, cid, route, **body):
        Game(cid, self.store, self.send, lambda tok: tok if tok.startswith("u") else None,
             lambda: "g%d" % self._id(), lambda: self.t, lambda sub: sub).handle(route, body)

    def _id(self):
        self.n += 1
        return self.n

    def login(self, cid, user, name):
        self.call(cid, "auth", token=user)
        self.call(cid, "setName", name=name)

    def last(self, cid, typ):
        return [m for m in self.out.get(cid, []) if m["type"] == typ][-1:] or [None]


class ShooterTest(unittest.TestCase):
    def setUp(self):
        self.w = World()
        for i, n in enumerate(["Ala", "Olek", "Zosia"]):
            self.w.login("c%d" % i, "u%d" % i, n)

    def start(self, members=("u1", "u2")):
        self.w.call("c0", "startGame", opponents=list(members))
        gid = "g1"
        for i in range(1, len(members) + 1):
            self.w.call("c%d" % i, "ready", gameId=gid)
        return gid

    def test_zly_token(self):
        self.w.call("cx", "auth", token="zly")
        self.assertEqual(self.w.last("cx", "error")[0]["code"], "auth")

    def test_nazwa_walidacja(self):
        self.w.call("c0", "setName", name="x")
        self.assertEqual(self.w.last("c0", "error")[0]["code"], "imie")

    def test_lobby_pokazuje_graczy(self):
        ids = {p["name"] for p in self.w.last("c0", "lobby")[0]["players"]}
        self.assertEqual(ids, {"Ala", "Olek", "Zosia"})

    def test_gra_startuje_gdy_wszyscy_gotowi(self):
        self.w.call("c0", "startGame", opponents=["u1"])
        self.assertIsNotNone(self.w.last("c1", "invite")[0])
        self.assertIsNone(self.w.last("c0", "gameStart")[0])
        self.w.call("c1", "ready", gameId="g1")
        self.assertIsNotNone(self.w.last("c0", "gameStart")[0])
        self.assertIsNotNone(self.w.last("c1", "gameStart")[0])

    def test_odrzucenie_anuluje(self):
        self.w.call("c0", "startGame", opponents=["u1"])
        self.w.call("c1", "decline", gameId="g1")
        self.assertIsNotNone(self.w.last("c0", "gameCancelled")[0])
        self.assertEqual(self.w.store.get_player("u0")["status"], "lobby")

    def test_nie_mozna_zaprosic_zajetego(self):
        self.w.call("c0", "startGame", opponents=["u1"])
        self.w.call("c2", "startGame", opponents=["u1"])
        self.assertEqual(self.w.last("c2", "error")[0]["code"], "niedostepny")

    def test_trafienie_i_koniec_rundy_dla_dwoch(self):
        gid = self.start(("u1",))
        self.w.call("c0", "hit", gameId=gid)
        self.assertEqual(self.w.last("c1", "eliminated")[0]["id"], "u1")
        self.assertEqual(self.w.last("c0", "roundOver")[0]["winner"]["name"], "Ala")
        self.assertEqual(self.w.store.get_player("u1")["status"], "lobby")

    def test_trzech_graczy_runda_trwa_do_jednego(self):
        gid = self.start()
        self.w.call("c0", "hit", gameId=gid, victim="u1")
        self.assertIsNone(self.w.last("c0", "roundOver")[0])
        self.w.t += 1000
        self.w.call("c0", "hit", gameId=gid, victim="u2")
        self.assertEqual(self.w.last("c2", "roundOver")[0]["winner"]["id"], "u0")

    def test_trzech_wymaga_celu(self):
        gid = self.start()
        self.w.call("c0", "hit", gameId=gid)
        self.assertEqual(self.w.last("c0", "error")[0]["code"], "cel")

    def test_martwy_nie_strzela(self):
        gid = self.start()
        self.w.call("c0", "hit", gameId=gid, victim="u1")
        self.w.call("c1", "hit", gameId=gid, victim="u2")
        self.assertEqual(self.w.last("c1", "error")[0]["code"], "martwy")

    def test_limit_tempa_strzalow(self):
        gid = self.start()
        self.w.call("c0", "hit", gameId=gid, victim="u1")
        self.w.call("c0", "hit", gameId=gid, victim="u2")
        self.assertEqual(self.w.last("c0", "error")[0]["code"], "za_szybko")

    def test_rozlaczenie_w_grze_eliminuje(self):
        gid = self.start(("u1",))
        self.w.call("c1", "$disconnect")
        self.assertEqual(self.w.last("c0", "roundOver")[0]["winner"]["id"], "u0")

    def test_rozlaczenie_przed_startem_anuluje(self):
        self.w.call("c0", "startGame", opponents=["u1"])
        self.w.call("c1", "$disconnect")
        self.assertIsNotNone(self.w.last("c0", "gameCancelled")[0])

    def test_ponowne_logowanie_w_grze_eliminuje(self):
        gid = self.start(("u1",))
        self.w.call("c9", "auth", token="u1")  # ten sam gracz, nowe połączenie
        self.assertEqual(self.w.last("c0", "roundOver")[0]["winner"]["id"], "u0")
        self.assertEqual(self.w.store.get_player("u1")["status"], "lobby")

    def test_ponowne_logowanie_przed_startem_anuluje(self):
        self.w.call("c0", "startGame", opponents=["u1"])
        self.w.call("c9", "auth", token="u0")
        self.assertIsNotNone(self.w.last("c1", "gameCancelled")[0])

    def test_zmiana_imienia_w_grze_nie_wraca_do_lobby(self):
        self.start(("u1",))
        self.w.call("c0", "setName", name="Nowe")
        self.assertEqual(self.w.last("c0", "error")[0]["code"], "zajety")
        self.assertEqual(self.w.store.get_player("u0")["status"], "playing")

    def test_zaproszenie_zajetego_gracza_przez_drugiego_nie_dubluje(self):
        self.w.call("c0", "startGame", opponents=["u1"])
        self.w.call("c2", "startGame", opponents=["u1"])
        self.assertEqual(self.w.store.get_player("u2")["status"], "lobby")
        self.assertEqual(self.w.store.get_player("u1")["gameId"], "g1")

    def test_przeciwnicy_zle_typy(self):
        self.w.call("c0", "startGame", opponents=[["u1"]])
        self.assertEqual(self.w.last("c0", "error")[0]["code"], "przeciwnicy")

    def test_publiczne_id_to_nie_sub_google(self):
        w = World()
        w.call("c0", "auth", token="u0")
        self.assertNotEqual(Game("x", w.store, w.send, lambda t: t, lambda: "g", lambda: 0).new_pid("u0"), "u0")


if __name__ == "__main__":
    unittest.main()

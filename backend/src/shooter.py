"""Logika gry (lobby, zaproszenia, strzały). Niezależna od AWS: Store i Sender są wstrzykiwane."""
import json
import re
import time
import uuid

MAX_PLAYERS = 8
SHOT_COOLDOWN_MS = 800
NAME_RE = re.compile(r"^[^\x00-\x1f\x7f<>]{2,20}$")
TTL_S = 6 * 3600
PLAYER_TTL_S = 7 * 24 * 3600


class Game:
    def __init__(self, s, store, send, verify, new_id, now_ms=lambda: int(time.time() * 1000), new_pid=None):
        self.store, self._send, self.verify, self.new_id, self.now_ms = store, send, verify, new_id, now_ms
        self.new_pid = new_pid or (lambda sub: uuid.uuid4().hex)
        self.conn = s

    # ---- pomocnicze ----
    def send_to(self, sub, msg):
        p = self.store.get_player(sub)
        if p and p.get("connId"):
            if not self._send(p["connId"], msg):
                self.store.update_player(sub, connId=None, status="offline")

    def err(self, code):
        self._send(self.conn, {"type": "error", "code": code})

    def lobby_players(self):
        return [p for p in self.store.scan_players() if p.get("connId") and p.get("name") and p.get("status") in ("lobby", "invited", "playing")]

    def broadcast_lobby(self):
        ps = self.lobby_players()
        msg = {"type": "lobby", "players": [{"id": p["sub"], "name": p["name"], "status": p["status"]} for p in ps]}
        for p in ps:
            if p["status"] == "lobby" and not self._send(p["connId"], msg):
                self.store.update_player(p["sub"], connId=None, status="offline")

    def names(self, subs):
        out = []
        for s in subs:
            p = self.store.get_player(s) or {}
            out.append({"id": s, "name": p.get("name", "?")})
        return out

    def me(self):
        sub = self.store.get_conn(self.conn)
        return sub

    # ---- trasy ----
    def on_disconnect(self):
        sub = self.store.get_conn(self.conn)
        self.store.del_conn(self.conn)
        if not sub:
            return
        p = self.store.get_player(sub)
        if not p or p.get("connId") != self.conn:
            return
        self.store.update_player(sub, connId=None, status="offline")
        if p.get("gameId"):
            self._leave_game(sub, p["gameId"])
        self.broadcast_lobby()

    def auth(self, body):
        gsub = self.verify(str(body.get("token", "")))
        if not gsub:
            return self.err("auth")
        sub = self.store.get_pid(gsub)
        if not sub:
            sub = self.new_pid(gsub)
            self.store.put_pid(gsub, sub, self.now_ms() // 1000 + PLAYER_TTL_S)
        old = self.store.get_player(sub)
        if old and old.get("connId") and old["connId"] != self.conn:
            self._send(old["connId"], {"type": "error", "code": "inna_sesja"})
            self.store.del_conn(old["connId"])
        if old and old.get("gameId"):
            self._leave_game(sub, old["gameId"])
        self.store.put_conn(self.conn, sub, self.now_ms() // 1000 + TTL_S)
        self.store.update_player(sub, connId=self.conn, status="lobby", gameId=None, ttl=self.now_ms() // 1000 + PLAYER_TTL_S)
        name = (old or {}).get("name")
        self._send(self.conn, {"type": "authed", "id": sub, "name": name})
        if name:
            self.broadcast_lobby()

    def _leave_game(self, sub, gid):
        """Gracz opuścił grę (rozłączenie / ponowne logowanie): pending -> anulowana, active -> eliminacja."""
        g = self.store.get_game(gid)
        if g and g["state"] == "pending":
            self.cancel(gid, "rozlaczenie")
        elif g and g["state"] == "active":
            self.eliminate(gid, sub, None)

    def set_name(self, body):
        sub = self.me()
        if not sub:
            return self.err("auth")
        name = str(body.get("name", "")).strip()
        if not NAME_RE.match(name):
            return self.err("imie")
        p = self.store.get_player(sub) or {}
        if p.get("status") not in (None, "lobby", "offline"):
            return self.err("zajety")
        self.store.update_player(sub, name=name, status="lobby")
        self._send(self.conn, {"type": "named", "name": name})
        self.broadcast_lobby()

    def start_game(self, body):
        sub = self.me()
        me = self.store.get_player(sub) if sub else None
        if not me or not me.get("name"):
            return self.err("auth")
        if me.get("status") != "lobby":
            return self.err("zajety")
        opp = body.get("opponents")
        if (not isinstance(opp, list) or not all(isinstance(o, str) for o in opp)
                or not (1 <= len(opp) <= MAX_PLAYERS - 1) or len(set(opp)) != len(opp) or sub in opp):
            return self.err("przeciwnicy")
        for o in opp:
            p = self.store.get_player(o) if isinstance(o, str) else None
            if not p or not p.get("connId") or p.get("status") != "lobby":
                return self.err("niedostepny")
        gid = self.new_id()
        members = [sub] + opp
        claimed = []
        for m in members:  # atomowo: gracz może być w jednej grze naraz
            if not self.store.claim_player(m, gid):
                for c in claimed:
                    self.store.update_player(c, status="lobby", gameId=None)
                return self.err("niedostepny")
            claimed.append(m)
        self.store.create_game(gid, members, creator=sub, ttl=self.now_ms() // 1000 + TTL_S)
        self.store.set_ready(gid, sub)
        for o in opp:
            self.send_to(o, {"type": "invite", "gameId": gid, "from": me["name"], "players": self.names(members)})
        self._send(self.conn, {"type": "invited", "gameId": gid, "players": self.names(members)})
        self.broadcast_lobby()

    def _my_game(self, body, states):
        sub = self.me()
        gid = str(body.get("gameId", ""))
        g = self.store.get_game(gid) if sub and gid else None
        if not g or sub not in g["players"] or g["state"] not in states:
            self.err("gra")
            return None, None, None
        return sub, gid, g

    def ready(self, body):
        sub, gid, g = self._my_game(body, ("pending",))
        if not g:
            return
        g = self.store.set_ready(gid, sub)
        if all(v["ready"] for v in g["players"].values()):
            if not self.store.transition(gid, "pending", "active"):
                return
            for m in g["players"]:
                self.store.update_player(m, status="playing")
            msg = {"type": "gameStart", "gameId": gid, "players": self.names(g["players"])}
            for m in g["players"]:
                self.send_to(m, msg)
        else:
            for m in g["players"]:
                self.send_to(m, {"type": "readyCount", "gameId": gid, "ready": sum(v["ready"] for v in g["players"].values()), "total": len(g["players"])})

    def decline(self, body):
        sub, gid, g = self._my_game(body, ("pending",))
        if g:
            self.cancel(gid, "odrzucone")

    def cancel(self, gid, reason):
        g = self.store.get_game(gid)
        if not g or g["state"] == "over":
            return
        if not self.store.transition(gid, g["state"], "over"):
            return
        for m in g["players"]:
            p = self.store.get_player(m)
            if p and p.get("gameId") == gid:
                self.store.update_player(m, status="lobby" if p.get("connId") else "offline", gameId=None)
            self.send_to(m, {"type": "gameCancelled", "gameId": gid, "reason": reason})
        self.broadcast_lobby()

    def hit(self, body):
        sub, gid, g = self._my_game(body, ("active",))
        if not g:
            return
        victim = body.get("victim")
        alive = [s for s, v in g["players"].items() if v["alive"]]
        if sub not in alive:
            return self.err("martwy")
        others = [s for s in alive if s != sub]
        if victim is None and len(others) == 1:
            victim = others[0]
        if victim not in others:
            return self.err("cel")
        if not self.store.try_shoot(sub, self.now_ms(), SHOT_COOLDOWN_MS):
            return self.err("za_szybko")
        self.eliminate(gid, victim, sub)

    def eliminate(self, gid, victim, by):
        g = self.store.kill(gid, victim)
        if not g:
            return
        msg = {"type": "eliminated", "gameId": gid, "id": victim, "by": by}
        for m in g["players"]:
            self.send_to(m, msg)
        alive = [s for s, v in g["players"].items() if v["alive"]]
        if len(alive) <= 1:
            if not self.store.transition(gid, "active", "over"):
                return
            winner = self.names(alive)[0] if alive else None
            for m in g["players"]:
                p = self.store.get_player(m)
                self.store.update_player(m, status="lobby" if p and p.get("connId") else "offline", gameId=None)
                self.send_to(m, {"type": "roundOver", "gameId": gid, "winner": winner})
            self.broadcast_lobby()

    def handle(self, route, body):
        if route == "$disconnect":
            return self.on_disconnect()
        if route == "$connect":
            return
        table = {"auth": self.auth, "setName": self.set_name, "startGame": self.start_game, "ready": self.ready,
                 "decline": self.decline, "hit": self.hit, "ping": lambda b: self._send(self.conn, {"type": "pong"})}
        fn = table.get(route)
        if not fn:
            return self.err("trasa")
        try:
            fn(body)
        except Exception:  # nie zrywaj klienta ciszą; szczegółów (dane graczy) nie logujemy
            self.err("serwer")
            raise


def parse_body(raw):
    try:
        b = json.loads(raw or "{}")
        return b if isinstance(b, dict) else {}
    except ValueError:
        return {}

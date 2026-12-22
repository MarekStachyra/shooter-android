"""Magazyny stanu: DynamoDB (produkcja) i pamięć (testy)."""
import time


class MemoryStore:
    def __init__(self):
        self.players, self.conns, self.games, self.pids = {}, {}, {}, {}

    def get_player(self, sub):
        p = self.players.get(sub)
        return dict(p, sub=sub) if p else None

    def update_player(self, sub, **kw):
        self.players.setdefault(sub, {}).update(kw)

    def scan_players(self):
        return [dict(v, sub=k) for k, v in self.players.items()]

    def get_pid(self, gsub):
        return self.pids.get(gsub)

    def put_pid(self, gsub, pid, ttl):
        self.pids[gsub] = pid

    def claim_player(self, sub, gid):
        p = self.players.get(sub)
        if not p or not p.get("connId") or p.get("status") != "lobby":
            return False
        p.update(status="invited", gameId=gid)
        return True

    def transition(self, gid, frm, to):
        g = self.games.get(gid)
        if not g or g["state"] != frm:
            return False
        g["state"] = to
        return True

    def put_conn(self, cid, sub, ttl):
        self.conns[cid] = sub

    def get_conn(self, cid):
        return self.conns.get(cid)

    def del_conn(self, cid):
        self.conns.pop(cid, None)

    def create_game(self, gid, members, creator, ttl):
        self.games[gid] = {"state": "pending", "creator": creator,
                           "players": {m: {"ready": False, "alive": True} for m in members}}

    def get_game(self, gid):
        g = self.games.get(gid)
        return {"state": g["state"], "creator": g["creator"], "players": {k: dict(v) for k, v in g["players"].items()}} if g else None

    def set_ready(self, gid, sub):
        self.games[gid]["players"][sub]["ready"] = True
        return self.get_game(gid)

    def set_state(self, gid, state):
        self.games[gid]["state"] = state

    def kill(self, gid, victim):
        g = self.games.get(gid)
        if not g or g["state"] != "active" or not g["players"].get(victim, {}).get("alive"):
            return None
        g["players"][victim]["alive"] = False
        return self.get_game(gid)

    def try_shoot(self, sub, now_ms, cooldown):
        p = self.players.setdefault(sub, {})
        if p.get("lastShot", 0) + cooldown > now_ms:
            return False
        p["lastShot"] = now_ms
        return True


class DynamoStore:
    def __init__(self, table):
        self.t = table

    @staticmethod
    def _clean(item):
        return {k: v for k, v in item.items() if v is not None}

    def get_player(self, sub):
        it = self.t.get_item(Key={"pk": "P#" + sub}, ConsistentRead=True).get("Item")
        if not it:
            return None
        it["sub"] = sub
        return it

    def update_player(self, sub, **kw):
        sets, removes, names, values = [], [], {}, {}
        for i, (k, v) in enumerate(kw.items()):
            names["#k%d" % i] = k
            if v is None:
                removes.append("#k%d" % i)
            else:
                sets.append("#k%d = :v%d" % (i, i))
                values[":v%d" % i] = v
        expr = ("SET " + ", ".join(sets) if sets else "") + (" REMOVE " + ", ".join(removes) if removes else "")
        args = {"Key": {"pk": "P#" + sub}, "UpdateExpression": expr.strip(), "ExpressionAttributeNames": names}
        if values:
            args["ExpressionAttributeValues"] = values
        self.t.update_item(**args)

    def scan_players(self):
        out, kw = [], {"FilterExpression": "begins_with(pk, :p)", "ExpressionAttributeValues": {":p": "P#"}}
        while True:
            r = self.t.scan(**kw)
            for it in r["Items"]:
                it["sub"] = it["pk"][2:]
                out.append(it)
            if "LastEvaluatedKey" not in r:
                return out
            kw["ExclusiveStartKey"] = r["LastEvaluatedKey"]

    def get_pid(self, gsub):
        it = self.t.get_item(Key={"pk": "S#" + gsub}, ConsistentRead=True).get("Item")
        return it["pid"] if it else None

    def put_pid(self, gsub, pid, ttl):
        self.t.put_item(Item={"pk": "S#" + gsub, "pid": pid, "ttl": ttl})

    def claim_player(self, sub, gid):
        try:
            self.t.update_item(Key={"pk": "P#" + sub}, UpdateExpression="SET #st = :i, gameId = :g",
                               ConditionExpression="#st = :l AND attribute_exists(connId)",
                               ExpressionAttributeNames={"#st": "status"},
                               ExpressionAttributeValues={":i": "invited", ":l": "lobby", ":g": gid})
            return True
        except self.t.meta.client.exceptions.ConditionalCheckFailedException:
            return False

    def transition(self, gid, frm, to):
        try:
            self.t.update_item(Key={"pk": "G#" + gid}, UpdateExpression="SET #st = :to",
                               ConditionExpression="#st = :frm", ExpressionAttributeNames={"#st": "state"},
                               ExpressionAttributeValues={":to": to, ":frm": frm})
            return True
        except self.t.meta.client.exceptions.ConditionalCheckFailedException:
            return False

    def put_conn(self, cid, sub, ttl):
        self.t.put_item(Item={"pk": "C#" + cid, "sub": sub, "ttl": ttl})

    def get_conn(self, cid):
        it = self.t.get_item(Key={"pk": "C#" + cid}, ConsistentRead=True).get("Item")
        return it["sub"] if it else None

    def del_conn(self, cid):
        self.t.delete_item(Key={"pk": "C#" + cid})

    def create_game(self, gid, members, creator, ttl):
        self.t.put_item(Item={"pk": "G#" + gid, "state": "pending", "creator": creator, "ttl": ttl,
                              "players": {m: {"ready": False, "alive": True} for m in members}})

    def get_game(self, gid):
        it = self.t.get_item(Key={"pk": "G#" + gid}, ConsistentRead=True).get("Item")
        return {"state": it["state"], "creator": it["creator"], "players": it["players"]} if it else None

    def set_ready(self, gid, sub):
        self.t.update_item(Key={"pk": "G#" + gid}, UpdateExpression="SET players.#s.ready = :t",
                           ConditionExpression="attribute_exists(pk)", ExpressionAttributeNames={"#s": sub},
                           ExpressionAttributeValues={":t": True})
        return self.get_game(gid)

    def set_state(self, gid, state):
        self.t.update_item(Key={"pk": "G#" + gid}, UpdateExpression="SET #st = :s",
                           ExpressionAttributeNames={"#st": "state"}, ExpressionAttributeValues={":s": state})

    def kill(self, gid, victim):
        try:
            self.t.update_item(Key={"pk": "G#" + gid}, UpdateExpression="SET players.#v.alive = :f",
                               ConditionExpression="#st = :a AND players.#v.alive = :t",
                               ExpressionAttributeNames={"#v": victim, "#st": "state"},
                               ExpressionAttributeValues={":f": False, ":t": True, ":a": "active"})
        except self.t.meta.client.exceptions.ConditionalCheckFailedException:
            return None
        return self.get_game(gid)

    def try_shoot(self, sub, now_ms, cooldown):
        try:
            self.t.update_item(Key={"pk": "P#" + sub}, UpdateExpression="SET lastShot = :n",
                               ConditionExpression="attribute_not_exists(lastShot) OR lastShot <= :lim",
                               ExpressionAttributeValues={":n": now_ms, ":lim": now_ms - cooldown})
            return True
        except self.t.meta.client.exceptions.ConditionalCheckFailedException:
            return False

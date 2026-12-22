import json
import os
import urllib.parse
import urllib.request
import uuid
from decimal import Decimal

import boto3
from botocore.exceptions import ClientError

from shooter import Game, parse_body
from stores import DynamoStore

_table = boto3.resource("dynamodb").Table(os.environ["TABLE"])
_api = None


def _client():
    global _api
    if _api is None:
        _api = boto3.client("apigatewaymanagementapi", endpoint_url=os.environ["API_ENDPOINT"])
    return _api


def _enc(o):
    if isinstance(o, Decimal):
        return int(o)
    raise TypeError


def send(conn_id, msg):
    try:
        _client().post_to_connection(ConnectionId=conn_id, Data=json.dumps(msg, default=_enc).encode())
        return True
    except ClientError as e:
        if e.response["Error"]["Code"] in ("GoneException", "410"):
            return False
        raise


def verify_google(token):
    """Zwraca `sub` konta Google, jeśli token jest ważny i wydany dla naszej aplikacji."""
    client_id = os.environ.get("GOOGLE_CLIENT_ID", "")
    if not client_id or not token or len(token) > 4096:
        return None
    try:
        url = "https://oauth2.googleapis.com/tokeninfo?" + urllib.parse.urlencode({"id_token": token})
        with urllib.request.urlopen(url, timeout=5) as r:
            d = json.load(r)
    except Exception:
        return None
    if d.get("aud") != client_id or d.get("iss") not in ("accounts.google.com", "https://accounts.google.com"):
        return None
    return d.get("sub")


def lambda_handler(event, _ctx):
    rc = event["requestContext"]
    g = Game(rc["connectionId"], DynamoStore(_table), send, verify_google, lambda: uuid.uuid4().hex[:12])
    try:
        g.handle(rc["routeKey"], parse_body(event.get("body")))
    except Exception:
        print("błąd obsługi trasy", rc["routeKey"])  # bez treści wiadomości i danych graczy
    return {"statusCode": 200}

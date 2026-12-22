import json
import os
import uuid
from decimal import Decimal

import boto3
from botocore.exceptions import ClientError

from auth import verify_token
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


def lambda_handler(event, _ctx):
    rc = event["requestContext"]
    g = Game(rc["connectionId"], DynamoStore(_table), send, verify_token, lambda: uuid.uuid4().hex[:12])
    try:
        g.handle(rc["routeKey"], parse_body(event.get("body")))
    except Exception:
        print("błąd obsługi trasy", rc["routeKey"])  # bez treści wiadomości i danych graczy
    return {"statusCode": 200}

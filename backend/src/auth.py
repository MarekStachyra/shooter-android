import base64
import json
import os
import urllib.request


def verify_token(token, urlopen=urllib.request.urlopen):
    """Zwraca `sub` użytkownika Cognito, jeśli token dostępu jest ważny (sprawdza to Cognito: userInfo)
    i został wydany dla klienta tej aplikacji. Tylko biblioteka standardowa."""
    domain, client_id = os.environ.get("COGNITO_DOMAIN", ""), os.environ.get("COGNITO_CLIENT_ID", "")
    if not domain or not client_id or not token or len(token) > 4096 or token.count(".") != 2:
        return None
    try:
        req = urllib.request.Request("https://%s/oauth2/userInfo" % domain, headers={"Authorization": "Bearer " + token})
        with urlopen(req, timeout=5) as r:
            info = json.load(r)
        payload = token.split(".")[1]
        claims = json.loads(base64.urlsafe_b64decode(payload + "=" * (-len(payload) % 4)))
    except Exception:
        return None
    if claims.get("client_id") != client_id or claims.get("token_use") != "access":
        return None
    sub = info.get("sub")
    return sub if isinstance(sub, str) and sub else None

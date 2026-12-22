import base64
import io
import json
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "src"))
os.environ.update(COGNITO_DOMAIN="d.example.com", COGNITO_CLIENT_ID="cid")
from auth import verify_token  # noqa: E402


def jwt(**claims):
    b = lambda o: base64.urlsafe_b64encode(json.dumps(o).encode()).decode().rstrip("=")
    return "%s.%s.sig" % (b({"alg": "RS256"}), b(claims))


def opener(info):
    def f(req, timeout):
        if info is None:
            raise OSError("401")
        assert req.headers["Authorization"].startswith("Bearer ")
        return io.BytesIO(json.dumps(info).encode())
    return f


class AuthTest(unittest.TestCase):
    good = dict(client_id="cid", token_use="access")

    def test_poprawny_token(self):
        self.assertEqual(verify_token(jwt(**self.good), opener({"sub": "abc"})), "abc")

    def test_token_innego_klienta(self):
        self.assertIsNone(verify_token(jwt(client_id="inny", token_use="access"), opener({"sub": "abc"})))

    def test_id_token_zamiast_dostepu(self):
        self.assertIsNone(verify_token(jwt(client_id="cid", token_use="id"), opener({"sub": "abc"})))

    def test_cognito_odrzuca(self):
        self.assertIsNone(verify_token(jwt(**self.good), opener(None)))

    def test_smieci(self):
        self.assertIsNone(verify_token("nie-jwt", opener({"sub": "abc"})))
        self.assertIsNone(verify_token("", opener({"sub": "abc"})))
        self.assertIsNone(verify_token(jwt(**self.good), opener({"brak": "sub"})))

    def test_uszkodzony_payload(self):
        self.assertIsNone(verify_token("aaa.%%%.ccc", opener({"sub": "abc"})))
        self.assertIsNone(verify_token("aaa.bm90LWpzb24.ccc", opener({"sub": "abc"})))

    def test_za_dlugi_token(self):
        self.assertIsNone(verify_token(jwt(**self.good) + "a" * 5000, opener({"sub": "abc"})))

    def test_brak_token_use_lub_sub_nie_string(self):
        self.assertIsNone(verify_token(jwt(client_id="cid"), opener({"sub": "abc"})))
        self.assertIsNone(verify_token(jwt(**self.good), opener({"sub": 123})))

    def test_bez_domeny(self):
        os.environ["COGNITO_DOMAIN"] = ""
        try:
            self.assertIsNone(verify_token(jwt(**self.good), opener({"sub": "abc"})))
        finally:
            os.environ["COGNITO_DOMAIN"] = "d.example.com"

    def test_bez_konfiguracji(self):
        os.environ["COGNITO_CLIENT_ID"] = ""
        try:
            self.assertIsNone(verify_token(jwt(**self.good), opener({"sub": "abc"})))
        finally:
            os.environ["COGNITO_CLIENT_ID"] = "cid"


if __name__ == "__main__":
    unittest.main()

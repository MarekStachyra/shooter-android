# shooter-android

Aplikacja na Androida (Kotlin, Jetpack Compose). Opis do uzupełnienia.

Zasady pracy i automatyzacja: `CLAUDE.md`, `.claude/`. Zadania: `docs/backlog.md`. Kontekst: `log_claude.md`.

## Shooter — laserowa gra na telefony
Logowanie Google → imię → lobby → zaznacz rywali i „Gra” → (gdy wszyscy zatwierdzą) kamera, celownik i przycisk STRZAŁ; trafiony telefon w celowniku eliminuje rywala, runda kończy się przy 1 graczu.

- Backend: `backend/` (CloudFormation, Python 3.12, DynamoDB, API Gateway WebSocket), region `eu-north-1`. Testy: `python3 -m unittest discover -s backend/tests`. Wdrożenie: `aws cloudformation package/deploy` (parametr `GoogleClientId`).
- Aplikacja: `./scripts/fetch_model.sh` (model detekcji, nie jest w gicie), potem `./gradlew assembleDebug`; ustaw `GOOGLE_WEB_CLIENT_ID` i `WS_URL` w `gradle.properties` lub `-P...`.
- Tylko `arm64-v8a` (emulator x86 nie zadziała). Trafienie zgłasza klient strzelającego — serwer ogranicza tempo, ale nie weryfikuje obrazu.

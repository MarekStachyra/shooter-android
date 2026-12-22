# shooter-android

Aplikacja na Androida (Kotlin, Jetpack Compose). Opis do uzupełnienia.

Zasady pracy i automatyzacja: `CLAUDE.md`, `.claude/`. Zadania: `docs/backlog.md`. Kontekst: `log_claude.md`.

## Shooter — laserowa gra na telefony
Logowanie Google → imię → lobby → zaznacz rywali i „Gra” → (gdy wszyscy zatwierdzą) kamera, celownik i przycisk STRZAŁ; trafiony telefon w celowniku eliminuje rywala, runda kończy się przy 1 graczu.

- Backend: `backend/` (CloudFormation, Python 3.12, DynamoDB, API Gateway WebSocket), region `eu-north-1`. Testy: `python3 -m unittest discover -s backend/tests`. Wdrożenie: `aws cloudformation package/deploy` (parametry `CognitoDomain`, `CognitoClientId`).
- Aplikacja: `./scripts/fetch_model.sh` (model detekcji, nie jest w gicie), potem `./gradlew assembleDebug`; `WS_URL`, `COGNITO_DOMAIN` i `COGNITO_CLIENT_ID` są w `gradle.properties` (nadpisz przez `-P...`). Logowanie: Google przez Cognito (pula `umowmi-admins`, własny klient `shooter-android`, adres zwrotny `pl.shooter.app://callback`); serwer weryfikuje token dostępu przez `/oauth2/userInfo` i `client_id`.
- Tylko `arm64-v8a` (emulator x86 nie zadziała). Trafienie zgłasza klient strzelającego — serwer ogranicza tempo, ale nie weryfikuje obrazu.

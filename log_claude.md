# log_claude.md — kontekst projektu dla Claude (shooter-android)

> Czytaj najpierw sekcję „Kontekst”, potem ostatnie wpisy logu. Aktualizuj oba przy każdej zmianie (zasady: `CLAUDE.md`).

## Kontekst (stan na 2026-12-22)

**Co to:** `pl.shooter.app` (minSdk 28) — laserowa gra na telefony: logowanie Google, wybór imienia, lobby, wybór rywali, kamera + przycisk strzału, trafienie = rozpoznanie telefonu przeciwnika w celowniku (ML Kit), runda kończy się przy 1 graczu. Backend: własny AWS (Cognito+Google, API GW WebSocket, Lambda, DynamoDB) w `backend/`. Plan: `~/.claude/plans/zr-b-aplikacj-na-androida-elegant-allen.md`. Stan: szkielet (wypchnięty, branch `claude/szkielet-aplikacji`); na branchu `claude/backend-i-gra` (niezacommitowany): backend wdrożony na AWS eu-north-1 (stos `shooter-android`, WebSocket `wss://hvs19lt8d8.execute-api.eu-north-1.amazonaws.com/prod`) i cała aplikacja (logowanie Google, imię, lobby, zaproszenia, kamera + detekcja telefonu, strzał, wynik). **Logowanie Google nie działa, dopóki nie ma `GOOGLE_WEB_CLIENT_ID`** (gradle.properties) i `GoogleClientId` w stosie. Odstępstwa od planu: weryfikacja tokenu Google w Lambdzie (tokeninfo) zamiast Cognito; detekcja przez MediaPipe + COCO (ML Kit nie ma klasy „telefon”). Znane ograniczenia: trafienie zgłasza klient (da się oszukać), brak automatycznego ponownego połączenia (rozłączenie = eliminacja), tylko arm64-v8a, model `.tflite` pobierany `scripts/fetch_model.sh`, brak R8/ikony.

**Automatyzacja:** `CLAUDE.md`, `.claude/` (agent `reviewer-android`, skille `nowa-zmiana`, `zadanie-z-backlogu`, `wydanie-apk`, hooki `no-main`/`test`/`review`) skopiowana i uogólniona z `../umowMi_android`.

## Log poleceń

| Data | Polecenie | Co i gdzie |
|---|---|---|
| 22.12 15:54 | Nowy projekt shooter-android | Założono katalog z automatyzacją (`CLAUDE.md`, `.claude/`, `scripts/check_env.sh`, `docs/backlog.md`, `.gitignore`), bez kodu aplikacji i bez projektu Gradle. |
| 22.12 16:04 | Zrób aplikację (gra laserowa) | Etap 1: szkielet — `settings/build.gradle.kts`, `gradle/libs.versions.toml`, wrapper, `app/` (MainActivity, `ui/Theme.kt`, manifest, zasoby, `VersionTest`). `testDebugUnitTest assembleDebug` przechodzi (JDK 17). Nie uruchomiono na emulatorze/telefonie. |
| 22.12 16:05 | Poprawki po review | `targetSdk` 35, motyw okna jasny/ciemny (`values-night`), `PakietTest`, wyśrodkowany przewijany ekran startowy. Odłożone: podbicie Compose BOM, ikona, suma wrappera, R8. |
| 22.12 16:50 | Zrób aplikację + AWS Sztokholm + APK na S3 | `backend/` (shooter.py, stores.py, handler.py, template.yaml, testy — 19 OK), stos CloudFormation `shooter-android` w eu-north-1 (DynamoDB, Lambda, API GW WebSocket), bucket artefaktów (prywatny). Aplikacja: `net/`, `game/`, `vision/`, `auth/`, `ui/`, `GameViewModel`, manifest (CAMERA), testy. Review agentem: 2 blokujące + 9 ważnych → poprawione (reconnect w grze, atomowość, publiczne id graczy, cykl życia kamery, pingInterval); niewdrożone: weryfikacja google-auth lokalnie, ponowne połączenie, karencja przed eliminacją, hash Deployment. Nie sprawdzono na telefonie ani z prawdziwym kontem Google. |
| 22.12 16:55 | Popraw co do poprawy | Usunięto z repo `backend/**/__pycache__` (`git rm --cached`), `.gitignore` ignoruje `__pycache__/` i `*.pyc`. |

# log_claude.md — kontekst projektu dla Claude (shooter-android)

> Czytaj najpierw sekcję „Kontekst”, potem ostatnie wpisy logu. Aktualizuj oba przy każdej zmianie (zasady: `CLAUDE.md`).

## Kontekst (stan na 2026-12-22)

**Co to:** `pl.shooter.app` (minSdk 28) — laserowa gra na telefony: logowanie Google, wybór imienia, lobby, wybór rywali, kamera + przycisk strzału, trafienie = rozpoznanie telefonu przeciwnika w celowniku (ML Kit), runda kończy się przy 1 graczu. Backend: własny AWS (Cognito+Google, API GW WebSocket, Lambda, DynamoDB) w `backend/`. Plan: `~/.claude/plans/zr-b-aplikacj-na-androida-elegant-allen.md`. Stan: szkielet Gradle/Compose gotowy (branch `claude/szkielet-aplikacji`, niezacommitowany); dalej backend, logowanie/lobby, gra.

**Automatyzacja:** `CLAUDE.md`, `.claude/` (agent `reviewer-android`, skille `nowa-zmiana`, `zadanie-z-backlogu`, `wydanie-apk`, hooki `no-main`/`test`/`review`) skopiowana i uogólniona z `../umowMi_android`.

## Log poleceń

| Data | Polecenie | Co i gdzie |
|---|---|---|
| 22.12 15:54 | Nowy projekt shooter-android | Założono katalog z automatyzacją (`CLAUDE.md`, `.claude/`, `scripts/check_env.sh`, `docs/backlog.md`, `.gitignore`), bez kodu aplikacji i bez projektu Gradle. |
| 22.12 16:04 | Zrób aplikację (gra laserowa) | Etap 1: szkielet — `settings/build.gradle.kts`, `gradle/libs.versions.toml`, wrapper, `app/` (MainActivity, `ui/Theme.kt`, manifest, zasoby, `VersionTest`). `testDebugUnitTest assembleDebug` przechodzi (JDK 17). Nie uruchomiono na emulatorze/telefonie. |
| 22.12 16:05 | Poprawki po review | `targetSdk` 35, motyw okna jasny/ciemny (`values-night`), `PakietTest`, wyśrodkowany przewijany ekran startowy. Odłożone: podbicie Compose BOM, ikona, suma wrappera, R8. |

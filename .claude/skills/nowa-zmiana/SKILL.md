---
name: nowa-zmiana
description: "Procedura każdej zmiany kodu w aplikacji Android shooter-android: branch, testy, review, znacznik review, wpis w log_claude.md. Użyj przed rozpoczęciem i przy kończeniu pracy nad zmianą w app/, scripts/, gradle."
---
1. **Branch:** jeśli jesteś już na `claude/*` i zmiana należy do tego samego celu — kontynuuj. Nowy cel → `git switch -c claude/<opis>` z `master` (hook blokuje commit na `master`). Po zmergowaniu usuń branch `git branch -d claude/<opis>`. Commit/merge/push tylko na wyraźną prośbę; merge `--no-ff`, nigdy `--force`.
2. **Zmiana + testy:** czysta logika → test w `app/src/test/java/<pakiet>/` (przypadki brzegowe i negatywne). `export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64; ./gradlew testDebugUnitTest assembleDebug -q`. Hook odpala testy po edycji plików w `app/src/test/`; po zmianach w `app/src/main/` uruchom je sam przed review.
3. **Sprawdzenie w działaniu (gdy zmiana widoczna w UI):** emulator (AVD) albo telefon; zrzuty ekranu `adb exec-out screencap -p`. Zatrzymaj tylko emulator, który sam uruchomiłeś (po PID/`adb emu kill`). Dane testowe posprzątaj.
4. **Review (obowiązkowe):** agent `reviewer-android`. Agent tylko zgłasza; poprawki robisz Ty, max 2 rundy; na koniec `.claude/hooks/review.sh --mark` (hook `Stop` blokuje zakończenie bez tego).
5. **Log:** wiersz w „Logu poleceń” w `log_claude.md` (`date '+%d.%m %H:%M'`, skrót polecenia, co i w jakich plikach) + aktualizacja „Kontekstu”, gdy zmienia się stan; README, gdy zmienia się funkcja. Bez sekretów i danych osobowych.
6. **Backend razem z aplikacją** (jeśli powstanie): zmiana wymagająca nowej trasy/pola robi się najpierw w repo backendu; APK wydajemy dopiero po jego wdrożeniu (skill `wydanie-apk`).
7. Nie twierdź, że coś działa, jeśli tego nie uruchomiłeś (powiedz wprost, czego nie sprawdzono: fizyczny telefon, prawdziwe konto).

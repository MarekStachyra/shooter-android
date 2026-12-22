---
name: wydanie-apk
description: "Wydanie aplikacji Android shooter-android (podpisany APK). Użyj tylko gdy użytkownik wyraźnie prosi o wydanie/wypchnięcie APK."
---
Wydanie wymaga zgody użytkownika **za każdym razem** (zgoda na poprzednie wydanie jej nie zastępuje). Skrypty wydania (`scripts/release.sh`, `make_keystore.sh`) jeszcze nie istnieją — jeśli prosi się o wydanie, najpierw ustal z użytkownikiem sposób dystrybucji (Google Play / własny serwer / ręczny APK) i dopiero wtedy je napisz.
1. Sprawdź, że kod jest zacommitowany i wypchnięty (`git status`, `git log origin/master..`), testy zielone, `APP_VERSION_CODE` większy niż poprzednie wydanie (`gradle.properties`).
2. Jeśli aplikacja używa backendu: sprawdź, że nowe trasy są już wdrożone (zwracają 401/200, nie 404).
3. Zbuduj podpisany build wydaniowy (`./gradlew assembleRelease` z `JAVA_HOME` JDK 17); sprawdź podpis (`apksigner verify`), odrzuć build debug. Klucza i hasła nie wypisuj; użytkownik wpisuje hasło sam.
4. Wyślij/udostępnij APK tylko po potwierdzeniu; zgłoś wersję, kod, sha256 i czego nie sprawdzono (fizyczny telefon).
5. Wpis w `log_claude.md`. Przy błędzie podpisu pokaż komunikat i zatrzymaj się.

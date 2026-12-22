# Backlog

Lista zadań dla Claude (shooter-android). Wpisuj na końcu sekcji „Do zrobienia”, jedno zadanie = jeden blok. Claude bierze **pierwsze** niezrobione zadanie od góry.

Szablon (skopiuj):

```
### [ ] Krótki tytuł
- **Co ma działać:** jedno–trzy zdania, po ludzku, z perspektywy użytkownika.
- **Gotowe, gdy:** po czym poznasz, że działa (np. „na ekranie głównym jest X”, „po stuknięciu Y dzieje się Z”).
- **Uwagi:** (opcjonalnie) uprawnienia, reguły, wygląd, czego NIE robić.
```

Pytania o reguły biznesowe, bezpieczeństwo i dane osobowe Claude zada przed pracą — odpowiedz najlepiej w „Uwagach”.

## Do zrobienia

### [x] Szkielet aplikacji (Kotlin, Compose)
- **Co ma działać:** projekt Gradle z jedną aktywnością i pustym ekranem w Compose (Material 3, polskie teksty), motyw w `ui/Theme.kt`, testy jednostkowe uruchamiane przez `./gradlew testDebugUnitTest`.
- **Gotowe, gdy:** `./gradlew testDebugUnitTest assembleDebug` przechodzi na JDK 17, aplikacja uruchamia się na emulatorze i pokazuje ekran startowy; `gradle.properties` ma `APP_VERSION_CODE`/`APP_VERSION_NAME`; `scripts/check_env.sh` nie zgłasza braków.
- **Uwagi:** pakiet, `minSdk` (propozycja 28) i opis aplikacji ustal z użytkownikiem przed założeniem projektu; bez bibliotek poza Compose/AndroidX bez powodu.

## Zrobione

<!-- Claude przenosi tu zadanie po zakończeniu: data, branch -->

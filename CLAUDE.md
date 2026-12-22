# CLAUDE.md

**shooter-android** — aplikacja na Androida (Kotlin, Jetpack Compose). Opis, cel i grupa docelowa: *(do uzupełnienia przy pierwszym zadaniu — wpisz tu jedno zdanie i zaktualizuj `log_claude.md`)*. **Własne repo** (gałąź `master`, remote do ustawienia przez użytkownika); wspólne zasady katalogu: `../CLAUDE.md`. Projekt Gradle nie jest jeszcze założony — pierwsze zadanie to szkielet aplikacji (pakiet, `minSdk`, `compileSdk`, Compose, Material 3, testy jednostkowe).

## Komendy
- JDK: **zawsze 17** — `export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64` (domyślny JDK 25 psuje Gradle).
- Testy: `./gradlew testDebugUnitTest`; build: `./gradlew assembleDebug` (dostępne po założeniu projektu Gradle).
- Środowisko: `scripts/check_env.sh` (tylko odczyt; odpala się na starcie sesji; braki zgłoś użytkownikowi, nie instaluj bez zgody).
- Wydanie APK: skill `wydanie-apk` (**tylko na wyraźną prośbę**, każdorazowo; skrypty wydania dopiero do napisania).

## Definicja ukończenia
Procedura (branch, testy, review, log): skill `nowa-zmiana`. Hooki: `no-main` blokuje commit na `master`/`main`, po edycji testów (`app/src/test/`) odpalają się testy, `Stop` wymaga review agenta `reviewer-android` po zmianie kodu. Zadania z listy: skill `zadanie-z-backlogu` (`docs/backlog.md`).

## Zasady pracy
1. **Start sesji:** przeczytaj `log_claude.md` (sekcja „Kontekst” + ostatnie wpisy), zanim szukasz po repo; zweryfikuj z `git log`.
2. **Każda modyfikacja → `log_claude.md`** w tym samym kroku: wiersz w „Logu poleceń” (data i godzina z `date '+%d.%m %H:%M'`, skrót polecenia, co i w jakich plikach) + aktualizacja „Kontekstu”, gdy zmienia się stan. Zwięźle; bez sekretów i danych osobowych.
3. **Dopytuj tylko o to, czego nie da się rozstrzygnąć samemu:** reguły biznesowe, bezpieczeństwo, dane osobowe, zakres, wysyłka na produkcję → `AskUserQuestion`. Resztę (jest rekomendowana odpowiedź, zmiana odwracalna na branchu) wybierz sam i zapisz w logu co i dlaczego. Zadania >3 plików zaczynaj od krótkiego planu.
4. Wiesz, jak zrobić lepiej niż w poleceniu → zaproponuj i zapisz w logu; nie rozszerzaj zakresu na własną rękę.
5. **UI aplikacji:** cele dotyku ≥48 dp, polskie teksty, jeden wspólny motyw (`ui/Theme.kt`) i wspólne komponenty zamiast powielania; uprawnienia Androida prosimy dopiero przy użyciu funkcji, z obsługą odmowy („Nie pytaj więcej” → ustawienia aplikacji). Mobile-first, bez poziomego scrolla; sprawdź tryb ciemny i klawiaturę ekranową (pole tekstowe nie może być zasłonięte — `imePadding()` przy edge-to-edge).
6. **Git:** każda zmiana na osobnym branchu `git switch -c claude/<opis>` z `master`, małe commity po polsku (jeden cel = jeden commit); **nie commituj na `master`** (hook to blokuje). Commit, merge i push tylko na wyraźną prośbę (zgoda na jedną czynność nie obejmuje następnej). Merge do `master` zawsze `git merge --no-ff claude/<opis>`, nigdy `--force`. Dodawaj pliki jawnie lub `git add -A` po sprawdzeniu `git status` (klucze są w `.gitignore`, ale sprawdź).
7. **Wersje:** każde wydanie = podbicie `APP_VERSION_CODE` i `APP_VERSION_NAME` w `gradle.properties` (kod rośnie zawsze).
8. Nie twierdź, że coś działa, jeśli tego nie uruchomiłeś; powiedz wprost, czego nie sprawdzono (fizyczny telefon, prawdziwe konto).

## Bezpieczeństwo
- Klucz wydania (`*.jks`, `keystore.properties`) jest poza gitem (`.gitignore`); zawsze ten sam klucz — inny uniemożliwi aktualizację zainstalowanych aplikacji. Hasła i klucza nie wpisuj do repo ani do rozmowy; użytkownik wpisuje je sam w swoim terminalu. Kopia klucza + hasło poza komputerem.
- Wysyłka na produkcję (skrypty wydania, `aws s3|cloudfront`) wymaga potwierdzenia użytkownika **za każdym razem** (jest w `permissions.ask`).
- Dane z telefonu (kontakty, kalendarz, SMS, lokalizacja) to dane osobowe: czytane lokalnie, na serwer tylko to, co wynika z funkcji i zgody użytkownika; nigdy nie loguj numerów, treści ani współrzędnych (`Log`, wyjątki).
- Sekretów, kluczy API i numerów kont nie wpisuj do repo.

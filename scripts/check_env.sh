#!/usr/bin/env bash
# Sprawdza narzędzia wymagane do pracy nad aplikacją (tylko odczyt, niczego nie instaluje).
# Użycie: scripts/check_env.sh [--quiet]   (--quiet: wypisuje tylko braki; cisza = wszystko OK). Exit zawsze 0.
cd "$(dirname "$0")/.." || exit 0
quiet=0; [ "$1" = "--quiet" ] && quiet=1
miss=0; out=""
ok()   { [ $quiet = 1 ] || out+="OK     $1"$'\n'; }
need() { out+="BRAK   $1 — $2"$'\n'; miss=1; }
opt()  { [ $quiet = 1 ] || out+="opcja  $1 — $2"$'\n'; }
has()  { command -v "$1" >/dev/null 2>&1; }
J=/usr/lib/jvm/java-17-openjdk-amd64
for c in git curl bash python3; do has $c && ok $c || need $c "zainstaluj"; done
[ -x "$J/bin/java" ] && ok "JDK 17 ($J)" || need "JDK 17" "zainstaluj openjdk-17-jdk (Gradle nie działa z JDK 25)"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
[ -d "$SDK/platform-tools" ] && ok "Android SDK ($SDK)" || need "Android SDK" "zainstaluj Android Studio / SDK (ANDROID_HOME)"
has adb || [ -x "$SDK/platform-tools/adb" ] && ok adb || opt adb "emulator/telefon: $SDK/platform-tools"
ls "$SDK"/build-tools/*/apksigner >/dev/null 2>&1 && ok apksigner || opt apksigner "tylko wydanie APK (Android build-tools)"
has aws && ok aws || opt aws "tylko wydanie APK (wysyłka na serwer)"
[ -f keystore.properties ] && ok "keystore.properties" || opt "keystore.properties" "tylko wydanie APK"
[ $quiet = 1 ] && [ $miss = 0 ] && exit 0
[ $quiet = 1 ] && out="Środowisko shooter-android: brakuje wymaganych narzędzi (zgłoś użytkownikowi, nie instaluj bez zgody):"$'\n'"$out"
printf '%s' "$out"; exit 0

#!/bin/bash
# Po edycji testów jednostkowych (app/src/test/) uruchom testy; błąd (exit 2) wraca do Claude.
# Edycje kodu w app/src/main/ nie odpalają Gradle (kompilacja po każdej edycji blokowałaby wieloplikowe zmiany) —
# testy puszcza skill nowa-zmiana przed review. Bez projektu Gradle (brak ./gradlew) hook nic nie robi.
f=$(python3 -c 'import sys,json;print(json.load(sys.stdin).get("tool_input",{}).get("file_path",""))')
case "$f" in
  */app/src/test/*.kt)
    cd "$CLAUDE_PROJECT_DIR" || exit 0
    [ -x ./gradlew ] || exit 0
    export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
    ./gradlew testDebugUnitTest -q 2>&1 | tail -25 >&2 ; [ "${PIPESTATUS[0]}" -eq 0 ] || exit 2 ;;
esac

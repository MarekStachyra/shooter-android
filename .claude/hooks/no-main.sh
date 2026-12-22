#!/bin/bash
# Blokuje `git commit` na master/main — zmiany idą przez branch (merge --no-ff robi się na prośbę).
cmd=$(python3 -c 'import sys,json;print(json.load(sys.stdin).get("tool_input",{}).get("command",""))')
case "$cmd" in
  *"git commit"*)
    b=$(git -C "$CLAUDE_PROJECT_DIR" branch --show-current)
    [ "$b" = "master" ] || [ "$b" = "main" ] &&
      { echo "Nie commituj na $b. Utwórz branch: git switch -c claude/<opis>" >&2; exit 2; } ;;
esac
exit 0

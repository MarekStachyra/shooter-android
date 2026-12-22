#!/bin/bash
# Stop: blokuje zakończenie tury, jeśli zmieniono kod aplikacji bez review (agent reviewer-android).
# Znacznik review: główny agent po review robi `.claude/hooks/review.sh --mark`.
CLAUDE_PROJECT_DIR="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel)}"
cd "$CLAUDE_PROJECT_DIR" || exit 0
state="${TMPDIR:-/tmp}/shooter-android-review-$(echo "$CLAUDE_PROJECT_DIR" | cksum | cut -d' ' -f1)"
files() { { git diff --name-only HEAD; git ls-files --others --exclude-standard; } 2>/dev/null | sort -u; }
code=$(files | grep -E '^app/src/.*\.(kt|xml)$|^app/build\.gradle\.kts$|^gradle\.properties$|^scripts/.*\.sh$')
hash() { for f in $1; do [ -f "$f" ] && cat "$f"; done | cksum | cut -d' ' -f1; }
if [ "$1" = "--mark" ]; then echo "code=$(hash "$code")" > "$state"; exit 0; fi
[ "$(python3 -c 'import sys,json;print(json.load(sys.stdin).get("stop_hook_active",False))')" = "True" ] && exit 0
[ -z "$code" ] && exit 0
grep -qx "code=$(hash "$code")" "$state" 2>/dev/null && exit 0
echo "Zmieniono kod aplikacji — uruchom agenta reviewer-android. Popraw znaleziska, potem: .claude/hooks/review.sh --mark" >&2
exit 2

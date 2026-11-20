#!/usr/bin/env bash
# Share of production code that lives in commonMain (the judges weigh KMP usage at 40 %).
# Fails below MIN_SHARED_PERCENT (default 80). Needs cloc.
set -uo pipefail
root=$(git rev-parse --show-toplevel); cd "$root"
. scripts/checks/lib.sh
min=${MIN_SHARED_PERCENT:-80}
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
git ls-files '*.kt' '*.swift' \
  | grep -vE '(^|/)(build|build-logic|buildSrc)/|\.gradle\.kts$' \
  | grep -vE '/src/[A-Za-z]*Test/|/src/test/|/src/androidTest/|Tests?/' > "$tmp/all" || true
grep '/src/commonMain/' "$tmp/all" > "$tmp/common" || true
if [ ! -s "$tmp/all" ]; then echo "shared-ratio: no source files yet, skipped"; exit 0; fi
count() { [ -s "$1" ] || { echo 0; return; }; cloc --quiet --list-file="$1" --sum-one --csv 2>/dev/null | awk -F, '$2=="SUM"{print $NF}' | tail -1; }
total=$(count "$tmp/all"); common=$(count "$tmp/common")
total=${total:-0}; common=${common:-0}
if [ "$total" -eq 0 ]; then echo "shared-ratio: no code lines yet, skipped"; exit 0; fi
pct=$(( common * 100 / total ))
echo "shared-ratio: $common of $total code lines in commonMain = ${pct}% (min ${min}%)"
[ "$pct" -lt "$min" ] && fail "shared code is ${pct}%, below ${min}%"
finish "shared-ratio"

#!/usr/bin/env bash
# Whole-tree checks, the same ones the CI runs. Usage: scripts/checks/run-all.sh
set -uo pipefail
root=$(git rev-parse --show-toplevel); cd "$root"
. scripts/checks/lib.sh
tracked=$(git ls-files)
check_files "$tracked"
# Scan every tracked file as if it were newly added.
check_added_lines "$(git diff -U0 --diff-filter=ACMR "$(git hash-object -t tree /dev/null)" HEAD 2>/dev/null)"
if [ ! -f LICENSE ] || ! grep -q 'MIT License' LICENSE; then fail "LICENSE with the MIT License is required by the contest rules"; fi
finish "tree"
st=0
scripts/checks/check-xr-imports.sh || st=1
scripts/checks/shared-ratio.sh || st=1
exit $st

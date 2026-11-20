#!/usr/bin/env bash
# CI: re-checks every pushed commit (catches commits made with --no-verify).
# Usage: scripts/checks/check-commits.sh <base-sha|""> <head-sha>
set -uo pipefail
root=$(git rev-parse --show-toplevel); cd "$root"
. scripts/checks/lib.sh
base=${1:-}; head=${2:-HEAD}
if [ -z "$base" ] || [ "$base" = "0000000000000000000000000000000000000000" ] || ! git cat-file -e "$base" 2>/dev/null; then
  range="$head"
else
  range="$base..$head"
fi
for c in $(git rev-list --no-merges "$range"); do
  echo "commit $(git log -1 --format='%h %s' "$c")"
  files=$(git diff-tree --no-commit-id --name-only -r --diff-filter=ACMR "$c")
  check_message "$(git log -1 --format=%B "$c")" "$files"
  check_files "$files"
  check_added_lines "$(git show -U0 --format= --diff-filter=ACMR "$c")"
done
finish "commits"

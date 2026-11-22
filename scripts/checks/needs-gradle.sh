#!/usr/bin/env bash
# CI: decides whether the Gradle job has anything to check, to save Actions minutes.
# Usage: scripts/checks/needs-gradle.sh <base-sha|""> <head-sha>
# Prints "gradle=true|false" (also to $GITHUB_OUTPUT when set) and why.
# When in doubt (first push of a branch, unknown base) it answers true.
set -uo pipefail
root=$(git rev-parse --show-toplevel); cd "$root"
base=${1:-}; head=${2:-HEAD}

# Files that can change what `./gradlew check` builds or reports. Kotlin and Gradle files, plus
# resources the build compiles (Compose resources, Android res/manifest) and lint configuration.
pattern='\.kts?$|^gradle/|^gradle\.properties$|^gradlew(\.bat)?$|(^|/)composeResources/|(^|/)AndroidManifest\.xml$|/src/[^/]+/res/|^config/detekt/|^\.editorconfig$|^\.github/workflows/checks\.yml$|^scripts/checks/needs-gradle\.sh$'

answer() {
  echo "gradle=$1"
  echo "  $2"
  if [ -n "${GITHUB_OUTPUT:-}" ]; then echo "gradle=$1" >> "$GITHUB_OUTPUT"; fi
  exit 0
}

if [ -z "$base" ] || [ "$base" = "0000000000000000000000000000000000000000" ]; then
  answer true "no previous commit to compare with (new branch or first push)"
fi
if ! git cat-file -e "$base^{commit}" 2>/dev/null; then
  answer true "base $base is not in the history (force push?)"
fi
# Compare from the common ancestor, so a force push or a pull request only counts its own changes.
since=$(git merge-base "$base" "$head" 2>/dev/null || echo "$base")
matches=$(git diff --name-only "$since" "$head" | grep -E "$pattern" || true)
if [ -n "$matches" ]; then
  answer true "Kotlin/Gradle changes: $(echo "$matches" | head -5 | paste -sd ' ' -)$([ "$(echo "$matches" | wc -l)" -gt 5 ] && echo ' …')"
fi
answer false "no Kotlin or Gradle changes since ${since:0:7}"

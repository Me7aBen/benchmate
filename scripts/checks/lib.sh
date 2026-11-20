#!/usr/bin/env bash
# Shared rules for the git hooks and the CI. Compatible with bash 3.2 (macOS).

# Files that must never be committed: agent configuration and local secrets.
AGENT_FILES_RE='(^|/)(AGENTS\.md|CLAUDE\.md|GEMINI\.md)$|^\.(claude|gemini|junie|codex|cursor|agent-tools)/|^\.github/copilot-instructions\.md$'
SECRET_FILES_RE='(^|/)local\.properties$|(^|/)\.env(\..*)?$|\.(jks|keystore|p12|pem)$'
# Secret-looking content in added lines.
SECRET_CONTENT_RE='AIza[0-9A-Za-z_-]{35}|sk-[A-Za-z0-9_-]{20,}|ghp_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{20,}|xox[baprs]-[A-Za-z0-9-]{10,}|-----BEGIN [A-Z ]*PRIVATE KEY-----'
# Commit message signatures that are not allowed.
SIGNATURE_RE='co-authored-by|generated (with|by)|🤖|claude|anthropic'
# Conventional commit subject.
SUBJECT_RE='^(feat|fix|refactor|test|docs|build|ci|chore|style|perf)(\([a-z0-9-]+\))?!?: .+'
# Common Spanish words, to catch subjects written in Spanish without accents.
SPANISH_RE='[[:space:]](el|la|los|las|del|para|con|una|agrega|agregar|corrige|corregir|actualiza|elimina|cambia|arregla|pantalla|paso|prueba|pruebas)[[:space:]]'
# Files that pin the frozen stack.
STACK_FILES_RE='^gradle/libs\.versions\.toml$|^gradle/wrapper/'
# Paths excluded from content scans (these scripts contain the patterns themselves).
SCAN_EXCLUDE_RE='^scripts/checks/'

ERRORS=0
fail() { printf '  ✗ %s\n' "$1" >&2; ERRORS=$((ERRORS + 1)); }

# Forbidden words: never stored in the public repo.
# Local: .git/info/forbidden-words (one per line). CI: secret FORBIDDEN_WORDS (comma or newline separated).
forbidden_words_re() {
  local words=""
  local gitdir
  gitdir=$(git rev-parse --git-common-dir 2>/dev/null || true)
  if [ -n "${FORBIDDEN_WORDS:-}" ]; then
    words=$(printf '%s' "$FORBIDDEN_WORDS" | tr ',' '\n')
  elif [ -n "$gitdir" ] && [ -f "$gitdir/info/forbidden-words" ]; then
    words=$(cat "$gitdir/info/forbidden-words")
  fi
  printf '%s\n' "$words" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//' | grep -v '^#' | grep -v '^$' | paste -sd '|' -
}

# check_message <message text> <newline-separated list of changed files>
check_message() {
  local msg="$1" files="$2" subject
  msg=$(printf '%s\n' "$msg" | grep -v '^#')
  subject=$(printf '%s\n' "$msg" | grep -v '^[[:space:]]*$' | head -1)
  case "$subject" in
    Merge\ *|Revert\ *|fixup!\ *|squash!\ *) return 0 ;;
  esac
  if ! printf '%s' "$subject" | grep -qE "$SUBJECT_RE"; then
    fail "subject must be a conventional commit in English (feat: …, fix: …): \"$subject\""
  fi
  if printf '%s' "$subject" | LC_ALL=C grep -q '[^ -~]'; then
    fail "subject must be plain English (no accents or emoji): \"$subject\""
  elif printf ' %s ' "$subject" | grep -qiE "$SPANISH_RE"; then
    fail "subject looks Spanish; write it in English: \"$subject\""
  fi
  if printf '%s\n' "$msg" | grep -qiE "$SIGNATURE_RE"; then
    fail "no AI co-author lines or tool signatures in the message ($(printf '%s\n' "$msg" | grep -iE "$SIGNATURE_RE" | head -1))"
  fi
  if printf '%s\n' "$files" | grep -qE "$STACK_FILES_RE"; then
    case "$subject" in
      build\(stack\):*) ;;
      *) fail "this commit changes the frozen stack (versions or Gradle wrapper); the subject must start with 'build(stack):'" ;;
    esac
  fi
}

# check_files <newline-separated list of added or modified files>
check_files() {
  local files="$1" bad
  bad=$(printf '%s\n' "$files" | grep -E "$AGENT_FILES_RE" || true)
  [ -n "$bad" ] && fail "agent configuration must stay local, not committed: $(echo $bad)"
  bad=$(printf '%s\n' "$files" | grep -E "$SECRET_FILES_RE" || true)
  [ -n "$bad" ] && fail "local secret files must not be committed: $(echo $bad)"
  return 0
}

# check_added_lines <unified diff text>
check_added_lines() {
  local diff="$1" added words hit
  # Keep only added lines, dropping files under SCAN_EXCLUDE_RE.
  # Output: "<file>\t<added line>".
  added=$(printf '%s\n' "$diff" | awk -v ex="$SCAN_EXCLUDE_RE" '
    /^\+\+\+ / { f=$2; sub(/^b\//,"",f); skip = (f ~ ex); next }
    /^\+/ && !skip { print f "\t" substr($0,2) }')
  [ -z "$added" ] && return 0
  # Report only file names, never the secret or the forbidden word (CI logs are public).
  hit=$(printf '%s\n' "$added" | grep -E "$SECRET_CONTENT_RE" | cut -f1 | sort -u || true)
  [ -n "$hit" ] && fail "possible secret (API key, token or private key) added in: $(echo $hit)"
  words=$(forbidden_words_re)
  if [ -n "$words" ]; then
    hit=$(printf '%s\n' "$added" | grep -iE "$words" | cut -f1 | sort -u || true)
    [ -n "$hit" ] && fail "a forbidden name or topic was added in: $(echo $hit)"
  fi
  return 0
}

finish() {
  if [ "$ERRORS" -gt 0 ]; then
    printf '\n%s: %d problem(s). See AGENTS.md / the project decisions.\n' "$1" "$ERRORS" >&2
    exit 1
  fi
  printf '%s: ok\n' "$1"
}

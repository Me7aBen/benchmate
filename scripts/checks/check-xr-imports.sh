#!/usr/bin/env bash
# Android XR code lives only in androidApp (decision 14).
set -uo pipefail
root=$(git rev-parse --show-toplevel); cd "$root"
. scripts/checks/lib.sh
bad=$(git ls-files '*.kt' '*.kts' | grep -v '^androidApp/' | grep -v '^gradle/' | xargs grep -lE 'androidx\.xr|libs\.androidx\.xr|libs\.xr\.' 2>/dev/null || true)
[ -n "$bad" ] && fail "androidx.xr used outside androidApp: $(echo $bad)"
bad=$(git ls-files '*.kt' '*.kts' | xargs grep -lE 'androidx\.xr\.compose\.material3|xr\.compose\.material3' 2>/dev/null || true)
[ -n "$bad" ] && fail "androidx.xr.compose.material3 is not used in this project: $(echo $bad)"
finish "xr-imports"

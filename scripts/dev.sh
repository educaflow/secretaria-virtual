#!/usr/bin/env bash
# Para el humano: arranca la app en primer plano, con el log en directo (también en .run/back.log). Ctrl-C la para.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

mkdir -p .run
"${gradle_run[@]}" 2>&1 | tee .run/back.log

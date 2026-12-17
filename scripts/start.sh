#!/usr/bin/env bash
# Arranca el back en segundo plano (log en .run/back.log); vuelve cuando el back responde.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

if puerto_ocupado "$back_port"; then echo "El back ya está arrancado"; exit 0; fi
mkdir -p .run
setsid nohup "${gradle_run[@]}" > .run/back.log 2>&1 < /dev/null &
for _ in $(seq 600); do
    curl -fs -o /dev/null --max-time 5 "$back_url/" && exit 0
    kill -0 $! 2>/dev/null || break
    grep -q "startup failed" .run/back.log && break
    sleep 1
done
echo "ERROR: el back no ha arrancado. Final de .run/back.log:" >&2
tail -n 40 .run/back.log >&2
exit 1

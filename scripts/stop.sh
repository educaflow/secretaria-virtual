#!/usr/bin/env bash
# Para el back y la BD. Mata solo el PID que escucha en el puerto, si es de este usuario y de este
# worktree (agent_docs/deploy.md §Parar la app): nunca por nombre.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

pid=$(ss -ltnpH "sport = :$back_port" | grep -oP 'pid=\K[0-9]+' | head -1 || true)
if [ -n "$pid" ]; then
    cwd=$(readlink /proc/"$pid"/cwd)
    if [ "$(ps -o user= -p "$pid")" != "$USER" ] || { [ "$cwd" != "$PWD" ] && [ "${cwd#"$PWD"/}" = "$cwd" ]; }; then
        echo "El puerto $back_port lo ocupa el PID $pid, que no es de este worktree: NO se toca" >&2
        exit 1
    fi
    kill "$pid"
    timeout 60 bash -c "while ss -ltnH 'sport = :$back_port' | grep -q .; do sleep 1; done"
fi
docker stop "$container" >/dev/null 2>&1 || true

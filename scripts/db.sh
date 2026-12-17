#!/usr/bin/env bash
# Arranca la BD (contenedor Docker) y espera a que acepte conexiones.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

docker start "$container" >/dev/null 2>&1 || docker run -d --name "$container" -e POSTGRES_USER="$db" -e POSTGRES_PASSWORD="$db" -e POSTGRES_DB="$db" -p "$db_port":5432 postgres:12.22 >/dev/null
until docker exec "$container" pg_isready -U "$db" >/dev/null 2>&1; do sleep 1; done

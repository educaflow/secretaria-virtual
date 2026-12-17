#!/usr/bin/env bash
# Explica el fichero .env y las recetas.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

cat <<'TXT'
Fichero .env (opcional, en la raíz; no se sube a git; plantilla: .env.example)
  BACK_PORT   Puerto de la app (Tomcat).  Por defecto 8080.
  DB_PORT     Puerto de la BD (Postgres en Docker, contenedor educaflow-db-<DB_PORT>).  Por defecto 5432.
Si no existe el .env, o falta una variable, se usa su valor por defecto.
TXT
echo "Valores actuales: BACK_PORT=$back_port  DB_PORT=$db_port  (.env: $([ -f .env ] && echo existe || echo no existe))"
just --list

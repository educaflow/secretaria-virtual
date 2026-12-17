#!/usr/bin/env bash
# Lo de info.sh más `running`; sale con 0 solo si todos están arrancados.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

up() { puerto_ocupado "$1" && echo true || echo false; }
back=$(up "$back_port"); bd=$(up "$db_port")
servicios_json "$back" "$bd"
[ "$back" = true ] && [ "$bd" = true ]

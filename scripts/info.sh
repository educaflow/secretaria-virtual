#!/usr/bin/env bash
# URLs y credenciales de los servicios, en JSON.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

# shellcheck disable=SC2119 # sin argumentos a propósito: sin `running`
servicios_json

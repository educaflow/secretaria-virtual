#!/usr/bin/env bash
# test-online-slow.sh: todos los tests E2E de Playwright (src/test/e2e). Necesita la app arrancada: no la arranca.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

exigir_app_arrancada
npx playwright test src/test/e2e

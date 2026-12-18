#!/usr/bin/env bash
# test-online-fast.sh: smoke test E2E de Playwright (src/test/e2e/smoke-test-desarrollador). Necesita la app arrancada: no la arranca.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

exigir_app_arrancada
npx playwright test src/test/e2e/smoke-test-desarrollador

#!/usr/bin/env bash
# Tests de mutación con pitest. No necesita la app arrancada.
set -euo pipefail
./gradlew pitest

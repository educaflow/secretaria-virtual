#!/usr/bin/env bash
# Tests unitarios y comprobaciones de código duplicado y CRAP. No necesita la app arrancada.
set -euo pipefail
./gradlew test cpdCheck crapCheck

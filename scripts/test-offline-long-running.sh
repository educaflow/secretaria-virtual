#!/usr/bin/env bash
# Tests de propiedades con jqwik (las clases con @Tag("jqwik") de src/test/java/com/educaflow/propiedades) y después, con PIT, tests de mutación sobre esas propiedades. No necesita la app arrancada.
# Sin argumentos: 100000 intentos por propiedad; se puede cambiar con la variable de entorno TRIES (p. ej. `TRIES=1000 just test-offline-long-running`).
# PIT ejecuta las propiedades enteras por cada mutante: usa 1000 intentos, que se pueden cambiar con PIT_TRIES. Informe en build/reports/pitestJqwik/index.html.
# Si una propiedad falla, jqwik guarda la semilla en build/jqwik-database y la repite en la siguiente ejecución.
set -euo pipefail
./gradlew jqwikTest ${TRIES:+-Ptries="$TRIES"}
./gradlew pitest -PpitestJqwik ${PIT_TRIES:+-Ptries="$PIT_TRIES"}

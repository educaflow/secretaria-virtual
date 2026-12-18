# Recetas para los skills: build, start, stop, status, info y las seis de test
# test-<offline|online>-<fast|slow|long-running>. El contrato (nombres, salida y códigos de salida) no se puede cambiar.
# Servicios: back y front son la misma app de Axelor (misma URL); db es un contenedor de Postgres.
# El código de cada receta está en scripts/<receta>.sh (lo común en scripts/lib/comun.sh); aquí solo se llama.
# Las demás recetas (help, dev…) están en justfile.extension, que se incluye con `import`.

set shell := ["bash", "-euo", "pipefail", "-c"]
set quiet
set dotenv-load
set export

import 'justfile.extension'

# Puertos: se pueden cambiar en un `.env` de la raíz (ver `.env.example`); sin él, los de siempre.
back_port := env("BACK_PORT", "8080")
db_port   := env("DB_PORT", "5432")
db        := "educaflow"
container := "educaflow-db-" + db_port
config    := "../secretaria-virtual-private/axelor-config.dev.properties"
max_violaciones := "10"

# Explica el fichero .env y las recetas (es lo que sale con `just` a secas). Va aquí y la primera: una receta importada no puede ser la de por defecto.
[group('extension')]
default:
    scripts/help.sh

# Compila, ejecuta los tests y pasa cpdCheck y crapCheck.
[group('app')]
build:
    ./gradlew clean build

# Arranca la BD (contenedor Docker) y espera a que acepte conexiones. Es de `start` (y de `dev`, en justfile.extension).
_db:
    scripts/db.sh

# Arranca la BD y el back en segundo plano (log en .run/back.log); vuelve cuando el back responde.
[group('app')]
start: _db
    scripts/start.sh

# Para el back y la BD. Mata solo el PID que escucha en el puerto, si es de este usuario y de este
# worktree (agent_docs/deploy.md §Parar la app): nunca por nombre.
[group('app')]
stop:
    scripts/stop.sh

[group('app')]
info:
    scripts/info.sh

# Lo de `info` más `running`; sale con 0 solo si todos están arrancados.
[group('app')]
status:
    scripts/status.sh

# Tests JUnit con JaCoCo más cpdCheck y crapCheck, sin recompilar todo el build. No necesita la app arrancada.
[group('test')]
test-offline-fast:
    scripts/test-offline-fast.sh

# Tests de mutación con PIT. No necesita la app arrancada.
[group('test')]
test-offline-slow:
    scripts/test-offline-slow.sh

# Tests de propiedades con jqwik (./gradlew jqwikTest): 100000 intentos por propiedad, o los de la variable TRIES; después, tests de mutación con PIT sobre esas propiedades (./gradlew pitest -PpitestJqwik, informe en build/reports/pitestJqwik). No necesita la app arrancada.
[group('test')]
test-offline-long-running:
    scripts/test-offline-long-running.sh

# Solo el smoke test E2E (src/test/e2e/smoke-test-desarrollador). Necesita la app arrancada: no la arranca.
[group('test')]
test-online-fast:
    scripts/test-online-fast.sh

# Todo el E2E de Playwright (src/test/e2e). Necesita la app arrancada: no la arranca.
[group('test')]
test-online-slow:
    scripts/test-online-slow.sh

# Exploración automática del flujo completo con Bombadil. Necesita la app arrancada: no la arranca
[group('test')]
test-online-long-running:
    scripts/test-online-long-running.sh

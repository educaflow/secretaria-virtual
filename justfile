# Recetas que lanza app-manager.sh (agent-kit): build, start, stop, status, test-isolated, test-live,
# test-explore e info. El contrato (nombres, salida y códigos de salida) no se puede cambiar.
# Servicios: back y front son la misma app de Axelor (misma URL); db es un contenedor de Postgres.
# El código de cada receta está en scripts/<receta>.sh (lo común en scripts/lib/comun.sh); aquí solo se llama.

set shell := ["bash", "-euo", "pipefail", "-c"]
set quiet
set dotenv-load
set export

# Puertos: se pueden cambiar en un `.env` de la raíz (ver `.env.example`); sin él, los de siempre.
back_port := env("BACK_PORT", "8080")
db_port   := env("DB_PORT", "5432")
db        := "educaflow"
container := "educaflow-db-" + db_port
config    := "../secretaria-virtual-private/axelor-config.dev.properties"
max_violaciones := "10"

default:
    {{just_executable()}} --list

# Explica el fichero .env y las recetas.
help:
    scripts/help.sh

# Compila, ejecuta los tests y pasa cpdCheck y crapCheck.
build:
    ./gradlew clean build

# Arranca la BD (contenedor Docker) y espera a que acepte conexiones.
_db:
    scripts/db.sh

# Para el humano: para, compila y arranca la app en primer plano, con el log en directo (también en .run/back.log). Ctrl-C la para.
dev: stop build _db
    scripts/dev.sh

# Arranca la BD y el back en segundo plano (log en .run/back.log); vuelve cuando el back responde.
start: _db
    scripts/start.sh

# Para el back y la BD. Mata solo el PID que escucha en el puerto, si es de este usuario y de este
# worktree (agent_docs/deploy.md §Parar la app): nunca por nombre.
stop:
    scripts/stop.sh

info:
    scripts/info.sh

# Lo de `info` más `running`; sale con 0 solo si todos están arrancados.
status:
    scripts/status.sh

test-isolated:
    ./gradlew test

# Necesita la app arrancada: no la arranca.
test-live:
    scripts/test-live.sh

# Solo el smoke test E2E (src/test/e2e/smoke-test-desarrollador). Necesita la app arrancada: no la arranca.
test-smoke:
    scripts/test-smoke.sh

#   p. ej. `just test-explore 5 si alumno1@mislata.es demo1234`
# Exploración automática con Bombadil; necesita la app arrancada: no la arranca. Detalle en scripts/test-explore.sh.
test-explore minutos="5" seguir="no" usuario="" contrasena="":
    scripts/test-explore.sh "{{minutos}}" "{{seguir}}" "{{usuario}}" "{{contrasena}}"

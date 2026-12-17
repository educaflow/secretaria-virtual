# Recetas que lanza app-manager.sh (agent-kit): build, start, stop, status, test-isolated, test-live,
# test-explore e info. El contrato (nombres, salida y códigos de salida) no se puede cambiar.
# Servicios: back y front son la misma app de Axelor (misma URL); db es un contenedor de Postgres.

set shell := ["bash", "-euo", "pipefail", "-c"]
set quiet
set dotenv-load

# Puertos: se pueden cambiar en un `.env` de la raíz (ver `.env.example`); sin él, los de siempre.
back_port := env("BACK_PORT", "8080")
db_port   := env("DB_PORT", "5432")
db        := "educaflow"
container := "educaflow-db-" + db_port
config    := "../secretaria-virtual-private/axelor-config.dev.properties"

default: stop build start

# Explica el fichero .env y las recetas.
help:
    #!/usr/bin/env bash
    cat <<'TXT'
    Fichero .env (opcional, en la raíz; no se sube a git; plantilla: .env.example)
      BACK_PORT   Puerto de la app (Tomcat).  Por defecto 8080.
      DB_PORT     Puerto de la BD (Postgres en Docker, contenedor educaflow-db-<DB_PORT>).  Por defecto 5432.
    Si no existe el .env, o falta una variable, se usa su valor por defecto.
    TXT
    echo "Valores actuales: BACK_PORT={{back_port}}  DB_PORT={{db_port}}  (.env: $([ -f .env ] && echo existe || echo no existe))"
    just --list

# Compila, ejecuta los tests y pasa cpdCheck y crapCheck.
build:
    ./gradlew clean build

# Arranca la BD (contenedor Docker) y espera a que acepte conexiones.
_db:
    #!/usr/bin/env bash
    set -euo pipefail
    docker start {{container}} >/dev/null 2>&1 || docker run -d --name {{container}} \
        -e POSTGRES_USER={{db}} -e POSTGRES_PASSWORD={{db}} -e POSTGRES_DB={{db}} \
        -p {{db_port}}:5432 postgres:12.22 >/dev/null
    until docker exec {{container}} pg_isready -U {{db}} >/dev/null 2>&1; do sleep 1; done

# Para el humano: para, compila y arranca la app en primer plano, con el log en directo (también en .run/back.log). Ctrl-C la para.
dev: stop build _db
    #!/usr/bin/env bash
    set -euo pipefail
    mkdir -p .run
    export AXELOR_CONFIG_DB_DEFAULT_URL=jdbc:postgresql://localhost:{{db_port}}/{{db}}
    ./gradlew --no-daemon run --port {{back_port}} --context-path / --config {{config}} 2>&1 | tee .run/back.log

# Arranca la BD y el back en segundo plano (log en .run/back.log); vuelve cuando el back responde.
start: _db
    #!/usr/bin/env bash
    set -euo pipefail
    if ss -Hltn "sport = :{{back_port}}" | grep -q .; then echo "El back ya está arrancado"; exit 0; fi
    mkdir -p .run
    export AXELOR_CONFIG_DB_DEFAULT_URL=jdbc:postgresql://localhost:{{db_port}}/{{db}}
    setsid nohup ./gradlew --no-daemon run --port {{back_port}} --context-path / --config {{config}} > .run/back.log 2>&1 < /dev/null &
    for i in $(seq 600); do
        curl -fs -o /dev/null --max-time 5 http://localhost:{{back_port}}/ && exit 0
        kill -0 $! 2>/dev/null || break
        grep -q "startup failed" .run/back.log && break
        sleep 1
    done
    echo "ERROR: el back no ha arrancado. Final de .run/back.log:" >&2
    tail -n 40 .run/back.log >&2
    exit 1

# Para el back y la BD. Mata solo el PID que escucha en el puerto, si es de este usuario y de este
# worktree (agent_docs/deploy.md §Parar la app): nunca por nombre.
stop:
    #!/usr/bin/env bash
    set -euo pipefail
    pid=$(ss -ltnpH "sport = :{{back_port}}" | grep -oP 'pid=\K[0-9]+' | head -1 || true)
    if [ -n "$pid" ]; then
        cwd=$(readlink /proc/$pid/cwd)
        if [ "$(ps -o user= -p $pid)" != "$USER" ] || { [ "$cwd" != "$PWD" ] && [ "${cwd#"$PWD"/}" = "$cwd" ]; }; then
            echo "El puerto {{back_port}} lo ocupa el PID $pid, que no es de este worktree: NO se toca" >&2
            exit 1
        fi
        kill $pid
        timeout 60 bash -c "while ss -ltnH 'sport = :{{back_port}}' | grep -q .; do sleep 1; done"
    fi
    docker stop {{container}} >/dev/null 2>&1 || true

info:
    #!/usr/bin/env bash
    printf '{"services":{"back":{"url":"http://localhost:{{back_port}}"},"front":{"url":"http://localhost:{{back_port}}"},"db":{"url":"jdbc:postgresql://localhost:{{db_port}}/{{db}}","user":"{{db}}","password":"{{db}}"}}}\n'

# Lo de `info` más `running`; sale con 0 solo si todos están arrancados.
status:
    #!/usr/bin/env bash
    up() { ss -Hltn "sport = :$1" | grep -q . && echo true || echo false; }
    back=$(up {{back_port}}); db=$(up {{db_port}})
    printf '{"services":{"back":{"url":"http://localhost:{{back_port}}","running":%s},"front":{"url":"http://localhost:{{back_port}}","running":%s},"db":{"url":"jdbc:postgresql://localhost:{{db_port}}/{{db}}","user":"{{db}}","password":"{{db}}","running":%s}}}\n' $back $back $db
    [ $back = true ] && [ $db = true ]

test-isolated:
    ./gradlew test

# Necesita la app arrancada: no la arranca.
test-live:
    ss -Hltn "sport = :{{back_port}}" | grep -q . || { echo "La app no está arrancada: lanza antes start" >&2; exit 1; }
    npx playwright test src/test/e2e

# El proyecto aún no tiene tests exploratorios: falla para que nadie crea que han pasado.
test-explore:
    echo "El proyecto no tiene tests exploratorios" >&2
    exit 1

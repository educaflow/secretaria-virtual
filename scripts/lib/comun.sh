# shellcheck shell=bash
# Código común de los scripts que lanza el justfile. Se carga con `source`, no se ejecuta.
# Las variables (back_port, db_port, db, container, config, max_violaciones) las exporta el justfile (`set export`).

: "${back_port:?Lanza el script con just, que exporta las variables}"
: "${db_port:?Lanza el script con just, que exporta las variables}"
: "${db:?Lanza el script con just, que exporta las variables}"
: "${container:?Lanza el script con just, que exporta las variables}"
: "${config:?Lanza el script con just, que exporta las variables}"
: "${max_violaciones:?Lanza el script con just, que exporta las variables}"

back_url="http://localhost:${back_port}"
db_url="jdbc:postgresql://localhost:${db_port}/${db}"

# Comando que arranca la app con gradle (lo usan dev.sh y start.sh).
export AXELOR_CONFIG_DB_DEFAULT_URL="$db_url"
# shellcheck disable=SC2034 # se usa en dev.sh y start.sh
gradle_run=(./gradlew --no-daemon run --port "$back_port" --context-path / --config "$config")

# Sale con 0 si alguien escucha en el puerto $1.
puerto_ocupado() {
    ss -Hltn "sport = :$1" | grep -q .
}

# Sale del script con error si la app no está arrancada.
exigir_app_arrancada() {
    puerto_ocupado "$back_port" || { echo "La app no está arrancada: lanza antes start" >&2; exit 1; }
}

# JSON de los servicios. Sin argumentos es el de `info`; con dos (true/false del back y de la BD) añade `running` (`status`).
servicios_json() {
    local rb="" rd=""
    if [ $# -eq 2 ]; then rb=",\"running\":$1"; rd=",\"running\":$2"; fi
    printf '{"services":{"back":{"url":"%s"%s},"front":{"url":"%s"%s},"db":{"url":"%s","user":"%s","password":"%s"%s}}}\n' "$back_url" "$rb" "$back_url" "$rb" "$db_url" "$db" "$db" "$rd"
}

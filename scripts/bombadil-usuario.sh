#!/usr/bin/env bash
# bombadil-usuario.sh: exploración automática con Bombadil (npm: @antithesishq/bombadil); necesita la app arrancada: no la arranca.
# Argumentos: minutos a explorar; seguir (si/no) tras una violación; usuario y contraseña con los que entra (si no se pasan, uno de usuarios-demo.xml al azar, sin admin); spec de Bombadil (por defecto src/test/bombadil/spec.ts; el log y la traza se llaman .run/bombadil-<spec>.log y .run/bombadil-<spec>-trace.bin).
# Solo lo llama test-online-long-running.sh (no tiene receta de just). Si en la exploración se cierra la sesión, en el login entra con un usuario de usuarios-demo.xml al azar (spec.ts); las spec-<rol>.ts entran siempre con su usuario.
# Con seguir=no para en la primera violación; con seguir=si sigue hasta el tiempo límite, pero para al pasar de max_violaciones.
# Falla si hay alguna violación. Log completo en .run/bombadil-<spec>.log; traza en .run/bombadil-<spec>-trace.bin (se reproduce con --reproduce).
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

minutos=$1 seguir=$2 usuario=$3 contrasena=$4 spec=${5:-src/test/bombadil/spec.ts}
exigir_app_arrancada
case "$seguir" in si) exit_flag=();; no) exit_flag=(--exit-on-violation);; *) echo "seguir debe ser si o no" >&2; exit 1;; esac
nombre=$(basename "$spec" .ts)
log=.run/bombadil-$nombre.log
mkdir -p .run
login=$(node src/test/bombadil/login-cookies.mjs "$back_url" "$usuario" "$contrasena")
cookies=()
while IFS= read -r c; do cookies+=(--cookie "$c"); done <<< "$login"
setsid npx bombadil browser test --headless "${exit_flag[@]}" --time-limit "${minutos}m" --output-path .run/bombadil-$nombre-trace.bin --output-path-overwrite "${cookies[@]}" "$back_url" "$spec" > $log 2>&1 &
pid=$!
parado=false
while kill -0 $pid 2>/dev/null; do
    if [ "$(grep -ac 'was violated' $log || true)" -gt "$max_violaciones" ]; then
        parado=true
        kill -INT -- -$pid 2>/dev/null || true
        break
    fi
    sleep 2
done
code=0; wait $pid || code=$?
grep -av WARN $log | awk '/was violated/ {p=1} /^[0-9][0-9]:[0-9][0-9]\.[0-9]+ / || /^Test finished/ {p=0} p' || true
echo "Violaciones: $(grep -ac 'was violated' $log || true)"
grep -a 'was violated' $log | sort | uniq -c | sort -rn || true
grep -a '^ *mensaje:' $log | sort | uniq -c | sort -rn || true
if $parado; then echo "PARADO: más de $max_violaciones violaciones" >&2; exit 1; fi
exit $code

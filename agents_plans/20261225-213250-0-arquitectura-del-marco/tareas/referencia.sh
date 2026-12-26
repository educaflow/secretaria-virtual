#!/usr/bin/env bash
# referencia.sh: la prueba de que la refactorización no cambia lo que hace el Marco. Se lanza desde cualquier carpeta del proyecto.
#
#   referencia.sh guarda      Una sola vez, antes de tocar nada: copia los 81 ficheros generados y apunta cuántos tests pasan.
#   referencia.sh comprueba   Vuelve a generar todos los trámites y compara lo que sale con la copia, byte a byte.
#   referencia.sh tests       Dice cuántos tests hubo en la última ejecución y los compara con los que se apuntaron. Solo vale justo después de «just build», que borra los informes de antes.
#   referencia.sh restaura    Deja los generados como en la copia. Es para después de un cambio que los ha estropeado.
#   referencia.sh fase N      Al acabar la fase N (0 es antes de empezar): apunta cómo están los ficheros del proyecto.
#   referencia.sh cambiados N Dice qué ficheros no están como al acabar la fase anterior a la N, sin contar agents_plans.
#
# La referencia queda en .run/marco-referencia, que git no mira y «gradlew clean» no borra.
set -euo pipefail

raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
cd "$raiz"
ref=.run/marco-referencia
tramites=src/main/java/com/educaflow/tramites
esperados=81

generados() { grep -rl --exclude-dir=marco --include='*.java' --include='*.kt' --include='*.xml' --include='*.puml' --include='*.txt' 'Generado a partir de Tramite.kt' "$tramites" | LC_ALL=C sort; }

# Líneas «paquete-del-marco N» y «todos N» y «mal N», de los informes de la última ejecución.
cuenta_tests() {
    python3 -I - <<'PY'
import glob, sys, xml.etree.ElementTree as E
informes = glob.glob('build/test-results/test/*.xml')
if not informes:
    sys.exit('No hay informes en build/test-results/test: lanza antes los tests')
todos = marco = mal = saltados = 0
for f in informes:
    r = E.parse(f).getroot()
    n = int(r.get('tests'))
    todos += n
    mal += int(r.get('failures')) + int(r.get('errors'))
    saltados += int(r.get('skipped'))
    if '.tramites.marco.' in r.get('name'):
        marco += n
print(f'marco {marco}\ntodos {todos}\nmal {mal}\nsaltados {saltados}')
PY
}

# Una línea «hash<tabulador>fichero» por cada fichero que no está como en el commit de partida. Vale igual si después se ha hecho algún commit.
como_esta() {
    { git diff --name-only --no-renames -z "$(cat "$ref/commit.txt")" -- . ':!agents_plans'; git ls-files -z --others --exclude-standard -- . ':!agents_plans'; } | LC_ALL=C sort -zu | while IFS= read -r -d '' f; do
        if [ -f "$f" ]; then printf '%s\t%s\n' "$(git hash-object -- "$f")" "$f"; else printf 'borrado\t%s\n' "$f"; fi
    done
}

exige_fase() { [[ "$1" =~ ^[0-9]$ ]] || { echo "ERROR: falta el número de la fase" >&2; exit 2; }; }

exige_referencia() { [ -d "$ref/generados" ] || { echo "ERROR: no existe $ref: la crea la primera tarea del plan con «guarda»" >&2; exit 2; }; }

case "${1:-}" in
guarda)
    [ -e "$ref" ] && { echo "ERROR: ya existe $ref. No se pisa: es de antes de empezar" >&2; exit 2; }
    n="$(generados | wc -l)"
    [ "$n" -eq "$esperados" ] || { echo "ERROR: hay $n ficheros generados y se esperaban $esperados" >&2; exit 1; }
    tests="$(cuenta_tests)"
    mkdir -p "$ref/generados"
    generados > "$ref/lista.txt"
    xargs -d '\n' cp --parents -t "$ref/generados" < "$ref/lista.txt"
    echo "$tests" > "$ref/tests.txt"
    git rev-parse HEAD > "$ref/commit.txt" 2>/dev/null || true
    echo "Guardados $n generados en $ref"
    cat "$ref/tests.txt"
    ;;
comprueba)
    exige_referencia
    ./gradlew -q -I "$tramites/marco/tramites.gradle" generaTramites
    mal=0
    diff <(generados) "$ref/lista.txt" || { echo "ERROR: no están los mismos ficheros (< ahora, > referencia)" >&2; mal=1; }
    while IFS= read -r f; do
        cmp -s "$f" "$ref/generados/$f" || { mal=1; echo "CAMBIA $f" >&2; diff "$ref/generados/$f" "$f" | head -20 >&2 || true; }
    done < "$ref/lista.txt"
    [ "$mal" -eq 0 ] || { echo "ERROR: lo generado ya no es lo de antes. El error está en el Marco: arréglalo ahí y, para dejar los ficheros como estaban, «restaura»" >&2; exit 1; }
    echo "OK: los $(wc -l < "$ref/lista.txt") ficheros generados son idénticos a la referencia"
    ;;
tests)
    exige_referencia
    ahora="$(cuenta_tests)"
    echo "Antes: $(tr '\n' ' ' < "$ref/tests.txt")"
    echo "Ahora: $(tr '\n' ' ' <<< "$ahora")"
    valor() { sed -n "s/^$1 //p" <<< "$2"; }
    [ "$(valor mal "$ahora")" -eq 0 ] || { echo "ERROR: hay tests que fallan" >&2; exit 1; }
    [ "$(valor marco "$ahora")" -ge "$(valor marco "$(cat "$ref/tests.txt")")" ] || { echo "ERROR: hay menos tests del Marco que antes" >&2; exit 1; }
    echo "OK"
    ;;
restaura)
    exige_referencia
    cp -r "$ref/generados/." .
    echo "Restaurados los de la referencia"
    ;;
fase)
    exige_referencia
    exige_fase "${2:-}"
    como_esta > "$ref/fase-$2.txt"
    echo "Guardado cómo queda la fase $2: $(wc -l < "$ref/fase-$2.txt") ficheros distintos de los del commit de partida"
    ;;
cambiados)
    exige_referencia
    exige_fase "${2:-}"
    antes="$ref/fase-$(($2 - 1)).txt"
    [ -f "$antes" ] || { echo "ERROR: no existe $antes: se guarda al acabar la fase anterior, con «fase»" >&2; exit 2; }
    como_esta | LC_ALL=C sort | LC_ALL=C comm -3 <(LC_ALL=C sort "$antes") - | awk -F'\t' '{ print $NF }' | LC_ALL=C sort -u | while IFS= read -r f; do
        if [ -f "$f" ]; then echo "$f"; else echo "$f (ya no está)"; fi
    done
    ;;
*)
    sed -n '2,11p' "${BASH_SOURCE[0]}"
    exit 2
    ;;
esac

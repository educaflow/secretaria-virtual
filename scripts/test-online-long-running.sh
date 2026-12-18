#!/usr/bin/env bash
# Exploración automática del recorrido completo con Bombadil; necesita la app arrancada: no la arranca.
# Sin argumentos: 30 vueltas de 3 minutos cada una; se pueden cambiar con las variables de entorno VUELTAS y MINUTOS (p. ej. `VUELTAS=5 MINUTOS=1 just test-online-long-running`).
# Con la variable ROLES se limitan los usuarios entre los que elige (p. ej. `ROLES=alumno VUELTAS=1 MINUTOS=1 just test-online-long-running` prueba solo la spec del alumno).
# En cada vuelta elige al azar uno de los 5 usuarios de Mislata y lanza bombadil-usuario.sh con la spec de ese usuario (src/test/bombadil/spec-<rol>.ts):
#   alumno crea y presenta una anulación de matrícula, administrativo la verifica y resuelve, secretario y director la firman, profesor crea una justificación de falta.
# Con vueltas=30 y 5 usuarios, por probabilidad sale cada uno unas 6 veces; el orden es aleatorio, así que una vuelta puede no encontrar trabajo (p. ej. el director sin expedientes pendientes de su firma).
# No para en la primera vuelta que falla: sigue hasta el final y sale con 1 si alguna tuvo violaciones. Log de cada vuelta en .run/bombadil/vuelta-NN-<rol>.log.
set -euo pipefail
# shellcheck source=scripts/lib/comun.sh
source "$(dirname "$0")/lib/comun.sh"

vueltas=${VUELTAS:-30} minutos=${MINUTOS:-3}
read -ra roles <<< "${ROLES:-alumno administrativo secretario director profesor}"
declare -A usuarios=([alumno]=alumno1@mislata.es [administrativo]=administrativo1@mislata.es [secretario]=secretario@mislata.es [director]=director@mislata.es [profesor]=profesor1@mislata.es)
contrasena=demo1234
for rol in "${roles[@]}"; do [ -n "${usuarios[$rol]:-}" ] || { echo "ROLES: rol desconocido «$rol» (alumno administrativo secretario director profesor)" >&2; exit 1; }; done
exigir_app_arrancada
mkdir -p .run/bombadil

fallidas=0
declare -A lanzadas
for ((vuelta = 1; vuelta <= vueltas; vuelta++)); do
    rol=${roles[RANDOM % ${#roles[@]}]}
    nombre=$(printf 'vuelta-%02d-%s' "$vuelta" "$rol")
    echo "=== Vuelta $vuelta/$vueltas: $rol (${minutos} min) ==="
    lanzadas[$rol]=$(( ${lanzadas[$rol]:-0} + 1 ))
    code=0
    scripts/bombadil-usuario.sh "$minutos" no "${usuarios[$rol]}" "$contrasena" "src/test/bombadil/spec-$rol.ts" 2>&1 | tee ".run/bombadil/$nombre.log" || code=${PIPESTATUS[0]}
    if [ "$code" -ne 0 ]; then
        echo "=== Vuelta $vuelta ($rol): FALLÓ con código $code ===" >&2
        fallidas=$((fallidas + 1))
    fi
done

echo "=== Resumen: $vueltas vueltas, $fallidas con violaciones ==="
for rol in "${roles[@]}"; do echo "  $rol: ${lanzadas[$rol]:-0}"; done
[ "$fallidas" -eq 0 ]

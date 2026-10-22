#!/usr/bin/env bash
# Crea los ficheros de partida del caso. Se ejecuta en la raíz de la copia temporal del proyecto.
# Ficheros mínimos; nunca rutas de evals/ (no existen en la copia).
set -euo pipefail

mkdir -p <carpeta>
cat > <carpeta>/<Fichero> <<'FIN'
<contenido mínimo de partida>
FIN

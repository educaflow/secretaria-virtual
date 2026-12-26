#!/usr/bin/env bash
# nombres-viejos.sh: busca en el repositorio los nombres de antes de la refactorización del Marco. No tiene que quedar ninguno.
# Enseña cada sitio en el que sale uno y sale con 1; si no hay ninguno, sale con 0. No mira agents_plans, .sdd ni los skills sdd-*.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../../.." || exit 2
hay=0
# Dicen lo mismo y no son del Marco: dos funciones de los tests, los estados de mentira de los tests, dos variables que guardan un trozo de pantalla, un mensaje inventado en un test y una frase de otro skill.
valen='EnsayoDelCodigo\.kt:[0-9]+:.*Ensayo de un botón|centro\.alta\(|queAvisa\(|marco/prueba/States\.kt:|val (enPapel|fichero) = """|\.cumple\("no concuerda"\)|k-tipo-expediente/tests\.md'

busca() { # $1: expresión regular; el resto: dónde
    local que="$1"; shift
    local salida
    salida="$(git grep --untracked -nP "$que" -- "$@" ':!agents_plans' ':!.sdd' ':!.claude/skills/sdd-*' | grep -vE "$valen" | cut -c1-220)"
    [ -z "$salida" ] || { hay=1; echo "== $que"; echo "$salida"; echo; }
}

# Nombres que no significan otra cosa: en todo el repositorio.
for n in GuionConSolicitud documentoDeEntrada documentoDeSalida documentoRecibido conDetras noSeLeManda firmaQuienLoEmite seLePuedeCambiar nadieMasPuede nadieMasPuedeCorregirla \
    LoQuePuedeController DatosDePersona AvisoDeFirma RepasoDeDatos RepasoDePaneles RepasoDeAvisos PanelesDeLaRaiz EstadosDeFirma DeQuienLoEmite \
    olvidaLoDevueltoA quitaLosEncargos exigeQuePueda exigeQueSePueda exigeQueEstenBienTodos seEstaCompilando losQueEmiten loQueFirmaEnPantalla lasQueTocan loQueImprime loQueEscribe loQueSeOlvida \
    avisoDeFirmaDe salidasDeLaOficina quePuedenAcabar aQuienLeTocaEnPapel; do
    busca "\\b$n\\b" .
done

# Nombres que en otra parte pueden querer decir otra cosa: solo donde se habla del Marco o se escribe con él.
marco=(src/main/java/com/educaflow/tramites src/test/java/com/educaflow/tramites src/test/resources/com/educaflow/tramites/marco .claude/skills/developer-create-expediente .claude/skills/k-tipo-expediente .claude/skills/k-tramite agent_docs CLAUDE.md)
for n in Actuacion Oficina Repaso Caminos Ensayo Inventados Pulsacion Recorrido Fuentes EnFrases Preparativo Comprobable HaceFalta Lenguaje noPuedeSer concuerda sinFirma sinAviso alRechazar malPuestos 'Destino\.(AlOrigen|Firmado|NoPuedeSer|Devuelve)'; do
    busca "\\b$n\\b" "${marco[@]}"
done

# Clases con un nombre muy corriente y palabras del lenguaje: solo en Kotlin y en el skill que lo enseña.
codigo=('src/main/java/com/educaflow/tramites/**/*.kt' 'src/test/java/com/educaflow/tramites/marco/*.kt' 'src/test/java/com/educaflow/tramites/marco/**/*.kt' .claude/skills/developer-create-expediente)
for n in '\b(Estado|Textos|Pide|Pregunta|Salidas|Accion|Papel|Impreso|LoQuePuede|Pantallas|Campos|Generador|Tramites)(<|\(|::)' \
    '\b(enPapel|enRepresentacion|hueco|espera|detras|mientras|quien|panel|fichero|con|a) = (true|false|"|States|Quien|Expediente|ExpedienteResoluble|Ayuda|CargoCodigo)' \
    '(?<!carpeta)\.(hueco|espera|detras|panel)\b' '\bClase\b' \
    '\.(decide|devuelve|entrada|verificacion)\(|^\s*(decide|devuelve|entrada|verificacion|datos)\('; do
    busca "$n" "${codigo[@]}"
done

# Las mismas palabras en medio de una frase del skill, y en un comentario o un mensaje del Marco.
palabras='(?<![\w.])(decide|devuelve|entrada|verificacion|datos)\('
busca "$palabras" .claude/skills/developer-create-expediente
busca "(\\*|//|\"|\`).*$palabras" 'src/main/java/com/educaflow/tramites/marco/*.kt'

[ "$hay" -eq 0 ] && echo "OK: no queda ningún nombre viejo"
exit "$hay"

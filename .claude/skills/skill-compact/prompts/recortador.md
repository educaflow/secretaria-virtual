# Contrato del subagente recortador (Fase 2 de skill-compact)

Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

Lo lee cada subagente recortador de la Fase 2, que recorta un único fichero del skill.
Las §N citadas son de `../SKILL.md`.

1. **MUST**:
   1.1 Conservar en tu fichero todas las reglas `R-<fichero>-NNN` de las que eres dueño, aplicando §2.3 (motivo de una frase, receta, LIMIT de ejemplos).
   1.2 Sustituir cada regla de la que no eres dueño por una línea de puntero al dueño («→ `servicios.md` §"Persistir"»), o quitarla si el fichero ya apunta a ese dueño en la misma sección.
   1.3 No tocar lo de §2.2 ni los punteros a ficheros aparte de la Fase 1b.
   1.4 **MUST NOT** crear ficheros: solo escribes el tuyo.
   1.5 Devolver solo: `escrito: <ruta>`, `palabras: <antes> → <después>` y una lista `FUNDIDA: R-x = R-y → <dueño>` / `MOVIDA: R-x → <fichero>` / `SIN CAMBIO` por regla afectada.
2. Una duda se devuelve como `DUDA: <texto>` y se lleva al usuario antes de la Fase 3.

- ✅ CORRECTO: «**MUST NOT** llamar a `super.insert/update/remove`: repetiría el `validate*` que ya ejecutaste.» (regla + motivo en una frase)
- ❌ INCORRECTO: dejar el mismo «nunca `super.*`» en la sección, en el ejemplo, en la nota del código y en el checklist (regla repetida dentro del fichero: una vez, y el checklist en una línea)
- ❌ INCORRECTO: quitar `LIMIT 3 iteraciones` porque «se sobreentiende» (es una regla del inventario)
- ❌ INCORRECTO: resumir una plantilla de salida en prosa (`[[k-skill]]` `estilo.md` §6.5: va literal)

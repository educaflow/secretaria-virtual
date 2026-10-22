# Reglas comunes de los correctores del diseño

Las aplican `corrector-mejoras.md`, `corrector-criticas.md` y `corrector-verificacion.md`, además de las reglas comunes de `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes». Las §N citadas son de `../SKILL.md`.

- **Carpeta de salida**: `{iniciativa}/design/`. Corrige **en sitio**, sin renombrar ni mover la carpeta y sin regenerar el diseño. Un cambio que exija tocar fuera de ella se **documenta dentro del diseño** para `/sdd-implementer` (§2.4); **MUST NOT** aplicarlo tú.
- Mantén la trazabilidad y la coherencia transversal que la plantilla exige: un cambio en una pieza arrastra todos los ficheros del diseño que la nombran.
- Si una corrección cambia una decisión registrada en `decisiones.md`, actualiza su sección `D<k>`.
- **Erratas de la spec** (§2.6): si resolver un punto exige corregir una **errata pequeña** de la especificación, **MUST NOT** editar la spec: añade a `decisiones.md` una decisión `D<k>` con `**Cambio en la especificación:** PENDIENTE — …` (la aplica el motor) y corrige el diseño como si ya estuviera corregida. Añadir o quitar funcionalidad no es una errata.
- **Respuesta**: primera línea **exactamente** `CORREGIDO` y debajo 1-3 líneas con lo aplicado (más lo que añada tu prompt).

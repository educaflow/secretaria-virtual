## 5. Detenerse y reportar ante un bloqueo

Reportar, no adivinar (→ `../prompts/implementador.md`), ante:

- Dependencia declarada en el diseño que no existe o tiene otra API.
- Instrucción del diseño ambigua o contradictoria con el código existente.
- Recurso requerido (fichero, certificado, credencial, clase generada) no disponible.
- XML del diseño con error, referencia a entidad/campo/acción que el diseño no define, dos reglas del diseño contradictorias, superficie insuficiente o una base que el diseño asume y no existe.

Formato de la respuesta (token + 1-2 líneas sin código, máximo detalle en `DESIGN-ERROR`), prioridad de `DESIGN-ERRATA` y prohibición de editar el diseño → `../prompts/implementador.md` y `SKILL.md` §2.4/§9.
Cuándo aplica cada token en este artefacto:

- `CONFLICT: {tarea} — {qué destino ya existe}` — el destino ya existía antes de la iniciativa (lo decide el usuario).
- `BLOCKED: {tarea} — {motivo}` — bloqueo del **entorno** (dependencia inexistente, recurso no disponible, ambigüedad que no es culpa del diseño).
- `STOP-LIMIT: {LIMIT} — {tarea}: {estado}` — el delegado agotó sus reintentos (`materializar-java.md` §2.2).
- `DESIGN-ERROR: {tarea} — {motivo detallado}` — el problema está en el diseño y no se resuelve con código (superficie insuficiente, base inexistente, XML que perdería elementos preexistentes, la descripción de un test que contradice el diseño; si es el código el que no cumple el diseño, se corrige el código).
- `DESIGN-ERRATA: {tarea}` + sus líneas `ERRATA:` — errata pequeña del diseño (la aplica el editor-diseño, `SKILL.md` §9.2).
- `DONE: {tarea}` — solo cuando la tarea quedó materializada correctamente.

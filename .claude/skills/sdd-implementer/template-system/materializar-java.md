## 2. Principio: no escribir Java a mano — delegar en `developer-code-implementer`

El implementador **MUST NOT** escribir Java directamente: toda la implementación (servicios, controladores, repositorios, DTOs, jobs, datos iniciales, seguridad y el código de los tests — `tests-code.md`) se delega en `developer-code-implementer`.

**REQUIRED**, en este orden:

1. Carga con la herramienta `Skill` cada skill de `## Skills a usar` de la tarea **antes** de implementar nada.
2. Invoca `developer-code-implementer` con el `<texto del prompt>` de la tarea **verbatim**, añadiéndole:
   - que los XML de dominios/vistas/menús ya están colocados en `src/main/...` y son contrato fijo (`implementation.md` §4): no los regenera ni edita;
   - la superficie cerrada (§2.1), incluido el tratamiento del delta en `Acción: Modificar`;
   - que **MUST** aplicar `k-code-quality-estilo/comentarios.md` (sin comentarios salvo el *por qué* que leerlo no revela; los separadores de bloque se conservan);
   - que pare y reporte ante cualquier bloqueo (`tokens-bloqueo.md`).

### 2.1 Superficie cerrada — implementar solo lo que la tarea lista

**CRITICAL**: el implementador (y `developer-code-implementer`) **MUST** materializar únicamente los ficheros y los métodos/clases públicos que la tarea enumera (su tabla de ficheros y los bloques de firma del diseño verbatim).
En un fichero con `Acción: Modificar` esa superficie es el **delta** que la tarea declara: se edita la clase existente añadiendo/cambiando solo eso y conservando todo lo demás (métodos, campos, imports); lo preexistente no es superficie de más y **MUST NOT** eliminarse ni renombrarse.

- **MUST NOT** crear clases, controladores, métodos públicos, acciones ni endpoints que la tarea no liste.
- **MUST NOT** renombrar un método de la tarea (p.ej. `insert` → `guardarX`) ni cambiar su firma.
- **MUST NOT** clonar el patrón de otra entidad/tarea: la coherencia entre entidades la decide el diseño.
- Si «haría falta» un método/clase de más → **MUST NOT** inventarlo: `DESIGN-ERROR: {tarea} — superficie insuficiente: {qué falta y por qué}`; ampliar la superficie lo decide `/sdd-designer`.

- ✅ CORRECTO: la tarea lista `insert` + guardado por `save-modal` genérico → implementas `insert`, sin controlador.
- ❌ INCORRECTO: la tarea lista `insert` pero implementas `guardarAlumnoGrupo(...)` + un `AlumnoGrupoController` clonando el patrón de `Nota` (superficie no listada → debió ser `DESIGN-ERROR`).

### 2.2 Traducir el estado de `developer-code-implementer`

La primera línea de su resultado se traduce a tu token (lista → `../prompts/implementador.md`, `../prompts/corrector-build.md`):

| Estado del delegado | Tu token |
|---|---|
| `DONE: <n> pasos implementados` | Sigue: implementador `DONE` cuando la tarea quede completa; corrector-build `CORREGIDO`. |
| `ERROR: falta el plan`, `BLOCKED: rama protegida <rama>`, `BLOCKED: paso <n> — <qué necesita>` | Según el motivo: del diseño → `DESIGN-ERRATA` si es errata pequeña, si no `DESIGN-ERROR`; del entorno → `BLOCKED`. |
| `STOP-LIMIT: 3 reintentos del paso <n> — <historial>` | `STOP-LIMIT`. |

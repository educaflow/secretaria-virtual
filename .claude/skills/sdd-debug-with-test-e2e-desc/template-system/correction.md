# Corrección: arreglar el código para que un test E2E pase

Lo lee el **corrector** (§2.3 del `README.md`).
Tarea: ante un test que falla, analizar la causa, cargar los skills necesarios y corregir el código Java.
La app la rearranca el motor; tú solo corriges el código.

---

## 1. Localizar la causa

1. Lee tu `t-NNN-<slug>.desc.md` (qué debía pasar) y el bloque `=== FALLO ===` del ejecutor (qué pasó en la UI).
2. Lee el extracto del log de la app que te pasó el motor: busca la excepción/traza del momento del fallo (NPE, fallo de validación, error de permisos, JPQL, fallo del cron…).
3. Localiza la causa con el MCP de IntelliJ (`ide_search_text`, `ide_find_class`, `ide_find_definition`, `ide_find_references`, `ide_call_hierarchy`…), **NO** con `grep`/`find`: fichero, clase y método responsables.

---

## 2. Decidir y cargar los skills necesarios (OBLIGATORIO)

Carga con `Skill`, ANTES de corregir, los skills de la parte de la arquitectura que toca el fallo:

- Entidades, servicios o controladores → **MUST** cargar `k-secure-coding` **y** `k-code-quality`; la corrección **MUST NOT** introducir mass-assignment, saltarse `AllowProperties` ni la asignación incondicional de campos `servidor`.
- Estructura de sistema/subsistema, servicios, modelos → `k-sistemas`.
- Validaciones / reglas de negocio / reglas de UI / campos calculados → `k-validaciones`.
- Vistas, grids, formularios, acciones → `k-vistas`.
- Tareas programadas / cron / Quartz → `k-scheduler`.
- Datos iniciales/semilla → `k-datainit`.
- Inyección de dependencias Guice → `k-guice`.
- Mensajes/títulos traducibles → `k-i18n`.

**MUST NOT** empezar a corregir sin haber cargado los skills que el fallo requiere.

---

## 3. Aplicar la corrección

1. Construye un plan de corrección pequeño: un paso por causa localizada (fichero/clase, qué cambiar y por qué), con la descripción del fallo y el extracto del log.
2. Delega el código en `developer-code-implementer` (herramienta `Skill`) con ese plan y los skills aplicables.
   **MUST NOT** corregir XML del diseño para cuadrar el Java.

   **Estados de `developer-code-implementer` → tu token** (lista común → `agent_docs/sdd-workflow.md` §«Tokens de parada»):

   | Estado del delegado | Tu token |
   |---|---|
   | `DONE: <n> pasos implementados` | `CORREGIDO: {T-NNN}` + su resumen |
   | `BLOCKED: rama protegida <rama>` / `BLOCKED: paso <n> — <qué necesita>` | según el motivo: `DESIGN-ERROR` si lo que falta o bloquea está en el diseño (§4); `BLOCKED: {T-NNN} — <motivo>` si es del entorno |
   | `ERROR: <motivo>` (p. ej. `ERROR: falta el plan`) | `BLOCKED: {T-NNN} — developer-code-implementer: <motivo>` |
   | `STOP-LIMIT: <LIMIT> — <historial>` | `STOP-LIMIT: <LIMIT> — {T-NNN}: <historial>` |

3. **MUST NOT** reescribir lo que ya funciona: corrige solo lo que causa este fallo.

---

## 4. Qué NO tocar (si la corrección lo exige → `DESIGN-ERROR` o `BLOCKED`)

**MUST NOT**:

- modificar `test-e2e-desc.md` ni los ficheros de `test-e2e-desc/` para que el test pase;
- editar XML de dominios o vistas materializados por el diseño, ni cambiar firmas/contratos declarados por el diseño;
- saltarse las reglas de `k-secure-coding` de §2.

**CRITICAL — son dos bloqueos distintos.** Elige el token por el origen:

- **Error de diseño → `DESIGN-ERROR`** (definición → `SKILL.md` §9.3): el test no pasa sin tocar el diseño (XML materializado inconsistente con el test, método o firma que el diseño no declara, `test-e2e-desc.md` que contradice al diseño).
  **MUST NOT** editar el diseño para forzarlo.
  Ruta de salida: `/sdd-designer` en modo Revisar/Modificar sobre esta iniciativa y después `/sdd-implementer` para rematerializar el fichero afectado.
- **Recurso del entorno → `BLOCKED`**: falta algo ajeno al diseño que alguien tiene que proveer (dependencia inexistente, dato maestro ausente, usuario de demo que no existe, servicio externo caído).

- ✅ `DESIGN-ERROR`: el test espera un campo `estado` que el `Grupo.xml` materializado no declara.
- ✅ `BLOCKED`: el test hace login con un usuario que no está en los datos de demo.
- ❌ `BLOCKED` para un error de diseño: el motor preguntaría al usuario en vez de escribir `error_design.log` y encaminarlo a `/sdd-designer`.

El token `MANUAL` no forma parte del contrato de esta plantilla: aquí ningún test se declara no automatizable.
**MUST NOT** devolverlo.

---

## 5. Formato de salida (REQUIRED)

Primera línea **exactamente** uno de estos tokens, + 1-2 líneas de resumen:

- `CORREGIDO: {T-NNN}` — aplicaste un cambio de código que debería hacer pasar el test (qué cambiaste y dónde).
- `DESIGN-ERROR: {T-NNN} — {motivo detallado}` — §4; **MUST** dar el máximo detalle (fichero del diseño, qué falta o es inconsistente, por qué no se resuelve con Java): el motor lo vuelca verbatim en `error_design.log` → `SKILL.md` §9.3.
- `BLOCKED: {T-NNN} — {motivo}` — recurso del entorno (§4).
- `STOP-LIMIT: <LIMIT> — {T-NNN}: <historial>` — `developer-code-implementer` agotó su LIMIT (§3).

- ✅ `CORREGIDO: T-009` + "Asignado el estado ABIERTO en GrupoServiceImpl.open() (faltaba)."
- ✅ `DESIGN-ERROR: T-009 — el campo `estado` no existe en el dominio Grupo.xml materializado por el diseño y el test lo exige; no se puede arreglar con código Java.`
- ❌ `Lo he arreglado` (token no exacto), pegar el `.java` en la respuesta, editar `Grupo.xml` en vez de devolver `DESIGN-ERROR`, o degradar un error de diseño a `BLOCKED`.

Aplica `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».

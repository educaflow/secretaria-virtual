# Contrato de materialización — de una tarea al árbol del proyecto (feature libre)

Lo lee el **implementador** (README §2.2) y lo consulta el **corrector-build** (README §2.4): cómo materializar UNA tarea según su naturaleza.
Tarea de **tests unitarios** → `tests-code.md`.

---

## 1. Principio: los XML del diseño se copian literalmente, no se regeneran

- Los XML materializados (`design/domains/`, `design/views/`, `design/menus.xml`, `design/data-init/`) son la fuente de verdad: **MUST** copiarlos tal cual; **MUST NOT** reescribirlos desde el `design.md`, reformatearlos ni editarlos una vez colocados (firmas Java ↔ acciones de las vistas, entidades ↔ dominios).
- XML mal: errata pequeña (p.ej. mal formado con forma correcta evidente) → `DESIGN-ERRATA` (§5); si no → `DESIGN-ERROR`.

---

## 2. Principio: el Java/Kotlin se delega en `developer-code-implementer`

**MUST NOT** escribir código Java/Kotlin a mano.
En este orden:

1. Cargar con `Skill` cada skill de `## Skills a usar` de la tarea.
2. Invocar `developer-code-implementer` con el `<texto del prompt>` de la tarea **verbatim**, añadiéndole:
   - **Ubicación**: la carpeta exacta de `**Ubicación del código:**` / «Dónde vive el código y por qué», fijada por el diseño; **MUST NOT** moverla; si cree que está mal → `DESIGN-ERROR`.
   - **Superficie cerrada** (§2.1).
   - Ficheros `Acción: Modificar`: solo el delta declarado, conservando el resto; lo preexistente no es «superficie de más».
   - Los XML colocados son contrato fijo (§1).
   - Aplican `CLAUDE.md` y los skills cargados.
   - Ante cualquier bloqueo, parar y reportar (§5).
3. Traducir su estado a tu token (§2.2).

### 2.1 Superficie cerrada

**CRITICAL**: la tarea define la superficie exacta.
- **MUST NOT** crear clases, métodos públicos, acciones ni endpoints que no liste.
- **MUST NOT** renombrar ni cambiar firmas (sobre todo las que ya usa el **test** de la pareja TDD).
- **MUST NOT** clonar patrones de otras piezas «por coherencia».
- Si «haría falta» algo más → `DESIGN-ERROR: {tarea} — superficie insuficiente: {qué y por qué}`.

### 2.2 Traducir el estado de `developer-code-implementer`

La primera línea de su resultado se traduce a tu token (lista → `../prompts/implementador.md`, `../prompts/corrector-build.md`):

| Estado del delegado | Tu token |
|---|---|
| `DONE: <n> pasos implementados` | Sigue: implementador `DONE` cuando la tarea quede completa; corrector-build `CORREGIDO`. |
| `ERROR: falta el plan`, `BLOCKED: rama protegida <rama>`, `BLOCKED: paso <n> — <qué necesita>` | Según el motivo: del diseño → `DESIGN-ERRATA` si es errata pequeña, si no `DESIGN-ERROR`; del entorno → `BLOCKED`. |
| `STOP-LIMIT: 3 reintentos del paso <n> — <historial>` | `STOP-LIMIT`. |

---

## 3. Regla TDD — la tarea de pieza se cierra con su test en verde

→ `tdd-pieza.md` (cárgalo cuando la tarea sea de pieza y su `<texto del prompt>` nombre la tarea de test que la precede).

---

## 4. Materializar según la naturaleza de la tarea

- **XML materializado** (dominio, vista, data-init): `mkdir -p` + `cp` literal al destino (§1). Según `Acción`:
  - `Crear` + no existe → copiar. `Crear` + existe → `CONFLICT: {tarea} — ya existe {ruta}`.
  - `Modificar` + existe → **comprobación de conservación**: todo elemento con nombre del fichero real (campo, enum, finder, panel, botón, acción) está en el XML del diseño salvo los de `## 8. Eliminaciones declaradas` del `design.md`.
    Pasa → sobrescribir.
    Falla → `DESIGN-ERROR: {tarea} — el XML del diseño perdería elementos preexistentes no declarados: {lista}`; **MUST NOT** fusionar a mano.
  - `Modificar` + no existe → `DESIGN-ERROR: {tarea} — la base que el diseño asume no existe: {ruta}`.
- **`menus.xml`**: insertar los `<menuitem>` de `design/menus.xml` en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` antes de `</object-views>`; `name` repetido → `CONFLICT`.
  Validar:
  ```bash
  xmllint --noout --schema ../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd \
    src/main/java/com/educaflow/secretariavirtual/menus/menus.xml
  ```
  Si falla → `BLOCKED: {tarea} — xmllint no valida el menus.xml fusionado: {detalle}`.
- **Java/Kotlin** (cualquier carpeta: `base`, `system`, `subsystem`, `tramites/actos`, `tramites/operaciones`, `tramites/shared`…): §2, y `tdd-pieza.md` si tiene test.
- **Recursos y configuración** (`axelor-config.properties`, plantillas, ficheros estáticos): exactamente lo que dice la tarea; una propiedad nueva va en `axelor-config.properties` con su comentario; un **secreto** nunca en un fichero versionado → `BLOCKED` indicando que va al fichero privado.
- **Tests unitarios**: `tests-code.md`.
- Otros `design.md` como referencia → `SKILL.md` §2.1.

---

## 5. Detenerse y reportar ante un bloqueo

Formato de los tokens y regla de no adivinar → `../prompts/implementador.md`; prioridad de `DESIGN-ERRATA` sobre `DESIGN-ERROR` y prohibición de editar el diseño → `SKILL.md` §2.4; sin pegar código → `agent_docs/sdd-workflow.md` §«Reglas comunes de los subagentes».
Cuándo aplica cada uno:

- `CONFLICT: {tarea} — {qué destino ya existe}` — el destino ya existía antes de la iniciativa (lo decide el usuario).
- `BLOCKED: {tarea} — {motivo}` — bloqueo del **entorno**.
- `STOP-LIMIT: {LIMIT} — {tarea}: {estado}` — el delegado agotó sus reintentos (§2.2) o el test sigue en rojo tras el **LIMIT** de `tdd-pieza.md`.
- `DESIGN-ERROR: {tarea} — {motivo detallado}` — el problema está **en el diseño** (ubicación equivocada, pieza inconsistente, XML mal, superficie insuficiente, base inexistente, XML que perdería elementos preexistentes, test que no cuadra con el diseño, reglas contradictorias) y no se resuelve con código.
- `DESIGN-ERRATA: {tarea}` + líneas `ERRATA:` — errata pequeña.
- `DONE: {tarea}` — solo materializada y, si tiene test, en verde (salvo `tdd-pieza.md` paso 5).

---

## 6. Marcar la tarea en el índice

**Solo al devolver `DONE`**: cambiar en `implementation/tasks.md` la línea de **esta** tarea de `- [ ]` a `- [x]`.
**MUST NOT** tocar las demás ni marcar ante otro token.

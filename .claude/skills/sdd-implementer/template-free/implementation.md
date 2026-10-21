# Contrato de materialización — de una tarea al árbol del proyecto (feature libre)

Lo lee el **implementador** (README §2.2) y lo consulta el **corrector-build** (README §2.4): cómo materializar UNA tarea según su naturaleza.
Tarea de **tests unitarios** → `tests-code.md`.

---

## 1. Principio: los XML del diseño se copian literalmente, no se regeneran

- Los XML materializados (`design/domains/`, `design/views/`, `design/menus.xml`, `design/data-init/`) son la fuente de verdad: **MUST** copiarlos tal cual; **MUST NOT** reescribirlos desde el `design.md`, reformatearlos ni editarlos una vez colocados (firmas Java ↔ acciones de las vistas, entidades ↔ dominios).
- XML mal: errata pequeña → `DESIGN-ERRATA` (§5); si no → `DESIGN-ERROR`.

---

## 2. Principio: el Java/Kotlin se delega en `developer-code-implementer`

**MUST NOT** escribir código Java/Kotlin a mano. En este orden:

1. Cargar con `Skill` cada skill de `## Skills a usar` de la tarea.
2. Invocar `developer-code-implementer` con el `<texto del prompt>` de la tarea **verbatim**, añadiéndole:
   - **Ubicación**: la carpeta exacta de `**Ubicación del código:**` / «Dónde vive el código y por qué», fijada por el diseño. **MUST NOT** moverla; si cree que está mal → `DESIGN-ERROR`.
   - **Superficie cerrada** (§2.1).
   - Ficheros `Acción: Modificar`: editar lo existente añadiendo/cambiando **solo** el delta declarado y conservando el resto; lo preexistente no es «superficie de más».
   - Los XML colocados son contrato fijo (§1).
   - Aplican `CLAUDE.md` y los skills cargados.
   - Ante cualquier bloqueo, parar y reportar (§5).

### 2.1 Superficie cerrada

**CRITICAL**: la tarea define la superficie exacta.
- **MUST NOT** crear clases, métodos públicos, acciones ni endpoints que no liste.
- **MUST NOT** renombrar ni cambiar firmas (sobre todo las que ya usa el **test** de la pareja TDD).
- **MUST NOT** clonar patrones de otras piezas «por coherencia».
- Si «haría falta» algo más → `BLOCKED: {tarea} — superficie insuficiente: {qué y por qué}`.

---

## 3. Regla TDD — la tarea de pieza se cierra con su test en verde

Si la tarea es de **pieza** y su `<texto del prompt>` nombra la **tarea de test** que la precede (fase red ya materializada), tras `developer-code-implementer` **MUST**:

1. Ejecutar **solo** ese test (patrón por FQN; `agent_docs/deploy.md`):
   ```bash
   ./gradlew test --tests '<FQN de la clase de test>'
   ```
   **MUST NOT** usar `clean build` (es del verificador-build) ni arrancar la app.
2. Pasa → `DONE`.
3. Falla por la **producción** → volver al paso 2 de §2 con el fallo concreto, **LIMIT 3 intentos**; si sigue en rojo → `BLOCKED: {tarea} — el test <Clase>Test sigue en rojo: {fallo}`.
4. Falla porque el **test no cuadra con el diseño** (firma o mensaje que el diseño no declara) → **MUST NOT** adaptar el test ni la pieza (→ `tests-code.md` §3): `DESIGN-ERRATA` si es errata pequeña, si no `BLOCKED` explicando la divergencia.
5. No compila porque falta **otra** pieza de una tarea posterior (dependencia cruzada) → anotarlo en el resumen y `DONE`; lo cierra el verificador-build.

- ✅ CORRECTO: `DONE: task_04.md` — «`AvisoGlobalServiceImplTest` 6/6 en verde».
- ❌ INCORRECTO: `DONE` sin haber ejecutado el test (no se sabe si la pieza cumple).
- ❌ INCORRECTO: cambiar el mensaje del test para que coincida con el de la pieza (el mensaje lo fija la spec).

---

## 4. Materializar según la naturaleza de la tarea

- **XML materializado** (dominio, vista, data-init): `mkdir -p` + `cp` literal al destino (§1). Según `Acción`:
  - `Crear` + no existe → copiar. `Crear` + existe → `CONFLICT: {tarea} — ya existe {ruta}`.
  - `Modificar` + existe → **comprobación de conservación**: todo elemento con nombre del fichero real (campo, enum, finder, panel, botón, acción) está en el XML del diseño salvo los de `## 8. Eliminaciones declaradas` del `design.md`. Pasa → sobrescribir. Falla → `CONFLICT: {tarea} — el XML del diseño perdería elementos preexistentes no declarados: {lista}`. **MUST NOT** fusionar a mano.
  - `Modificar` + no existe → `BLOCKED: {tarea} — la base que el diseño asume no existe: {ruta}`.
- **`menus.xml`**: insertar los `<menuitem>` de `design/menus.xml` en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` antes de `</object-views>`; `name` repetido → `CONFLICT`. Validar:
  ```bash
  xmllint --noout --schema ../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd \
    src/main/java/com/educaflow/secretariavirtual/menus/menus.xml
  ```
- **Java/Kotlin** (cualquier carpeta: `base`, `system`, `subsystem`, `tramites/shared`…): §2, y §3 si tiene test.
- **Recursos y configuración** (`axelor-config.properties`, plantillas, ficheros estáticos): exactamente lo que la tarea dice; una propiedad nueva va en `axelor-config.properties` con su comentario; un **secreto** nunca en un fichero versionado → `BLOCKED` indicando que va al fichero privado.
- **Tests unitarios**: `tests-code.md`.
- Otros `design.md` como referencia → `SKILL.md` §2.1.

---

## 5. Detenerse y reportar ante un bloqueo

Formato de los tokens y regla de no adivinar → `SKILL.md` §9 "Fase 4"; prioridad de `DESIGN-ERRATA` sobre `DESIGN-ERROR` y prohibición de editar el diseño → `SKILL.md` §2.4.
Cuándo aplica cada uno:

- `CONFLICT: {tarea} — {qué destino ya existe o qué se perdería}` — sobrescritura (lo decide el usuario).
- `BLOCKED: {tarea} — {motivo}` — bloqueo del **entorno** o test en rojo irreducible (§3).
- `DESIGN-ERROR: {tarea} — {motivo detallado}` — el problema está **en el diseño** (ubicación equivocada, pieza inconsistente, XML mal, reglas contradictorias) y no se resuelve con código.
- `DESIGN-ERRATA: {tarea}` + líneas `ERRATA:` — errata pequeña.
- `DONE: {tarea}` — solo materializada y, si tiene test, en verde (salvo §3 paso 5).

Sin pegar código en la respuesta → `SKILL.md` §2.3.

---

## 6. Marcar la tarea en el índice

**Solo al devolver `DONE`**: cambiar en `implementation/tasks.md` la línea de **esta** tarea de `- [ ]` a `- [x]` (con `Edit`). **MUST NOT** tocar las demás ni marcar ante otro token.

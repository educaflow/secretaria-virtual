# Parte del diseño — vistas (`views/*.xml` + `menus.xml`)

Contrato de las vistas del diseño: reglas de creación de `views/*.xml` y `menus.xml` (§1), checklist del diseñador (§2) y comprobaciones y detectores del verificador, incluida la auditoría **ASCII Layout** (§3).
La técnica (nombres, plantillas de form/grid, PI `sv-*`, procedimiento ASCII Layout) no se repite aquí: su fuente de verdad es `k-vistas`, en particular `forms.md`.
Quién lo lee → `README.md` §2.

> **REQUIRED — coherencia con `k-vistas`.** Este fichero resume reglas cuya fuente de verdad son `k-vistas` (`SKILL.md`, `forms.md`, `actions.md`, `menus.md`) y `agent_docs/view-rules.md`: si se modifica algo aquí o allí, **MUST** mantenerse sincronizados.

---

## 1. Reglas de creación

### 1.1 Organización de ficheros: un `<action-view>` por fichero

- Cada `<action-view>` vive en su fichero `views/{Variante}-{Entidad}.xml` (nomenclatura de `k-vistas` SKILL.md) con el grid, el form y las acciones que solo usa él (bloque maestro y los de sus detalles).
- Excepción: `Ref@…-grid` + `Ref@…-form`, sin `<action-view>`, van juntas en `views/Ref-{Entidad}.xml`.

- ✅ CORRECTO: `Main-Bar.xml` (con los bloques de sus detalles `Bar.Hijo`); `Ref-Bar.xml`.
- ❌ INCORRECTO: `Bar.xml`, `Bar-Pendiente.xml` o `Bar-ref.xml` (no siguen `{Variante}-{Entidad}.xml`).
- ❌ INCORRECTO: `Main-Bar.xml` con dos `<action-view>` dentro (un `<action-view>` por fichero).

### 1.2 Menús en el fichero único del proyecto

- **Todos** los `<menuitem>` viven en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` (`k-vistas/menus.md`); **MUST NOT** crearse `menus-<subsistema>.xml`.
- En la tabla "Ficheros a crear o modificar" del `design.md` los menús son **Modificar** ese fichero; el diseño produce un `menus.xml` con la **porción** a fusionar.

- ✅ CORRECTO: `Modificar | src/main/java/com/educaflow/secretariavirtual/menus/menus.xml | k-vistas (menus.md) | Añadir menú del subsistema foo`
- ❌ INCORRECTO: `Crear | src/main/java/com/educaflow/subsystem/foo/menus/menus-foo.xml` (los menús van en el `menus.xml` único del proyecto).

### 1.3 Marcadores de bloque y sección (PI `sv-*`)

Cada bloque lleva las **cinco PI** una vez cada una y en orden — `<?sv-view?>` → `<?sv-primary-actions?>` → `<?sv-validations?>` → `<?sv-rules?>` → `<?sv-remotes?>` — aunque alguna sección quede vacía, y cada acción va tras la PI de su sección (`k-vistas` SKILL.md §"Marcadores de bloque"; `agent_docs/view-rules.md` Categoría 3).
**MUST NOT** rotular bloques con banners de comentarios.

### 1.4 Botones de formulario: patrón `buttons-panel`, nunca la toolbar nativa

"Los botones estándar" del spec (Guardar, Cancelar, Borrar) se traducen **siempre** al patrón fijo de `k-vistas/forms.md`, **nunca** a los atributos nativos del `<form>`:

- `canAttach`/`canBack`/`canDelete`/`canNew`/`canSave`/`canMore` del `<form>` **MUST** ir a `false` (la toolbar nativa **MUST NOT** usarse para guardar/cancelar/borrar).
- El form **MUST** llevar `<panel name="buttons-panel">` con `<button name="btnDelete">`, `<button name="btnCancel">`, `<button name="btnSave">`, cada uno con su `<action-group>` que termina en la acción real del framework (`delete` / `back` / `save` → `force-back` en el form principal; `delete-modal` / `close` / `save-modal` en un form modal).
- La validación de servidor antes de guardar va en el `<action-group>` de `btnSave` (antes de `<action name="save"/>`), **no** en el atributo `onSave` del `<form>`.

- ✅ CORRECTO: `<form ... canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false" canBackOnSave="true">` + `<panel name="buttons-panel">` con los tres `<button>`.
- ❌ INCORRECTO: `<form ... canBack="true" canDelete="true" canSave="true" onSave="...">` sin `buttons-panel` (usa la toolbar nativa y valida en `onSave`).

### 1.5 Validación remota global y cierre `save` → `force-back` (form principal)

La validación remota de save/delete son las **acciones globales** `remote-validationSave-action`/`remote-validationDelete-action` (`DefaultModelController`, `k-validaciones/validaciones.md` §5), **nunca** un `<action-method>` por entidad:

- Form **principal**: el `<action-group>` de `btnSave` incluye `remote-validationSave-action` antes de `save`; el de `btnDelete`, `remote-validationDelete-action` antes de `delete`.
- **MUST NOT** declarar en `views/*.xml` un `<action-method>` de validación por entidad (`…-Remote-validateSave-action`) ni métodos `validateSave`/`validateDelete` en el controlador. Solo las **operaciones custom** (`aprobar`, `rechazar`…) llevan su `Remote-validate<Operacion>-action` y su `@CallMethod`.
- El `<action-group>` de `btnSave` **MUST** terminar con `<action name="force-back"/>` **después** de `<action name="save"/>` (`k-vistas/forms.md`).
- **MUST NOT** cerrar con `back` tras `save`: sale el diálogo «Current changes will be lost». `back` es el cierre de `btnCancel`.
- **Excepción — form abierto por código en popup sin grid** (ningún `<action-view>` que lo abra declara `<view type="grid">`, `VAR-7.2`): cierra `close`, también tras guardar, y entre `save` y `close` **MUST** ir la acción global `remote-refreshTab-action` (`refresh-tab`): `save` → `remote-refreshTab-action` → `close`; `btnCancel` también cierra con `close`. Ver `k-vistas/forms.md` §"Form maestro en popup (abierto desde un `panel-dashlet`)".

- ✅ CORRECTO: `<action-group name="….btnSave-action">` con `Local-validateSave-action` (opcional) → `remote-validationSave-action` → `save` → `force-back`.
- ❌ INCORRECTO: `save` → `force-back` en un popup sin grid (queda abierto), o `save` → `close` sin `remote-refreshTab-action` (el listado no muestra el alta).
- ❌ INCORRECTO: `<action-method name="subsysFoo.Main@Bar-Remote-validateSave-action">` llamando a `BarController.validateSave` (validación por entidad en vez de la acción global).

### 1.6 Forms modales de detalle (`save-modal`/`delete-modal`)

En el form **modal** de un detalle editado desde un `panel-related` (razón de capas en `design-contract.md` §5):

- **MUST NOT** usarse `remote-validation*` en ningún `<action-group>` del modal: el maestro puede no existir aún en BD.
- El `Local-validate*` del modal **MUST** duplicar **todas** las V del detalle evaluables en cliente (obligatorios, formatos, comparaciones entre campos y con `__parent__`). Ver `k-vistas/forms.md` §"Form modal" y `k-validaciones/validaciones.md` §3.

### 1.7 Maquetación del `<form>`: ASCII Layout

- Antes de escribir cada `<form>`, el diseñador **MUST** maquetar cada panel con «Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML» de `k-vistas/forms.md`: campos agrupados por semántica, `colSpan` según la tabla de proporcionalidad (un código/número corto son 2–3 columnas, no 6 ni 12), cada fila suma 12, bordes de columna alineados entre filas, botones secundarios a la izquierda y principales a la derecha, y con `showIf` **un ASCII Layout por estado**.
- **MUST** incluir el ASCII Layout de los paneles no triviales en el resumen estructural de la vista dentro del `design.md`.
- **MUST NOT** poner `colSpan="6"`/`"12"` por defecto ni dejar campos cortos solos en una fila con hueco injustificado.

- ✅ CORRECTO: en el `design.md`, junto al resumen de `Main-Bar.xml`, un bloque ` ```aaa...bbbbbb ← code(3)+colOffset(3)+name(6)``` ` y el `<form>` con `colSpan`/`colOffset` que coinciden con él.
- ❌ INCORRECTO: todos los `<field>` a `colSpan="6"` o sin `colSpan`, sin ASCII Layout (`colSpan` por defecto en vez de por proporcionalidad).

### 1.8 Vistas existentes que se modifican

- Una vista con fila `Acción: Modificar` sigue la regla del **fichero completo resultante** de `design-contract.md` §1.3: el real de `src/main/...` como base más el delta, conservando lo no cubierto por el delta o por "Eliminaciones declaradas".
- La auditoría ASCII Layout (§1.7 y §3.g) se aplica al `<form>` **resultante**, campos preexistentes incluidos; recolocarlos sin causa en el delta es fallo de mínima intrusión.

---

## 2. Checklist de vistas

El diseñador lo aplica antes de dar el diseño por terminado (**MUST NOT** terminarlo con algún punto sin cumplir); el verificador lo reaplica mediante §3.

- [ ] Un `<action-view>` por fichero, `Ref@…` en `Ref-{Entidad}.xml` (§1.1).
- [ ] Menús como "Modificar" el `menus.xml` único (§1.2).
- [ ] Cinco PI `sv-*` por bloque, en orden (§1.3).
- [ ] `can*` a `false` y `buttons-panel`, sin `onSave` (§1.4).
- [ ] Form principal: `remote-validation*` y `save` → `force-back` (§1.5).
- [ ] Modal: sin `remote-validation*`, `Local-validate*` completo (§1.6).
- [ ] ASCII Layout por `<form>` y en el `design.md` (§1.7).

---

## 3. Verificación de las vistas

→ `vistas-verificacion.md` (cárgalo cuando, como verificador, apliques `validacion.md` §2.f o, como corrector, ajustes un fallo de vista): comprobaciones, detectores y auditoría ASCII Layout.

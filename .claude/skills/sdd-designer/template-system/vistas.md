# Parte del diseño — vistas (`views/*.xml` + `menus.xml`)

Contrato de las vistas del diseño: reglas de creación de `views/*.xml` y `menus.xml` (§1), checklist del diseñador (§2) y comprobaciones y detectores del verificador, incluida la auditoría **ASCII Layout** (§3).
La técnica (nombres de vistas y acciones, plantillas de form/grid, PI `sv-*`, procedimiento ASCII Layout) no se repite aquí: la fuente de verdad es `k-vistas`, en particular `forms.md`.
Quién lo lee y para qué → `README.md` §2 (diseñador: §1 y §2; juez y enriquecedor: criterios; verificador: §3; corrector: solo si el fallo afecta a una vista).

> **REQUIRED — coherencia con `k-vistas`.** Este fichero resume reglas cuya fuente de verdad son `k-vistas` (`SKILL.md`, `forms.md`, `actions.md`, `menus.md`) y `agent_docs/view-rules.md`: si se modifica algo aquí o allí, **MUST** mantenerse sincronizados.

---

## 1. Reglas de creación

### 1.1 Organización de ficheros: un `<action-view>` por fichero

- Cada `<action-view>` vive en su propio fichero `views/{Variante}-{Entidad}.xml` (nomenclatura de `k-vistas` SKILL.md), con el grid, el form y las acciones que solo usa él (bloque maestro y, si aplica, los bloques de sus detalles).
- Excepción: `Ref@…-grid` + `Ref@…-form` no tienen `<action-view>` y van juntas en `views/Ref-{Entidad}.xml`.

- ✅ CORRECTO: `Main-Bar.xml` (el `<action-view>` de mantenimiento con su grid, form, acciones y los bloques de sus detalles `Bar.Hijo`); `Ref-Bar.xml` (`Ref@Bar-grid` + `Ref@Bar-form`, sin `<action-view>`).
- ❌ INCORRECTO: `Bar.xml`, `Bar-Pendiente.xml` o `Bar-ref.xml` (no siguen `{Variante}-{Entidad}.xml`).
- ❌ INCORRECTO: `Main-Bar.xml` con dos `<action-view>` dentro.

### 1.2 Menús en el fichero único del proyecto

- **Todos** los `<menuitem>` viven en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml` (`k-vistas/menus.md`); **MUST NOT** crearse `menus-<subsistema>.xml`.
- En la tabla "Ficheros a crear o modificar" del `design.md` los menús aparecen como **Modificar** ese fichero; el diseño produce un `menus.xml` con la **porción** a fusionar.

- ✅ CORRECTO: `Modificar | src/main/java/com/educaflow/secretariavirtual/menus/menus.xml | k-vistas (menus.md) | Añadir menú del subsistema foo`
- ❌ INCORRECTO: `Crear | src/main/java/com/educaflow/subsystem/foo/menus/menus-foo.xml`

### 1.3 Marcadores de bloque y sección (PI `sv-*`)

Cada bloque lleva las **cinco PI** una vez cada una y en orden — `<?sv-view?>` → `<?sv-primary-actions?>` → `<?sv-validations?>` → `<?sv-rules?>` → `<?sv-remotes?>` — aunque alguna sección quede vacía, y cada acción va tras la PI de su sección (`k-vistas` SKILL.md §"Marcadores de bloque"; `agent_docs/view-rules.md` Categoría 3).
**MUST NOT** rotular bloques con banners de comentarios.

### 1.4 Botones de formulario: patrón `buttons-panel`, nunca la toolbar nativa

"Los botones estándar" del spec (Guardar, Cancelar, Borrar) es un término de negocio cuya traducción técnica es **siempre** el patrón fijo de `k-vistas/forms.md`, **nunca** los atributos nativos del `<form>`:

- `canAttach`/`canBack`/`canDelete`/`canNew`/`canSave`/`canMore` del `<form>` **MUST** ir a `false` (la toolbar nativa **MUST NOT** usarse para guardar/cancelar/borrar).
- El form **MUST** llevar `<panel name="buttons-panel">` con `<button name="btnDelete">`, `<button name="btnCancel">`, `<button name="btnSave">`, cada uno con su `<action-group>` que termina en la acción real del framework (`delete` / `back` / `save` → `force-back` en el form principal; `delete-modal` / `close` / `save-modal` en un form modal).
- La validación de servidor antes de guardar va en el `<action-group>` de `btnSave` (antes de `<action name="save"/>`), **no** en el atributo `onSave` del `<form>`.

- ✅ CORRECTO: `<form ... canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false" canBackOnSave="true">` + `<panel name="buttons-panel">` con los tres `<button>` (ver `k-vistas/forms.md`).
- ❌ INCORRECTO: `<form ... canBack="true" canDelete="true" canSave="true" onSave="...">` sin `buttons-panel` (toolbar nativa, aunque "funcione").

### 1.5 Validación remota global y cierre `save` → `force-back` (form principal)

La validación remota de save/delete son las **acciones globales** `remote-validationSave-action`/`remote-validationDelete-action` (las define una única vez `DefaultModelController`, `k-validaciones/validaciones.md` §5), **nunca** un `<action-method>` por entidad:

- Form **principal**: el `<action-group>` de `btnSave` incluye `remote-validationSave-action` antes de `save`; el de `btnDelete`, `remote-validationDelete-action` antes de `delete`.
- **MUST NOT** declarar en `views/*.xml` un `<action-method>` de validación por entidad (`…-Remote-validateSave-action`) ni métodos `validateSave`/`validateDelete` en el controlador. Solo las **operaciones custom** (`aprobar`, `rechazar`…) llevan su `Remote-validate<Operacion>-action` y su `@CallMethod`.
- El `<action-group>` de `btnSave` **MUST** terminar con `<action name="force-back"/>` **después** de `<action name="save"/>`: cierra aunque `save` sea un no-op y `canBackOnSave` no dispare (`k-vistas/forms.md`).
- **MUST NOT** cerrar con `back` tras `save`: pregunta «Current changes will be lost» porque el flag *dirty* aún no está limpio. `back` es el cierre de `btnCancel`.
- **Excepción — form abierto por código en popup sin grid** (ningún `<action-view>` que lo abra declara `<view type="grid">`, coherente con `VAR-7.2`): `back`/`force-back` no hacen nada; cierra `close`, también tras guardar, y entre `save` y `close` **MUST** ir la acción global `remote-refreshTab-action` (`refresh-tab`), porque el cierre del popup no refresca el listado de debajo: `save` → `remote-refreshTab-action` → `close`; `btnCancel` también cierra con `close`. Ver `k-vistas/forms.md` §"Form maestro en popup (abierto desde un `panel-dashlet`)".

- ✅ CORRECTO: `<action-group name="….btnSave-action">` con `Local-validateSave-action` (opcional) → `remote-validationSave-action` → `save` → `force-back`.
- ✅ CORRECTO (popup sin grid): `remote-validationSave-action` → `save` → `remote-refreshTab-action` → `close`.
- ❌ INCORRECTO: `save` → `force-back` en un popup sin grid (el popup queda abierto).
- ❌ INCORRECTO: `save` → `close` sin `remote-refreshTab-action` en un popup sin grid (el listado no muestra el alta).
- ❌ INCORRECTO: `….btnSave-action` que termina en `save` → `back` (diálogo de cambios perdidos tras guardar).
- ❌ INCORRECTO: `<action-method name="subsysFoo.Main@Bar-Remote-validateSave-action">` llamando a `BarController.validateSave` (sustituido por la acción global).

### 1.6 Forms modales de detalle (`save-modal`/`delete-modal`)

En el form **modal** de un detalle editado desde un `panel-related` (razón de capas en `design-contract.md` §5):

- **MUST NOT** usarse `remote-validation*` en ningún `<action-group>` del modal (el maestro puede no existir aún en BD; `save-modal`/`delete-modal` no llaman al servidor).
- El `Local-validate*` del modal **MUST** duplicar **todas** las V del detalle evaluables en cliente (obligatorios, formatos, comparaciones entre campos y con `__parent__`): es el único aviso antes de cerrar el modal. Ver `k-vistas/forms.md` §"Form modal" y `k-validaciones/validaciones.md` §3.

### 1.7 Maquetación del `<form>`: ASCII Layout

- Antes de escribir cada `<form>`, el diseñador **MUST** maquetar cada panel con el «Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML» de `k-vistas/forms.md`: campos agrupados por semántica, `colSpan` según la tabla de proporcionalidad (un código/número corto son 2–3 columnas, no 6 ni 12), cada fila suma 12, bordes de columna alineados entre filas, botones secundarios a la izquierda y principales a la derecha, y con `showIf` **un ASCII Layout por estado**.
- **MUST** incluir el ASCII Layout de los paneles no triviales en el resumen estructural de la vista dentro del `design.md`.
- **MUST NOT** poner `colSpan="6"`/`"12"` por defecto ni dejar campos cortos solos en una fila con hueco injustificado.

- ✅ CORRECTO: en el `design.md`, junto al resumen de `Main-Bar.xml`, un bloque ` ```aaa...bbbbbb ← code(3)+colOffset(3)+name(6)``` ` y el `<form>` con `colSpan`/`colOffset` que coinciden con él.
- ❌ INCORRECTO: un `<form>` con todos los `<field>` a `colSpan="6"` o sin `colSpan`, sin ASCII Layout y con campos cortos ocupando media fila.

### 1.8 Vistas existentes que se modifican

- Una vista con fila `Acción: Modificar` sigue la regla del **fichero completo resultante** de `design-contract.md` §1.3: el real de `src/main/...` como base más el delta, conservando lo no cubierto por el delta o por "Eliminaciones declaradas".
- La auditoría ASCII Layout (§1.7 y §3.g) se aplica al `<form>` **resultante**, campos preexistentes incluidos; recolocarlos sin causa en el delta es un fallo de mínima intrusión.

---

## 2. Checklist de vistas

El diseñador lo aplica antes de dar el diseño por terminado (**MUST NOT** terminarlo con algún punto sin cumplir); el verificador lo reaplica mediante §3.

- [ ] ¿Un `<action-view>` por fichero `views/{Variante}-{Entidad}.xml`, y las `Ref@…` juntas en `Ref-{Entidad}.xml` (§1.1)?
- [ ] ¿Los menús figuran en la tabla del `design.md` como "Modificar" el `menus.xml` único, no como `menus-<subsistema>.xml` (§1.2)?
- [ ] ¿Cada bloque lleva las cinco PI `sv-*` una vez y en orden, con cada acción tras la PI de su sección (§1.3)?
- [ ] ¿Cada `<form>` tiene los `can*` a `false` y su `buttons-panel` con `btnDelete`/`btnCancel`/`btnSave`, sin validación de servidor en `onSave` (§1.4)?
- [ ] ¿`btnSave`/`btnDelete` del form principal usan `remote-validation*`, sin `<action-method>` de validación por entidad, y `btnSave` termina en `force-back` (nunca `back`) tras `save` (§1.5)?
- [ ] ¿Cada form modal de detalle no lleva `remote-validation*` y su `Local-validate*` duplica todas las V evaluables en cliente (§1.6)?
- [ ] ¿Cada `<form>` está maquetado con ASCII Layout dibujado antes del XML, y el `design.md` incluye el de los paneles no triviales, coherente con los `colSpan`/`colOffset` (§1.7)?

---

## 3. Verificación de las vistas

Lo aplica el **verificador** sobre `design/views/*.xml`, `design/menus.xml` y los resúmenes estructurales del `design.md` (lo invoca `validacion.md` §2.f).
Cada punto incumplido es un **fallo** a reportar con su ubicación; el **corrector** ajusta cada corrección a la regla de §1 correspondiente.
La validación XSD ya la cubre `validate.sh` (`validacion.md` §1).

- **a) Estructura de ficheros y PI** (§1.1, §1.2, §1.3).
- **b) Botones de formulario** (§1.4). Un `<form>` con algún `can(Back|Delete|Save)="true"` o con `onSave` es un **fallo bloqueante**, aunque funcione. Detector:
  ```bash
  grep -nE '<form .*can(Back|Delete|Save)="true"' .sdd/drafts/{iniciativa}/design/views/*.xml
  ```
  Cualquier coincidencia es un fallo a reportar.
- **c) Validación remota por entidad** (§1.5). Un `<action-method>` de validación por entidad para save/delete es un fallo (corrección: sustituirlo por la acción global). Detector:
  ```bash
  grep -nE 'Remote-validate(Save|Delete)-action' .sdd/drafts/{iniciativa}/design/views/*.xml
  ```
  Cualquier coincidencia es un fallo a reportar.
- **d) Coherencia acción ↔ método** (`k-vistas/actions.md` §"Convenciones de nombres para las acciones", patrón `Remote-{nombreFuncionJava}`). En cada `<action-method>` el segmento `Remote-{X}` del `name` **MUST** coincidir con el `method="X"` del `<call>`; la validación de una operación custom se llama `validate<Operacion>` (nunca `validarAntesDe<Operacion>` ni variantes). Detector:
  ```bash
  for f in .sdd/drafts/{iniciativa}/design/views/*.xml; do
    sed -n 's/.*-Remote-\([A-Za-z0-9_]*\)-action".*/A \1/p; s/.*<call [^>]*method="\([A-Za-z0-9_]*\).*/M \1/p' "$f" \
    | awk -v f="$f" '$1=="A"{e=$2} $1=="M"{if(e!="" && $2!=e) print f": la accion Remote-"e"-action llama al metodo "$2; e=""}'
  done
  ```
  Cualquier línea impresa es un fallo a reportar (corrección: renombrar el método del controlador —en `design.md` y en el `<call>` si también estuviera mal— para que coincida con el `{nombreFuncionJava}` del nombre de la acción).
- **e) Cierre tras guardar** (§1.5): `save` → `force-back` en el form principal, nunca `back`; sin `<view type="grid">` en el `<action-view>` del fichero, `save` → `remote-refreshTab-action` → `close`. Detector (marca los grupos cuyo `save` no va seguido del cierre que toca):
  ```bash
  for f in .sdd/drafts/{iniciativa}/design/views/*.xml; do
    if grep -q '<view type="grid"' "$f"; then cierre=force-back; else cierre=close; fi
    awk -v f="$f" -v c="$cierre" '
      /<action-group name="[^"]*-btnSave-action"/{inbtn=1; save=0; refresh=0; next}
      inbtn && /<action name="save"\/>/{save=1; refresh=0; next}
      inbtn && save==1 && c=="close" && refresh==0 && /<action name="remote-refreshTab-action"\/>/{refresh=1; next}
      inbtn && save==1 && $0 ~ "<action name=\"" c "\"/>"{ if(c=="close" && refresh==0) print f": btnSave cierra con close sin remote-refreshTab-action tras save"; save=0; next}
      inbtn && save==1 && /<action name="(back|force-back|close)"\/>/{print f": btnSave cierra tras save sin "c; save=0; next}
      inbtn && save==1 && refresh==0 && /<action name=/{print f": btnSave ejecuta otra acción entre save y "c; save=0; next}
      inbtn && /<\/action-group>/{ if(save==1) print f": btnSave termina en save sin "c; inbtn=0; save=0 }
    ' "$f"
  done
  ```
  Cualquier línea impresa es un fallo a reportar (corrección: `<action name="force-back"/>` tras `save`, o `<action name="remote-refreshTab-action"/>` + `<action name="close"/>` si el form no tiene grid).
- **f) Forms modales de detalle** (§1.6). En cada `<action-group>` que termine en `save-modal`/`delete-modal`: la presencia de `remote-validation*` es un fallo; la **ausencia** de un `Local-validate*` que cubra todas las V evaluables en cliente es un fallo.
- **g) Auditoría de layout (ASCII Layout)** (§1.7). **MUST** aplicarla a **cada `<form>`** (incluidos los modales de detalle y los `Ref@…-form`), siguiendo la «Dirección de auditoría» de `k-vistas/forms.md` (léelo antes: `.claude/skills/k-vistas/forms.md`):
  1. Por cada `<panel>`, `<panel-related>` y `buttons-panel`, **reconstruye el ASCII Layout** desde los `colSpan`/`colOffset` reales del XML, con la notación de `forms.md` (una letra por campo repetida `colSpan` veces, `.` por columna vacía de `colOffset`; con `showIf`, **un dibujo por estado**, con los paneles condicionales en bloques separados).
  2. **Pasa sobre el dibujo reconstruido el «Checklist de maquetación» de `forms.md`**: cada fila suma 12, campos relacionados en la misma fila, ningún `colSpan` inflado, ningún campo solo con hueco injustificado, bordes alineados entre filas y con los paneles condicionales, botones secundarios a la izquierda y principales a la derecha.
  3. **Imagina el render** de cada estado. Un campo solo a mitad de pantalla, una fila que se queda en 9 con un campo relacionado en la siguiente, o un condicional suelto envuelto en un **panel anidado propio** (en vez de ir al borde de su fila con el `showIf` en el campo, `forms.md` §huecos en el grid) son fallos aunque el dibujo declarado coincida con el XML: **coincidir no es cumplir**. Una nota en prosa del `design.md` que «explique» el hueco **no exime**.
  4. **Comprueba la coherencia con el `design.md`**: los ASCII Layout declarados **MUST** coincidir con los `colSpan`/`colOffset` del XML (si no, fallo: el diseño miente sobre su layout); un panel no trivial sin ASCII Layout declarado es un fallo.
  5. Reporta cada incumplimiento **incluyendo el ASCII Layout reconstruido** como evidencia y citando la regla del checklist incumplida.

  **MUST NOT** validar el layout "a ojo" leyendo `colSpan` sueltos sin reconstruir el dibujo: sin él no se ven los huecos, los bordes desalineados ni las filas que no suman 12.

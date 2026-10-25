# Estructura y patrones básicos de los formularios en el proyecto

## Índice

- Plantilla básica de un formulario
- Form modal (entidad hija en `panel-related`)
- Form maestro en popup (abierto desde un `panel-dashlet`)
- Botones principales y secundarios; botones condicionales por estado
- Nombre de los formularios
- Layout y diseño de formularios
- CRITICAL: Campos condicionales y el problema de los huecos en el grid
- Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED)
- Principios de diseño visual de formularios
- `<panel-related>`
- Campos (`field`) y widgets clave en este proyecto
- Auditoría del ASCII Layout de un form existente
- Referencias

## Plantilla básica de un formulario

```xml
<form name="subsysSistemaEducativo.Main@Ciclo-form" title="Ciclo" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" width="large" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false" canBackOnSave="true">
    <panel name="Ciclo" title="Ciclo">
        <field name="code"/>
        <field name="name"/>
    </panel>

    <panel name="otroPanel" title="Otro panel">
        <field name="centro" form-view="subsysCommon.Ref@Centro-form" grid-view="subsysCommon.Ref@Centro-grid"/>
        <field name="grado" colOffset="6" colSpan="4" grid-view="subsysSistemaEducativo.Ref@Grado-grid" domain="(self.code='D' OR self.code='E')"/>
        <field name="nivel" colSpan="4" grid-view="subsysSistemaEducativo.Ref@Nivel-grid" showIf="grado.code=='D'" requiredIf="grado.code=='D'" domain="(self.code='D' OR self.code='E')"/>
    </panel>

    <panel-related name="cursos" field="cursos" title="Cursos" newButtonTitle="Añadir un nuevo curso" grid-view="subsysSistemaEducativo.Main@Ciclo.Curso-grid" form-view="subsysSistemaEducativo.Main@Ciclo.Curso-form" colSpan="12" showFooter="false" canEdit="false" canRemove="false" forceEdit="true"/>

    <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
        <button name="btnDelete" title="Borrar" onClick="subsysSistemaEducativo.Main@Ciclo-btnDelete-action" css="btn-danger" colSpan="2" outline="true" showIf="(id!=null) || (cid!=null)"/>
        <button name="btnCancel" title="Cancelar" onClick="subsysSistemaEducativo.Main@Ciclo-btnCancel-action" colSpan="2" colOffset="6" outline="true"/>
        <button name="btnSave" title="Guardar" onClick="subsysSistemaEducativo.Main@Ciclo-btnSave-action" colSpan="2"/>
    </panel>
</form>
```

Reglas del form principal:
- `<form>` lleva todos los atributos de la plantilla (`width`, `canAttach`, `canBack`, `canDelete`, `canNew`, `canSave`, `canMore`, `canBackOnSave`) con esos valores, y `<panel-related>` los suyos (`colSpan`, `showFooter`, `canEdit`, `canRemove`, `forceEdit`) (`VAR-5.1`, `agent_docs/view-rules.md`).
  `newButtonTitle` va si puede crear y falta con `canNew="false"` (`VAR-8.2`).
  `canBackOnSave="true"` solo en el form principal que tiene `btnSave` (el maestro de solo consulta, sin `btnSave`, no lo lleva); el modal no lo lleva y sí lleva `onNew` (§"Form modal").
  - ❌ INCORRECTO: `<panel-related>` sin `showFooter="false"` (falta un atributo de la plantilla).
- `btnDelete` lleva `showIf="(id!=null) || (cid!=null)"` (`VAR-5.1`): `id` es el registro ya guardado y `cid` el id temporal de uno nuevo.
- Secuencias de los `action-group` de los botones (`VAR-7.2`):
  - `btnSave`: [`Local-validateSave-action`] → `remote-validationSave-action` → `save` → `force-back`; **MUST** `force-back` y **MUST NOT** `back`.
  - `btnDelete`: `remote-validationDelete-action` → `delete`.
  - `btnCancel`: `back`, o `close` **solo** si el form no lleva `btnSave` **y** su `action-view` no declara ninguna `<view type="grid">`.
  - Form abierto por código en popup sin grid (maestro abierto por código): `btnSave` = [`Local-validateSave-action`] → `remote-validationSave-action` → `save` → `remote-refreshTab-action` → `close`; `btnCancel` = `close`.
  Motivo de cerrar con `force-back` tras `save`: sin cambios `save` es no-op y `canBackOnSave` no cierra, y tras `save` el form sigue *dirty*, así que `back` preguntaría por cambios perdidos; `back` se reserva para `btnCancel`.
- Prohibición de un `<action-method>` propio para validar, persistir o borrar (`VAR-2.5`/`VAR-7.3`) → `actions.md` §"Acciones predefinidas del framework de Axelor"; globales en `k-validaciones/validaciones.md` §4-§5.
- **CRITICAL** — `back`/`force-back` son solo del form principal; en el modal `btnSave` cierra con `save-modal` y `btnCancel` con `close` (§"Form modal"). Antes de elegir el cierre mira de qué form se trata.
  - ❌ INCORRECTO (principal): `btnCancel` = `force-back` (pierde los cambios sin avisar)
  - ❌ INCORRECTO (modal): `save` → `force-back` (`save` persiste el maestro, que puede no existir aún en BD)
- `onClick` de los botones: `{marcadorMódulo}.[Main|otra variante]@{EntidadJerárquica}-{btnXxx}-action`, con la misma variante que el form (`VAR-7.1`); jerarquía → `SKILL.md` §"Jerarquía de modelos".
- **Botones gemelos** (`VAR-7.1`): dos botones con `showIf` excluyentes pueden compartir `action-group`; el `name` de cada uno **MUST** empezar por el `{btnXxx}` del `onClick`.
  - ✅ CORRECTO: `btnCancelAlta`/`btnCancelSalir` → `…-btnCancel-action`
  - ❌ INCORRECTO: `btnAltaCancel` con `onClick="…-btnCancel-action"` (no empieza por `btnCancel`)
- Los paneles llevan un `name` semántico (la entidad o su rol: `Ciclo`, `panelModoX`), nunca genérico (`panel1`, `nombrePanel`) (`VAR-6.5`).
- Campos relacionales (`grid-view`/`form-view` → `Ref@…`, `VAR-6.3`) → `SKILL.md` §"Vistas de referencia".

## Form modal (entidad hija en `panel-related`)

```xml
<form name="subsysSistemaEducativo.Main@Ciclo.Curso-form" title="Curso" model="com.educaflow.subsystem.sistemaeducativo.db.Curso" width="large" onNew="subsysSistemaEducativo.Main@Ciclo.Curso-onNew-action" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false">
    <panel name="Curso" title="">
        <field name="ciclo" showIf="false"/>
        <field name="code" colSpan="3"/>
        <field name="name" colSpan="6" colOffset="3"/>
    </panel>
    <!-- buttons-panel igual que el del form principal, con los onClick de Ciclo.Curso -->
</form>
```

Diferencias con el principal (`VAR-6.4`): sin `canBackOnSave`, con `onNew` (inyecta el padre al crear), campo padre con `showIf="false"`, y sin `<action-view>` propio (lo abre el `panel-related` del padre).
Excepción: el **detalle de solo lectura** (form de detalle sin ningún `<button>`, p.ej. `subsysFirmas.Pendiente@TareaFirma.DocumentoFirma-form`) no lleva `buttons-panel` ni `onNew` (`VAR-6.1`, `VAR-6.4`).

Botones (`VAR-7.2`): `btnSave` = [`Local-validateSave-action`, solo si hay validaciones de cliente] → `save-modal`; `btnDelete` termina en `delete-modal`; `btnCancel` = `close`.
Por qué el modal no llama al servidor → `actions.md` §"Acciones predefinidas del framework de Axelor".

**CRITICAL — en el modal la validación cliente es la única antes de cerrar, y por eso MUST ser lo más completa posible:**
- **MUST NOT** incluir `remote-validationSave-action`/`remote-validationDelete-action` en sus action-groups: el maestro puede no existir aún en BD.
- El `Local-validateSave-action` del modal **MUST** duplicar **todas** las validaciones del detalle evaluables en cliente (obligatorios, formatos, comparaciones entre campos y con el padre vía `__parent__`), aunque repitan las del servidor.
  Patrones P1–P6 en `k-validaciones/examples/ejemplos-validaciones.md` (P4 para comparar con el padre).

## Form maestro en popup (abierto desde un `panel-dashlet`)

Un form maestro cuyo `<action-view>` declara `<view-param name="popup" value="true"/>` (p.ej. `subsysCommon.Main@CentroUsuario-form` desde `Main@Centro-form`) se abre en popup, donde `back`/`force-back`/`canBackOnSave` no cierran: guarda como maestro y cierra como detalle (`VAR-5.1` y `VAR-7.2`, subtipo «maestro en popup»).
- `<action-view>`: **MUST** declarar `<view-param name="popup.show-footer" value="false"/>` (§CRITICAL del pie, abajo).
- `<form>`: sin `canBackOnSave`.
- Guardar: [`Local-validateSave-action`] → `remote-validationSave-action` → `save-modal` (sin colección en memoria del padre, `save-modal` persiste, refresca el grid del dashlet y cierra).
- Cancelar: `close` (no `back`).
- Borrar: igual que el maestro (`delete`).

**CRITICAL — ningún modal muestra el pie «Cerrar»/«Aceptar» de Axelor**: todo popup se cierra con los botones de nuestro `buttons-panel`, así que **MUST** ocultarse el pie según cómo se abra:
- desde un `<panel-related>` → `showFooter="false"` en el `<panel-related>`;
- desde un `<action-view>` con `popup=true` → `<view-param name="popup.show-footer" value="false"/>`;
- desde un controlador → `ActionResponseHelper.doResponseViewFormEnPopup`, que ya lo pasa (**MUST NOT** montar el `ActionView` a mano).

Todo form que se abra en modal, salvo el detalle de solo lectura, **MUST** tener un `buttons-panel` con al menos el botón que lo cierra (Salir/Cancelar con `close`).

## Botones principales y secundarios
- Principales (Guardar, Cancelar) a la derecha del todo; secundarios (Borrar, Imprimir) a la izquierda del todo.
- **MUST** — el último botón principal queda pegado al borde derecho: en la fila de botones la suma de todos los `colOffset` + `colSpan` es 12 (plantilla: 2 + 6 + 2 + 2); con un único botón principal de `colSpan="2"` (p.ej. Salir en un `Ref@…-form`) el `colOffset` **MUST** ser `10`, no 8.
- Siempre Borrar, Cancelar y Guardar salvo que se indique lo contrario o el negocio no lo necesite.
- Los **trámites** no usan este footer (2 paneles de 6 con botones de 3): `k-tipo-expediente/vistas.md` §4.

## Botones condicionales por estado (showIf en botones)

→ `botones-por-estado.md` (cárgalo cuando el `buttons-panel` tenga botones con `showIf`).

## Nombre de los formularios
`{marcadorMódulo}.[Main|Ref|otra variante]@{Entidad}[.{EntidadHija}]*-form` (p.ej. `subsysSistemaEducativo.Pendiente@Ciclo.Curso-form`) — regla general, marcador de módulo, excepciones (`exp-` del framework de expedientes, nombres propios de Axelor como `user-preferences-form`) y obligatoriedad → `SKILL.md` §"Nombre de las vistas y acciones" (la de `user-preferences-form`, en §"Marcadores de bloque y sección (Processing Instructions)").
`Main` es la pantalla principal y `Ref` la de solo lectura.

## Layout y diseño de formularios
- Los `<field>` y demás widgets van dentro de `<panel>`/`<panel-related>` (`VAR-6.2`); rejilla de 12 columnas (`maquetacion-ascii-layout.md` §"Representar `colOffset` en el ASCII Layout").
- Los botones van en un panel al final del form.

> **CRITICAL — `readonly`/`showIf`/`hideIf`/`hidden`/`required` no son defensas de seguridad**: solo afectan al cliente y la defensa vive en el servidor; para impedir que un campo se envíe **MUST** consultar `k-secure-coding` §3.

## CRITICAL: Campos condicionales y el problema de los huecos en el grid

→ `maquetacion-ascii-layout.md` §"CRITICAL: Campos condicionales y el problema de los huecos en el grid".

## Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED)

→ `maquetacion-ascii-layout.md` §"Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED)", con su notación (§"Representar `colOffset` en el ASCII Layout") y su «Checklist de maquetación» (cárgalo antes de escribir `colSpan`/`colOffset` en un `<form>`).

## Principios de diseño visual de formularios

→ `maquetacion-ascii-layout.md` §"Principios de diseño visual de formularios".

## `<panel-related>`
Para colecciones `<one-to-many>`: rejilla hija dentro del form padre, con `grid-view` y `form-view` específicos (atributos obligatorios en la plantilla de arriba).

## Campos (`field`) y widgets clave en este proyecto

### Atributos
- `domain`: restringe los valores de un relacional con una expresión sobre `self.`; `showIf` referencia los campos del form sin `self.` (ejemplos en la plantilla).
- `widget="binary-link"`: `MetaFile` con carga/descarga; `widget="binary"`: descarga directa del `content`; `x-accept`: restringe tipos (PDF, imagen).
- `widget="Text"`: textos largos (motivos de rechazo).
- `widget="SuggestBox"`: selección asistida en relacionales con `domain`.

### Filtrar las opciones de una `selection`: `selection-in`

`selection-in` deja en el desplegable solo las opciones de la `<selection>` del campo cuyo `value` está en la lista.

- Fijo en el XML: expresión evaluada contra el registro, así que puede depender de otros campos.
  ```xml
  <field name="color" selection="subsysMiSistema.Main@MiEntidad-color-selection" selection-in="['rojo', colorPreferido]"/>
  ```
- Dinámico desde el servidor: el controlador la fija con `actionResponse.setAttr("miCampo", "selection-in", valoresPermitidos)` (normalmente en `onLoad` y en el `onChange` del campo del que depende).
- Admite valores enteros; una lista vacía no filtra.
- **MUST NOT** tomarlo como defensa: si una opción no puede elegirse, se valida en el servicio (`k-secure-coding`).

### Campos de tipo enumerado: `RadioSelect`

Alcance: los `<field>` **editables** de un `<form>`, visibles u ocultos (`hidden="true"`, `showIf="false"`), incluidos los de dentro de un `<editor>`.
No aplica a los de solo lectura (`readonly="true"` propio o de un ancestro, como `<panel readonly="true">`), ni a las columnas de un `<grid>`, ni a los `<field>` hijos de un `<panel-related>`.

- Un `<field>` editable de tipo enumerado (`<enum>` del dominio) **MUST** llevar `widget="RadioSelect"` (`VAR-6.7`).
- Todo `<field>` con `widget="RadioSelect"`, editable o `readonly`, **MUST** fijar `x-direction`: hasta 4 valores `horizontal`; 5 o más `vertical` (`VAR-6.8`).
- Un `<field>` de un `<form>`, editable o `readonly`, **MUST NOT** llevar `widget="SwitchSelect"` (`VAR-6.6`).

Con `tipoJornada` de 3 valores y `motivo` de 6:
- ✅ CORRECTO: `<field name="tipoJornada" colSpan="12" widget="RadioSelect" x-direction="horizontal"/>`
- ❌ INCORRECTO: `<field name="tipoJornada" hidden="true"/>` (oculto no exime)
- ❌ INCORRECTO: `<field name="tipoJornada" colSpan="12" widget="RadioSelect" readonly="true"/>` (lleva `RadioSelect`, falta `x-direction`)
- ❌ INCORRECTO: `<field name="motivo" colSpan="12" widget="RadioSelect" x-direction="horizontal"/>` (6 valores → `vertical`)

### HTML personalizado para mostrar el contenido de un campo
Para mostrar un campo de forma personalizada (un PDF incrustado) se usa `<viewer>` dentro del `<field>`.

```xml
<field name="new" showTitle="false" readonly="true" colSpan="12">
    <viewer depends="documentoOriginal"><![CDATA[
        <>
        <Box as="iframe" height="500" border="0" src={`ws/rest/com.axelor.meta.db.MetaFile/${documentoOriginal.id}/content/download?inline=true&name=${documentoOriginal.fileName}`}></Box>
        </>
    ]]></viewer>
</field>
```

## Auditoría del ASCII Layout de un form existente

→ `auditoria-ascii-layout.md` (cárgalo cuando audites o revises un `<form>` ya escrito).

## Referencias
- `references/form.md` — cárgalo si un atributo del `<form>` o de un panel no está en este fichero.
- `references/widgets.md` — cárgalo al usar un widget o un atributo `x-*` que no está en este fichero.
- `references/extensions.md` — cárgalo al extender o modificar una vista existente sin reescribirla.

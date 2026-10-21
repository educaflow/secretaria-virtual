# Estructura y patrones básicos de los formularios en el proyecto

## Plantilla básica de un formulario

```xml
<form name="subsysSistemaEducativo.Main@Ciclo-form" title="Ciclo" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" width="large" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false" canBackOnSave="true">
    <panel name="Ciclo" title="Ciclo">
        <field name="code"/>
        <field name="name"/>
    </panel>

   <panel name="otroPanel" title="Otro panel">
      <field name="centro" form-view="subsysCentro.Ref@Centro-form" grid-view="subsysCentro.Ref@Centro-grid"  />
      <field name="grado" colOffset="6" colSpan="4"              grid-view="subsysSistemaEducativo.Ref@Grado-grid"  domain="(self.code='D' OR self.code='E')" />
      <field name="nivel" colSpan="4"                            grid-view="subsysSistemaEducativo.Ref@Nivel-grid"  showIf="grado.code=='D'" requiredIf="grado.code=='D'" domain="(self.code='D' OR self.code='E')"/>       
   </panel>

    <panel-related name="modulos" field="modulos" title="Módulos" newButtonTitle="Añadir un nuevo módulo" grid-view="subsysSistemaEducativo.Main@Ciclo.Curso.CursoModulo-grid" form-view="subsysSistemaEducativo.Main@Ciclo.Curso.CursoModulo-form" colSpan="12" showFooter="false" canEdit="false" canRemove="false" forceEdit="true"/>
   
    <panel name="buttons-panel" title="" colSpan="12" showFrame="false" >
        <button name="btnDelete" title="Borrar" onClick="subsysSistemaEducativo.Main@Ciclo-btnDelete-action" css="btn-danger" colSpan="2"  outline="true" showIf="(id!=null) || (cid!=null)"/>
        <button name="btnCancel" title="Cancelar" onClick="subsysSistemaEducativo.Main@Ciclo-btnCancel-action"  colSpan="2" colOffset="6" outline="true"   />
        <button name="btnSave" title="Guardar" onClick="subsysSistemaEducativo.Main@Ciclo-btnSave-action"  colSpan="2"  />
    </panel>
    
</form>
```

Reglas del form principal:
- `<form>` lleva todos los atributos de la plantilla (`width`, `canAttach`, `canBack`, `canDelete`, `canNew`, `canSave`, `canMore`, `canBackOnSave`) con esos valores, y `<panel-related>` los suyos (`newButtonTitle`, `colSpan`, `showFooter`, `canEdit`, `canRemove`, `forceEdit`) (`VAR-5.1`, `agent_docs/view-rules.md`).
  `canBackOnSave="true"` solo en el form principal; el modal no lo lleva y sí lleva `onNew` (§"Form modal").
- `btnDelete` lleva `showIf="(id!=null) || (cid!=null)"` (`VAR-5.1`): `id` es el registro ya guardado y `cid` el id temporal de uno nuevo.
- `btnSave` = [`Local-validateSave-action`] → `remote-validationSave-action` → `save` → `force-back`; `btnDelete` = `remote-validationDelete-action` → `delete` (`VAR-7.2`; detalle de las predefinidas y las globales en `actions.md` §"Acciones predefinidas del framework de Axelor" y `k-validaciones/validaciones.md` §4-§5).
  Motivo del cierre explícito: si no hubo cambios `save` es un no-op y `canBackOnSave` no cierra.
  Motivo de `force-back` y no `back`: tras `save` el form sigue *dirty* y `back` preguntaría por cambios perdidos sobre un registro ya guardado; `back` se reserva para `btnCancel`.
- **MUST NOT** llamar a un `<action-method>` propio (`Remote-…-action`) para validar, persistir o borrar en save/delete (`VAR-2.5`/`VAR-7.3`): el REST `/ws/rest/<FQN>` ya aplica `validate*` con `AllowProperties` → `k-sistemas/controladores.md`, `k-secure-coding`.
- **CRITICAL** — `back`/`force-back` son SOLO del form principal; en el modal `btnSave` cierra con `save-modal` y `btnCancel` con `close` (§"Form modal"). Antes de elegir el cierre mira de qué form se trata.
  - ✅ CORRECTO (principal): `btnSave` = `remote-validationSave-action` → `save` → `force-back`; `btnCancel` = `back`, o `close` **solo** si el form no lleva `btnSave` **y** su `action-view` no declara ninguna `<view type="grid">` (`VAR-7.2`)
  - ✅ CORRECTO (modal): `btnSave` = [`Local-validateSave-action`] → `save-modal`; `btnCancel` = `close`
  - ❌ INCORRECTO (principal): `save` → `back` (diálogo de cambios perdidos sobre un registro ya guardado)
  - ❌ INCORRECTO (principal): `btnCancel` = `force-back` (pierde los cambios sin avisar)
  - ❌ INCORRECTO (modal): `save` → `force-back` (`save` persiste el maestro, que puede no existir aún en BD)
- `onClick` de los botones: `{marcadorMódulo}.Main@{EntidadJerárquica}-{btnXxx}-action` (`VAR-7.1`), con la jerarquía separada por punto (`…Main@Ciclo.Curso-btnDelete-action`) → `SKILL.md` §"Jerarquía de modelos".
- **Botones gemelos** (`VAR-7.1`): dos botones con `showIf` excluyentes pueden compartir `action-group`; el `name` de cada uno **MUST** empezar por el `{btnXxx}` del `onClick` (`btnCancelAlta`/`btnCancelSalir` → `…-btnCancel-action`).
- Los paneles se llaman como la entidad (`name="Ciclo"`), no `nombrePanel1` (`VAR-6.5`).
- Campos relacionales: `form-view` → `Ref@…-form`, `grid-view` → `Ref@…-grid` (`VAR-6.3`).

## Form modal (entidad hija en `panel-related`)

```xml
<form name="subsysSistemaEducativo.Main@Ciclo.Curso-form" title="Curso" model="com.educaflow.subsystem.sistemaeducativo.db.Curso" width="large" onNew="subsysSistemaEducativo.Main@Ciclo.Curso-onNew-action" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false">
    <panel name="Curso" title="">
        <field name="ciclo" showIf="false"/>
        <field name="code" colSpan="3"/>
        <field name="name" colSpan="6" colOffset="3"/>
    </panel>

    <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
        <button name="btnDelete" title="Borrar" onClick="subsysSistemaEducativo.Main@Ciclo.Curso-btnDelete-action" css="btn-danger" colSpan="2" outline="true" showIf="(id!=null) || (cid!=null)"/>
        <button name="btnCancel" title="Cancelar" onClick="subsysSistemaEducativo.Main@Ciclo.Curso-btnCancel-action" colSpan="2" colOffset="6" outline="true"/>
        <button name="btnSave" title="Guardar" onClick="subsysSistemaEducativo.Main@Ciclo.Curso-btnSave-action" colSpan="2"/>
    </panel>
</form>
```

Diferencias con el principal (`VAR-6.4`): sin `canBackOnSave`, con `onNew` (inyecta el padre al crear), campo padre con `showIf="false"`, y sin `<action-view>` propio (lo abre el `panel-related` del padre).

Botones (`VAR-7.2`): `btnSave` = [`Local-validateSave-action`, solo si hay validaciones de cliente] → `save-modal`; `btnDelete` termina en `delete-modal`; `btnCancel` = `close`.
**MUST NOT** `<action-method>` propio para persistir o borrar (`VAR-7.3`).
`save-modal`/`delete-modal` no llaman al servidor y el detalle se valida al guardar el maestro → `actions.md` §"Acciones predefinidas del framework de Axelor".

**CRITICAL — en el modal la validación cliente es la ÚNICA antes de cerrar, y por eso MUST ser lo más completa posible:**
- **MUST NOT** incluir `remote-validationSave-action`/`remote-validationDelete-action` en sus action-groups: el maestro puede no existir aún en BD y la validación fallaría espuriamente.
- El `Local-validateSave-action` del modal **MUST** duplicar **todas** las validaciones del detalle evaluables en cliente (obligatorios, formatos, comparaciones entre campos y con el padre vía `__parent__`), aunque repitan las del servidor: es la única forma de avisar antes de cerrar la ventana.
  Patrones P1–P6 en `k-validaciones/examples/ejemplos-validaciones.md` (P4 para comparar con el padre).

## Form maestro en popup (abierto desde un `panel-dashlet`)

Un form maestro cuyo `<action-view>` declara `<view-param name="popup" value="true"/>` (p.ej. `subsysCommon.Main@CentroUsuario-form` desde `Main@Centro-form`) se abre en el editor popup de Axelor: `back`/`force-back` no hacen nada y `canBackOnSave` no cierra.
Guarda como maestro y cierra como detalle:
- `<action-view>`: **MUST** declarar `<view-param name="popup.show-footer" value="false"/>` (§CRITICAL del pie, abajo).
- `<form>`: sin `canBackOnSave`.
- Guardar: [`Local-validateSave-action`] → `remote-validationSave-action` → `save-modal` (sin colección en memoria del padre, `save-modal` persiste, refresca el grid del dashlet y cierra).
- Cancelar: `close` (no `back`).
- Borrar: igual que el maestro (`delete`).

```xml
<action-view name="subsysCommon.Main@CentroUsuario-action" title="Usuarios" model="com.educaflow.subsystem.common.db.CentroUsuario">
    <view type="grid" name="subsysCommon.Main@CentroUsuario-grid"/>
    <view type="form" name="subsysCommon.Main@CentroUsuario-form"/>
    <view-param name="popup" value="true"/>
    <view-param name="popup.show-footer" value="false"/>
    …
</action-view>

<action-group name="subsysCommon.Main@CentroUsuario-btnCancel-action">
    <action name="close"/>
</action-group>
<action-group name="subsysCommon.Main@CentroUsuario-btnSave-action">
    <action name="remote-validationSave-action"/>
    <action name="save-modal"/>
</action-group>
```

Reglas verificables: `VAR-5.1` y `VAR-7.2` (subtipo «maestro en popup»).

**CRITICAL — ningún modal muestra el pie «Cerrar»/«Aceptar» de Axelor**: todo popup se cierra con los botones de nuestro `buttons-panel`, así que **MUST** ocultarse el pie según cómo se abra:
- desde un `<panel-related>` → `showFooter="false"` en el `<panel-related>`;
- desde un `<action-view>` con `popup=true` → `<view-param name="popup.show-footer" value="false"/>` (modificación nuestra de AOP, `use-editor.tsx`);
- desde un controlador → `ActionResponseHelper.doResponseViewFormEnPopup`, que ya lo pasa (**MUST NOT** montar el `ActionView` a mano).

Todo form que se abra en modal **MUST** tener un `buttons-panel` con al menos el botón que lo cierra (Salir/Cancelar con `close`).

## Botones principales y secundarios
- Principales (Guardar, Cancelar) a la derecha del todo; secundarios (Borrar, Imprimir) a la izquierda del todo (`VAR-6.1`).
- **MUST** — un botón principal queda pegado al borde derecho: `colOffset + colSpan = 12`; con un único botón principal de `colSpan="2"` (p.ej. Salir en un `Ref@…-form`) el `colOffset` **MUST** ser `10`, no 8.
- Siempre Borrar, Cancelar y Guardar salvo que se indique lo contrario o el negocio no lo necesite; puede haber otros botones, distinguiendo por colocación principales de secundarios.
- Los **trámites** no usan este footer (2 paneles de 6 con botones de 3): `k-tipo-expediente/vistas.md` §4; `k-vistas` solo cubre vistas que no son de trámite.

## Botones condicionales por estado (showIf en botones)

Un `<button>` oculto con `showIf` reserva sus columnas igual que un campo (§huecos en el grid): dos gemelos con `colOffset` en un panel plano nunca renderizan bien.

- **MUST** (`VAR-7.5`): si el `buttons-panel` tiene botones con `showIf` (salvo la excepción), agrupa los botones de cada estado en un **panel anidado por estado**, con el `showIf` en el panel y los botones sin `showIf`.
- Los `showIf` de los paneles de estado **MUST** ser mutuamente excluyentes y cubrir entre todos los estados del form; si dos son verdaderos a la vez, salen dos filas de botones.
  - ✅ CORRECTO: `(id == null) && (cid == null)` / `(id != null) || (cid != null)` (negación exacta); también `((id != null) || (cid != null)) && (estado == 'FAIL')` / `… && (estado != 'FAIL')` (partición por el mismo campo)
  - ❌ INCORRECTO: `id == null` / `estado == 'FAIL'` (un registro nuevo en FAIL cumple ambas)
- Cada panel de estado cumple por sí solo §Botones principales y secundarios (secundarios a la izquierda, `colOffset + colSpan = 12`).
- **Excepción**: un botón condicional al principio del panel y sin `colOffset` (el `btnDelete` canónico, un `btnReenviar` en primera posición) no necesita panel: su hueco queda al borde izquierdo.
- `btnDelete*` conserva siempre su `showIf="(id!=null) || (cid!=null)"` aunque viva en un panel de estado (`VAR-5.1`).
- Si el mismo botón lógico aparece en varios paneles, cada `name` **MUST** ser único y empezar por el `{btnXxx}` del `onClick` (`btnSaveAlta`/`btnSaveEdicion`, `btnDelete`/`btnDeleteFail`) (`VAR-7.1`).

- ✅ CORRECTO (form modal de detalle con dos estados):
  ```xml
  <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
      <panel name="buttonsAlta" title="" colSpan="12" showFrame="false" showIf="(id == null) &amp;&amp; (cid == null)">
          <button name="btnCancelAlta" title="Cancelar" onClick="…-btnCancel-action" colSpan="2" colOffset="8" outline="true"/>
          <button name="btnSaveAlta" title="Guardar" onClick="…-btnSave-action" colSpan="2"/>
      </panel>
      <panel name="buttonsEdicion" title="" colSpan="12" showFrame="false" showIf="(id != null) || (cid != null)">
          <button name="btnDelete" title="Borrar" onClick="…-btnDelete-action" css="btn-danger" colSpan="2" outline="true" showIf="(id!=null) || (cid!=null)"/>
          <button name="btnCancelSalir" title="Salir" onClick="…-btnCancel-action" colSpan="2" colOffset="6" outline="true"/>
          <button name="btnSaveEdicion" title="Guardar" onClick="…-btnSave-action" colSpan="2"/>
      </panel>
  </panel>
  ```
  ASCII Layout por estado:
  ```
  Alta:    ........ccgg   ← Cancelar(2, offset8) + Guardar(2)
  Edición: bb......ssgg   ← Borrar(2) + offset(6) + Salir(2) + Guardar(2)
  ```
- ❌ INCORRECTO (gemelos con offset en panel plano: el oculto reserva offset+span y empuja a `btnSave` a una segunda fila):
  ```xml
  <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
      <button name="btnCancelAlta"  title="Cancelar" colSpan="2" colOffset="6" showIf="id == null"/>
      <button name="btnCancelSalir" title="Salir"    colSpan="2" colOffset="6" showIf="id != null"/>
      <button name="btnSave"        title="Guardar"  colSpan="2" showIf="id == null"/>
  </panel>
  ```

## Nombre de los formularios
`{marcadorMódulo}.[Main|Ref|otra variante]@{Entidad}[.{EntidadHija}]*-form` — regla general, marcador de módulo, excepciones (`exp-` del framework de expedientes, nombres propios de Axelor como `user-preferences-form`) y obligatoriedad → `SKILL.md` §"Nombre de las vistas y acciones".

### Marcador de módulo
→ `SKILL.md` §"Marcador de módulo".

| Caso                             | Patrón                                                 | Ejemplo                                             |
|----------------------------------|--------------------------------------------------------|-----------------------------------------------------|
| Pantalla principal               | `{marcadorMódulo}.Main@{Entidad}-form`                        | `subsysSistemaEducativo.Main@Ciclo-form`            |
| Pantalla de Solo lectura         | `{marcadorMódulo}.Ref@{Entidad}-form`                        | `subsysSistemaEducativo.Ref@Ciclo-form`             |
| Otra pantalla distinta           | `{marcadorMódulo}.{Variante}@{Entidad}-form`                    | `subsysSistemaEducativo.Pendiente@Ciclo-form`       |
| Entidad anidada                  | `{marcadorMódulo}.Main@{EntidadPadre}.{EntidadHija}-form`     | `subsysSistemaEducativo.Main@Ciclo.Curso-form`      |
| Entidad anidada de otra pantalla | `{marcadorMódulo}.{Variante}@{EntidadPadre}.{EntidadHija}-form` | `subsysSistemaEducativo.Pendiente@Ciclo.Curso-form` |

## Layout y diseño de formularios
- El layout se organiza con `<panel>` y `<panel-related>`; los `<field>` y demás widgets van dentro de paneles (`VAR-6.2`).
- Rejilla de 12 columnas con `colSpan`/`colOffset` (§Layout de los campos).
- Condicionales `showIf`/`hideIf`/`requiredIf`/`readonlyIf` sobre campos y paneles; ayuda con `<help variant="info|warning|…">`.
- Los botones van en un panel al final del form con `onClick`.

> **CRITICAL — `readonly`/`showIf`/`hideIf`/`hidden`/`required` NO son defensas de seguridad.** Solo afectan al cliente; cualquiera puede enviar cualquier campo a `POST /ws/rest/<FQN>`. La defensa vive en el servidor (`AllowProperties` + asignación incondicional de campos `servidor` en `*ServiceImpl.insert/update` + `validateInsert`/`validateUpdate`): para impedir que un campo se envíe **MUST** consultar `[[k-secure-coding]]` §1-§2.

## CRÍTICO: Campos condicionales y el problema de los huecos en el grid

Los elementos ocultos con `showIf` —campos **y** botones— siguen ocupando sus columnas en el grid CSS: dejan huecos y, si lo que viene detrás ya no cabe, lo desplazan a la fila siguiente (botones: §Botones condicionales por estado).

```xml
<!-- MAL: con campoA oculto, campoB aparece desplazado, con columnas vacías a su izquierda -->
<field name="campoA" colSpan="6" showIf="tipo == 'MODO_X'"/>
<field name="campoB" colSpan="6" showIf="tipo == 'MODO_X' || tipo == 'MODO_Y'"/>
```

Solución: paneles anidados con el `showIf` en el panel; un panel oculto no ocupa espacio.

```xml
<!-- BIEN: un panel por modo; el panel oculto no deja hueco -->
<panel name="panelModoX" colSpan="12" showIf="tipo == 'MODO_X'" showFrame="false">
    <field name="campoA" colSpan="3"/>
    <field name="campoB" colSpan="9"/>
</panel>
<panel name="panelModoY" colSpan="12" showIf="tipo == 'MODO_Y'" showFrame="false">
    <field name="campoB" colSpan="4"/>
    <field name="campoC" colSpan="8"/>
</panel>
```

Cuándo hace falta el panel y cuándo no (el daño de un oculto es desplazar lo que viene detrás en su misma fila):
- **MUST** panel anidado con el `showIf` en el panel cuando detrás del condicional viene otro elemento en la misma fila, o cuando varios campos se muestran de forma exclusiva según otro campo (un panel por estado).
- **MUST NOT** panel anidado cuando el condicional es el último de su fila o el primero sin `colOffset`: el `showIf` (y el `requiredIf`) va directo en el campo. Es el caso normal de un solo campo opcional: se coloca al final de la fila de sus relacionados.
- Un `<panel>` anidado abre siempre fila nueva: envolver un solo campo en un panel para «alinearlo bajo» otro con `colOffset` deja un campo solo a mitad de pantalla y la fila anterior sin completar; es un fallo del checklist.

- ✅ CORRECTO (un solo campo opcional al final de la fila de sus relacionados):
  ```xml
  <field name="categoria" colSpan="6"/>
  <field name="tipo"      colSpan="3" onChange="…-onChange-tipo-action"/>
  <field name="subtipo"   colSpan="3" showIf="tipo.admiteSubtipo" requiredIf="tipo.admiteSubtipo" domain="self.tipo = :tipo"/>
  ```
  ```
  cccccctttsss   ← categoria(6) + tipo(3) + subtipo(3)      [subtipo visible]
  ccccccttt...   ← categoria(6) + tipo(3) + hueco al borde  [subtipo oculto: nada se desplaza]
  ```
- ❌ INCORRECTO (el mismo campo envuelto en un panel «para alinearlo bajo `tipo`»):
  ```xml
  <field name="categoria" colSpan="6"/>
  <field name="tipo"      colSpan="3"/>
  <panel name="subtipoPanel" title="" colSpan="12" showFrame="false" showIf="tipo.admiteSubtipo">
      <field name="subtipo" colOffset="6" colSpan="3" required="true"/>
  </panel>
  ```
  ```
  ccccccttt...   ← suma 9
  ......sss...   ← campo solo a mitad de pantalla, en fila propia
  ```

El mismo campo puede aparecer en varios paneles mutuamente excluyentes (`campoB` arriba): Axelor solo ve uno activo y el binding funciona.

## Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (OBLIGATORIO)

> **Nomenclatura:** el dibujo del layout de un panel se llama **ASCII Layout** (notación en §Representar `colOffset`). Es su nombre único en todo el proyecto: no «boceto ASCII» ni «notación ASCII».

**CRITICAL — MUST** diseñar el layout de cada panel de un `<form>` como ASCII Layout **antes** del XML y **MUST NOT** saltar directamente a poner `colSpan`/`colOffset` en los `<field>`: el XML es solo la traducción mecánica del dibujo.

Por cada panel, en este orden:

1. Lista los campos y agrúpalos por semántica (§Agrupación semántica).
2. Dimensiona cada campo con la tabla de proporcionalidad (§Proporcionalidad).
3. Dibuja cada fila en la rejilla de 12 columnas.
   El **dibujo** de cada fila ocupa siempre las 12 columnas (las vacías con `.`); los **campos** de una fila no tienen que sumar 12 ni se rellenan a la fuerza: cada uno lleva el `colSpan` que su label y su dato necesitan (§Proporcionalidad, §señal de alerta).
4. Alinea el inicio de los campos entre filas (§Alineación vertical).
5. Coloca los botones en su `buttons-panel` (§Botones principales y secundarios, §Representar `colOffset`).
6. Con elementos `showIf` (campos o botones), un ASCII Layout **por estado**, nunca uno solo mezclando estados; dónde va cada condicional → §huecos en el grid y §Botones condicionales por estado.
7. Pasa el checklist. Solo cuando lo cumple todo, tradúcelo a `<field colSpan="…" colOffset="…">`.

**REQUIRED — muestra el ASCII Layout** (en el chat, o en el diseño si estás en el pipeline SDD) antes de que exista el XML.

Ejemplo (código, nombre, dos fechas relacionadas y un motivo largo):
```
aaa...bbbbbb   ← code(3) + colOffset(3) + name(6)     [identificación]
ccccccdddddd   ← fechaInicio(6) + fechaFin(6)         [relacionadas → misma fila]
eeeeeeeeeeee   ← motivo(12)                            [texto libre multilinea → fila propia]
```

### Checklist de maquetación (por panel, antes de escribir el XML)

- [ ] ¿Cada fila está dibujada en las 12 columnas, con los `colSpan` que los campos necesitan y sin rellenar a la fuerza (paso 3)?
- [ ] ¿Los campos relacionados están en la **misma fila** y en su **orden natural** (§Agrupación semántica)?
- [ ] ¿Ningún `colSpan` está **inflado** respecto a su label + valor típico (§Proporcionalidad)?
- [ ] ¿Ningún campo queda **solo en una fila** con mucho hueco sin motivo real (§señal de alerta)?
- [ ] ¿El inicio de los campos se **alinea** entre filas y con los paneles condicionales anidados (§Alineación vertical)?
- [ ] ¿Botones **secundarios a la izquierda** y **principales a la derecha**, con `colOffset + colSpan = 12`?
- [ ] Si hay `showIf`: ¿un ASCII Layout **por cada estado** que cumple todo lo anterior? ¿Cada condicional al borde de su fila con el `showIf` en el elemento, o en un panel anidado por estado (§huecos en el grid)? ¿**Ningún** panel anidado envuelve un solo campo?
- [ ] ¿Dibujaste el ASCII Layout **antes** del XML y los `colSpan`/`colOffset` finales **coinciden** con él?

## Principios de diseño visual de formularios

### Agrupación semántica de campos
Campos relacionados van en la misma fila (o filas contiguas del mismo panel si no caben en 12):
- Nombre + Apellidos
- Fecha de inicio + Fecha de fin
- Slot + PIN (acceso a dispositivo); Slot + Alias (certificado en dispositivo)
- Fichero (subida) + Contraseña; Ruta de un fichero + Contraseña
- Para + En copia + En copia oculta (destinatarios de un correo)

El **orden dentro del grupo** también es parte de la regla, por prioridad:
1. La convención del dominio: Nombre antes que Apellidos; Para, En copia, En copia oculta; Provincia antes que Municipio.
2. La secuencia temporal o lógica: Fecha de inicio antes que Fecha de fin; Slot antes que PIN.
3. De lo general a lo particular: País → Provincia → Municipio → Código postal.

- ✅ CORRECTO: `nombre(4) + apellidos(8)`
- ❌ INCORRECTO: `fechaFin(6) + fechaInicio(6)` (invierte la secuencia temporal)
- ❌ INCORRECTO: `para(12)` / `enCopiaOculta(6) + enCopia(6)` (rompe el orden convencional y separa a uno de los tres)

### Alineación vertical entre filas

La alineación se mide por dónde **empiezan** los campos, no por dónde acaban: los bordes derechos no tienen que coincidir.
Siempre que se pueda, las filas siguientes —en especial los paneles anidados condicionales— repiten el split de la primera (4+8 → 4+8); no es rígida, a veces el contenido justifica otro split.
Si cambias el split de la primera fila, revisa los paneles condicionales.
Es para paneles anidados **con varios campos**: **MUST NOT** usarse para justificar un panel de un solo campo con `colOffset` «para que caiga debajo de» otro (§huecos en el grid).

```
aaaabbbbbbbb   ← campoCorto(4) + selector(8)  [fila 1]
ccccdddddddd   ← campoCorto(4) + contenido(8) [panel modo1: empieza en col 5]
cccceeeeeeee   ← campoCorto(4) + contenido(8) [panel modo2: empieza en col 5]
```
- ✅ CORRECTO: `aabbbbbbbbbb` sobre `aaccccccccc.` (el segundo campo empieza en la col 3 en las dos filas aunque acabe en sitios distintos); `4/3/5` sobre `4/3/5`
- ❌ INCORRECTO: `aaaabbbbbbbb` sobre `ccccccdddddd` (el segundo campo empieza en col 5 y luego en col 7); `4/2/6` sobre `2/6/4` (ningún campo empieza donde el de arriba)

### Representar `colOffset` en el ASCII Layout

Notación única: cada campo es **una letra repetida tantas veces como su `colSpan`** (el cambio de letra marca el borde) y `.` es una **columna vacía**, tanto la de un `colOffset` como la que queda libre al final de la fila.
El `colOffset` son columnas vacías **antes** del campo que fluyen como cualquier celda desde la posición actual. Tiene tres usos:

**1. Hueco a la izquierda del campo (misma fila).** Si `colOffset` + `colSpan` caben en las columnas libres, el campo se queda en la fila:
```
aaa...bbbbbb   ← code(3) + colOffset(3) + name(6)                              [3+3+6 = 12]
aa......bbcc   ← btnBorrar(2) + colOffset(6) + btnCancelar(2) + btnGuardar(2)  [2+6+2+2 = 12]
```
El segundo es el panel de botones: el `colOffset` empuja Cancelar+Guardar a la derecha.

**2. Saltar a la fila siguiente.** Si las celdas del `colOffset` completan la fila, el campo cae al **principio** de la siguiente:
```
aaaaaa......   ← centro(6); el colOffset(6) de grado consume las 6 libres y completa la fila
bbbbcccc....   ← grado(4) arranca la fila siguiente en la columna 1; nivel(4) le sigue
```
Es el `colOffset` de `grado` en la plantilla del Ciclo. El offset **NO se re-aplica** en la fila nueva: **MUST NOT** usarlo esperando alinear a la derecha de la fila siguiente; el hueco se pone en la fila donde se quiere (uso 1).

**3. Dejar un campo solo en su fila.** Para que un campo quede solo **sin inflar su `colSpan`**, el campo **siguiente** lleva `colOffset` igual a las columnas libres:
```
ccc.........   ← centro(3) queda solo: las 9 libres las consume el colOffset(9) del siguiente
dddnnnnaaaaa   ← dniDestinatario(3, colOffset=9) + nombre(4) + apellidos(5) → arranca la fila nueva
```
- ✅ CORRECTO: `<field name="centro" colSpan="3"/>` seguido de `<field name="dniDestinatario" colSpan="3" colOffset="9"/>`
- ❌ INCORRECTO: `<field name="centro" colSpan="12"/>` para dejarlo solo (infla a 12 un campo que pide 3)

Los paneles condicionales se dibujan en bloques separados:
```
aabb........   ← codigo(2) + selector(2)
── MODO_X ──────────────────────
ccdddddddddd   ← campoCorto(2) + campoLargo(10)
── MODO_Y ──────────────────────
cceeeeeeeeee   ← campoCorto(2) + otroCampoLargo(10)
```

### Proporcionalidad al contenido: label + tipo de dato

El `colSpan` refleja el espacio del **título y del valor típico** del campo, no el espacio libre.

| Tipo de campo                    | Ejemplos de título                | Ejemplos de valor        | colSpan orientativo |
|----------------------------------|-----------------------------------|--------------------------|---------------------|
| Número/código muy corto          | "Slot", "Nº"                      | 0, 1, 2                  | **2**               |
| PIN / código corto               | "PIN", "CVV"                      | 1234, AB12               | **3**               |
| DNI / código identificador       | "DNI", "Código"                   | 93882914L                | **3**               |
| Fecha                            | "Fecha inicio"                    | 01/01/2025               | **3**               |
| Nombre corto / identificador     | "Nombre", "Alias"                 | "DNIe", "HSM prod"       | **6–8**             |
| Nombre o descripción media       | "Descripción", "Asunto"           | texto moderado           | **8–10**            |
| Ruta de fichero / path           | "Ruta librería", "Ruta classpath" | /usr/lib/.../opensc.so   | **9–10**            |
| Selector enum largo              | "Tipo", "Estado"                  | "Opción con texto largo" | **4–6**             |
| Widget compacto (binary-link)    | "Fichero"                         | [botón subir]            | **3–4**             |
| Campo de texto libre / multiline | "Motivo", "Observaciones"         | texto largo              | **12**              |

Regla clave: no asignar 12 columnas porque «puede ser largo»; pensar en el valor típico real (un nombre corto rara vez pasa de 20 caracteres → 6-8; una ruta de 40 → 9-10; un enum hace scroll interno; un número muy corto → 2).
En la misma fila no se reparte el espacio a partes iguales: más columnas al campo cuyo valor ocupa más.
- ✅ CORRECTO: `centro(6) + numeroRegistro(3) + fecha(3)`
- ❌ INCORRECTO: `centro(4) + numeroRegistro(4) + fecha(4)` (centro estrecho; los otros dos con espacio de sobra)

### Un campo solo en una fila es una señal de alerta
Si un campo queda solo con mucho espacio a su derecha, probablemente:
1. deba agruparse con un relacionado en la misma fila, o
2. su `colSpan` sea demasiado pequeño para el dato, o
3. haya un campo oculto creando hueco (paneles anidados), o
4. sea un condicional envuelto en un panel anidado propio (quitar el panel; al final de la fila de sus relacionados con el `showIf` en el campo — §huecos en el grid).

Un campo corto (slot, PIN) solo en una fila con 9 columnas vacías **es correcto** si no hay ningún relacionado con el que agruparlo; no se rellena a la fuerza.
Si sí lo hay (un `subtipo` bajo su `tipo`), van en la misma fila.

## `<panel-related>`
Para colecciones `<one-to-many>`: rejilla hija dentro del form padre, con `grid-view` y `form-view` específicos (atributos obligatorios en la plantilla de arriba).

## Campos (`field`) y widgets clave en este proyecto

`<field>` vincula un atributo del modelo al formulario y concentra la UX en sus atributos y widgets.
Un campo siempre va dentro de un panel (`VAR-6.2`).

### Atributos
- `domain`: restringe los valores de un campo relacional con una expresión sobre `self.`: `domain="(self.code='D' OR self.code='E')"`.
- `showIf`: muestra el campo si se cumple la condición, referenciando el campo del form sin `self.`: `showIf="grado.code=='D'"`.
- `widget="binary-link"`: `MetaFile` con carga/descarga; `widget="binary"`: descarga directa del `content`; `x-accept`: restringe tipos (PDF, imagen).
- `widget="RadioSelect"` + `x-direction`: obligatorio en todo enumerado editable (§"Campos de tipo enumerado").
- `widget="Text"`: textos largos (motivos de rechazo).
- `widget="SuggestBox"`: selección asistida en relacionales con `domain`.
- `readonly="true"`: solo lectura.
- `colSpan`/`colOffset`: §Layout de los campos.
- `selection-in`: subsección siguiente.

### Filtrar las opciones de una `selection`: `selection-in`

`selection-in` deja en el desplegable solo las opciones de la `<selection>` del campo cuyo `value` está en la lista.

- Fijo en el XML: expresión evaluada contra el registro, así que puede depender de otros campos.
  ```xml
  <field name="color" selection="subsysMiSistema.Main@MiEntidad-color-selection" selection-in="['rojo', colorPreferido]"/>
  ```
- Dinámico desde el servidor: el controlador la fija con `setAttr` (normalmente en `onLoad` y en el `onChange` del campo del que depende).
  ```java
  List<Integer> valoresPermitidos = miEntidadService.getValoresPermitidos(...);
  actionResponse.setAttr("miCampo", "selection-in", valoresPermitidos);
  ```
- Cliente: si la expresión no empieza por `[` se añaden corchetes; se reevalúa al cambiar el registro; lista vacía o no lista → no filtra; el valor actual se muestra siempre; compara como texto (vale para enteros).
- **MUST NOT** tomarlo como defensa: el servidor no lo comprueba; si una opción no puede elegirse, se valida en el servicio (`k-secure-coding`).

### Campos de tipo enumerado: `RadioSelect`

Alcance: los `<field>` **editables** de un `<form>`, visibles u ocultos (`hidden="true"`, `showIf="false"`), incluidos los de dentro de un `<editor>`.
No aplica a los de solo lectura (`readonly="true"` propio o de un ancestro, como `<panel readonly="true">`), ni a las columnas de un `<grid>`, ni a los `<field>` hijos de un `<panel-related>`.

- Un `<field>` editable de tipo enumerado (`<enum>` del dominio) **MUST** llevar `widget="RadioSelect"` (`VAR-6.7`).
- Todo `<field>` con `widget="RadioSelect"`, editable o `readonly`, **MUST** fijar `x-direction`: hasta 4 valores `horizontal`; 5 o más `vertical` (`VAR-6.8`).

Con `tipoJornada` de 3 valores y `motivo` de 6:
- ✅ CORRECTO: `<field name="tipoJornada" colSpan="12" widget="RadioSelect" x-direction="horizontal"/>`; de solo lectura (`readonly="true"` propio o del panel) el `RadioSelect` es opcional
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

### Layout de los campos: colSpan/colOffset
- `colSpan` = columnas que ocupa el campo; `colOffset` = hueco a su izquierda; rejilla de 12 columnas (`colSpan="6"` es media anchura; centrar = `colOffset="3" colSpan="6"`).
- Qué va en la misma línea, cuántas columnas y cuándo una fila no suma 12 → §Maquetación (paso 3) y §Principios de diseño visual.

## Herramienta: análisis del ASCII Layout — obligatorio antes de escribir el XML

Antes de escribir o revisar el XML de un form, siempre en tres pasos:

### Paso 1: dibujar el ASCII Layout
Con la notación de §Representar `colOffset` (una letra por campo repetida `colSpan` veces, `.` por columna vacía, paneles condicionales en bloques separados).

### Paso 2: analizar si tiene sentido
Con el dibujo delante, razonar cada decisión: ¿el tamaño refleja dato y título (§Proporcionalidad)? ¿el inicio de columnas es coherente entre filas (§Alineación vertical)? ¿hay huecos excesivos o campos ridículamente estrechos (§señal de alerta)? ¿el resultado visual es agradable? Imaginarlo renderizado: si algo no encaja en el ASCII Layout, tampoco encajará en la UI.

### Paso 3: si el análisis no convence → ajustar y redibujar
No pasar al XML hasta que el ASCII Layout y el razonamiento tengan sentido; iterar en texto es más rápido que en XML.

### Dirección de auditoría: reconstruir el ASCII Layout de un XML existente

Para auditar un `<form>` ya escrito (revisión de código, verificación de un diseño SDD, auditoría de vistas existentes), el procedimiento inverso:

1. Por cada `<panel>`, `<panel-related>` y `buttons-panel`, **reconstruye el ASCII Layout** desde los `colSpan`/`colOffset` reales del XML, con la notación de §Representar `colOffset` (recordando que el flujo de celdas puede hacer saltar un campo de fila). Con `showIf`, un ASCII Layout **por estado**, con los paneles condicionales en bloques separados.
2. Pasa sobre el dibujo reconstruido el «Checklist de maquetación».
3. **Imagina el render** de cada estado (§Paso 2). Un campo solo a mitad de pantalla, una fila en 9 con un relacionado en la siguiente, o un panel anidado con **un solo campo** son fallos aunque el dibujo declarado coincida con el XML: **coincidir no es cumplir**.
4. Una nota en prosa que «explique» un hueco, una fila corta o un campo solo (*«las tres últimas columnas quedan libres»*) **no exime**: el dibujo manda.
5. Reporta cada incumplimiento **citando la regla del checklist** e incluyendo el **ASCII Layout reconstruido** como evidencia.

**MUST NOT** auditar un layout «a ojo» leyendo los `colSpan` sueltos: sin reconstruir el dibujo no se ven los huecos ni los inicios desalineados.

## Referencias
- `references/form.md`
- `references/widgets.md`
- `references/extensions.md`

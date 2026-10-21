---
name: k-vistas
description: Referencia completa de vistas Axelor — namespace, estructura de ficheros, convenciones de nombres, `<grid>`, `<form>`, `<chart>`, `<panel>`, `<panel-related>`, `<action-view>`, `<action-group>`, `<action-method>`, `<action-record>`, `<action-attrs>`, `<action-validate>`, `<action-condition>`, `<action-script>`, `<menuitem>`.
---

# Vistas de Axelor — referencia

## Ficheros de este skill

| Fichero | Cuándo leer |
|---------|-------------|
| `grids.md` | Al definir un `<grid>`: atributos, columnas, clic sobre la fila (`action`/`actionSignal`), `<help>` y nombres `Main@…-grid`/`Ref@…-grid` |
| `forms.md` | Al crear o editar cualquier `<form>`: plantillas principal/modal/popup, botones, `panel-related`, widgets, nombres `Main@…-form`/`Ref@…-form`, y el procedimiento OBLIGATORIO de maquetación «ASCII Layout» (dibujar el ASCII Layout —uno por estado si hay `showIf`— y pasar su checklist antes de escribir `colSpan`/`colOffset`) con su dirección de auditoría (reconstruir el ASCII Layout de un `<form>` existente desde sus `colSpan`/`colOffset` y diagnosticarlo contra el mismo checklist) |
| `actions.md` | Al escribir `action-view`, `action-group`, `action-method`, `action-record`, `action-attrs`, `action-validate`, `action-condition` o `action-script`: uso en el proyecto, nombres y orden |
| `menus.md` | Al tocar un `<menuitem>`: ficheros `menus.xml`/`hide-menus.xml`, atributos, formato, visibilidad y nombres |
| `tree.md` | Al valorar o definir un `<tree>` (`<node>`, `<column>`, `<button>`) y sus patrones de uso |
| `charts.md` | Al definir un `<chart>`: patrón por defecto `type="rpc"` → `action-method` → servicio (SQL/JPQL solo a petición), `<category>`, `<series>`, tipos de gráfica y nombres |
| `references/grid.md` | Catálogo completo de atributos y elementos del `<grid>` (documentación Axelor) |
| `references/form.md` | Catálogo completo de atributos y elementos del `<form>` y de los paneles |
| `references/widgets.md` | Catálogo de los 63+ widgets y sus atributos `x-*` |
| `references/actions.md` | Sintaxis completa de todos los tipos de acción, expresiones y variables built-in |
| `references/menu.md` | Atributos completos de `<menuitem>` |
| `references/charts.md` | `<chart>` completo: `<dataset>`, `<config>` y `<actions>` |
| `references/extensions.md` | Tags de extensión de vistas (`insert`, `replace`, `move`, `attribute`) |

Ante cualquier duda sobre si un atributo o etiqueta existe o qué valores admite, la fuente de verdad es el XSD oficial de AOP 8.1: `../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd`.
Las convenciones verificables (`VAR-*`) viven en `agent_docs/view-rules.md`; aquí se citan en una línea.

Las vistas son ficheros XML en la carpeta `views/` del sistema o subsistema correspondiente.
Toda vista sigue un modelo de dominio existente: MUST NOT diseñar vistas sin modelo de dominio definido.

## Namespace y declaración de fichero

Cada fichero XML de vistas empieza **exactamente** así (`VAR-1.1`):

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns="http://axelor.com/xml/ns/object-views" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

</object-views>
```

## Organización de ficheros

- Cada fichero de vistas se llama `views/{Variante}-{Entidad}.xml`, dos palabras UpperCamelCase separadas por guion: `Main-Correo.xml`, `Mis-Correo.xml`, `Ref-Adjunto.xml`, `Pendiente-TareaFirma.xml` (`VAR-1.2`).
- Cada variante de una entidad vive en **su propio fichero**, que contiene el bloque maestro y, si aplica, los bloques de sus detalles.
- `i18n_es.csv` e `i18n_ca.csv` se generan automáticamente: **no crearlos a mano**.
- Los `<menuitem>` van en `secretariavirtual/menus/`, no en `views/` (`VAR-1.3`, → `menus.md`).

## Nombre de las vistas y acciones

Un `name` se parte en dos por el `@`:

- **prefijo** — marcador de módulo (§Marcador de módulo) + `.` + **variante** (`Main`, `Mis`, `Pendiente`, `Ref`…: para qué sirve el bloque).
- **sufijo** — la **ruta de entidad** `{Entidad}[.{EntidadHija}]*` (de maestro a detalle; `{Entidad}` es el nombre exacto de la clase Java) seguida del tipo de vista (`-grid`, `-form`, `-tree`, `-chart`) o del segmento de acción (`[-{mas cosas}]*-action`).

| Nombre | Uso |
|---|---|
| `{marcadorMódulo}.Main@{Entidad}[.{EntidadHija}]*-grid` | pantalla principal de listado de la entidad |
| `{marcadorMódulo}.Main@{Entidad}[.{EntidadHija}]*-form` | pantalla principal de edición de la entidad |
| `{marcadorMódulo}.Main@{Entidad}[.{EntidadHija}]*-action` | abre la pantalla principal desde el menú o desde otras vistas |
| `{marcadorMódulo}.[Main\|otra variante]@{Entidad}[-{mas cosas}]*-action` | cualquier acción (→ `actions.md` §"Convenciones de nombres para las acciones", `VAR-2.2`) |
| `{marcadorMódulo}.Ref@{Entidad}-grid` / `-form` | selector y form de solo lectura de los campos many-to-one (§Vistas de referencia) |

MUST seguir esta convención de nombres; el sufijo y los ejemplos de cada tipo están en `grids.md`, `forms.md`, `actions.md`, `tree.md`, `charts.md` y `menus.md`.

### Marcador de módulo

El marcador de capa (`subsys`/`sys`) pegado al nombre del módulo/carpeta, PascalCase sin separador:

- Subsistemas: `subsys{Subsistema}`, p.ej. `subsysFirma`, `subsysRegistroEntradaSalida`.
- Sistemas: `sys{Sistema}`, p.ej. `sysImportar`.
- Excepción: el marcador `exp-` se reserva exclusivamente para las vistas del framework de tipos de expediente.

Las entidades de la ruta de entidad se separan con `.` y el prefijo se separa del sufijo con `@`.

---

## Vistas de mantenimiento (`Main@…`)

Para cada tabla del modelo de dominio siempre hay (salvo indicación contraria) un `<action-view>`, un `<grid>` y un `<form>` de mantenimiento, todos en `views/Main-{Entidad}.xml` (→ `actions.md`, `grids.md` y `forms.md`, que cubre también las pantallas modales).

- CRITICAL: al crear o editar cualquier `<form>` MUST seguir el procedimiento «ASCII Layout» de `forms.md` §"Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (OBLIGATORIO)" —dibujo por panel, uno por estado si hay `showIf`, y checklist— antes de escribir `colSpan`/`colOffset`; los condicionales se colocan según `forms.md` §"CRÍTICO: Campos condicionales y el problema de los huecos en el grid". MUST NOT poner `colSpan` a ojo saltándose el ASCII Layout.
- No poner nunca el atributo `archived` en los grid; borrarlo si existe salvo que se diga explícitamente que tiene que estar.

---

## Vistas de referencia (`Ref@…-grid` y `Ref@…-form`)

Se usan cuando otros formularios necesitan buscar o mostrar datos de la entidad en un campo relacional: `grid-view` abre el `Ref@…-grid` (grid de búsqueda al pulsar la lupa, en lugar del grid por defecto) y `form-view` abre el `Ref@…-form` (solo lectura del registro ya seleccionado) (`VAR-6.3`):

```xml
<field name="ciclo" colSpan="6" grid-view="subsysSistemaEducativo.Ref@Ciclo-grid" form-view="subsysSistemaEducativo.Ref@Ciclo-form"/>
```

Van **siempre** en un fichero separado `views/Ref-{Entidad}.xml`; grid y form comparten contexto, así que hay **un solo** `<?sv-view?>`:

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns="http://axelor.com/xml/ns/object-views" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

    <?sv-view?>
    <grid name="subsysSistemaEducativo.Ref@Ciclo-grid" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" title="" orderBy="name" editable="false" edit-icon="false" x-selector="none" canNew="false" canEdit="false" canDelete="false" canSave="false" canViewOnClick="true">
        <field name="name"/>
        <field name="familiaProfesional"/>
    </grid>

    <form name="subsysSistemaEducativo.Ref@Ciclo-form" title="Ciclo" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" width="large" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false">
        <panel name="Ciclo" title="">
            <field name="name"               colSpan="6" readonly="true"/>
            <field name="familiaProfesional" colSpan="6" readonly="true"/>
        </panel>
        <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
            <button name="btnCancel" title="Salir" onClick="subsysSistemaEducativo.Ref@Ciclo-btnCancel-action" colSpan="2" colOffset="10" outline="true"/>
        </panel>
    </form>

    <?sv-primary-actions?>
    <action-group name="subsysSistemaEducativo.Ref@Ciclo-btnCancel-action">
        <action name="close"/>
    </action-group>

    <?sv-validations?>

    <?sv-rules?>

    <?sv-remotes?>

</object-views>
```

- `Ref@…-grid` respecto al `Main@…-grid`: `canNew="false"`; `canViewOnClick="true"` en lugar de `canEditOnClick="true"` (al hacer clic se abre el `Ref@…-form`); sin `newButtonTitle`, `allowSearchFields`, `canAdvanceSearch` ni `canRefresh`, solo los atributos necesarios.
- `Ref@…-form`: sin `canBackOnSave` (no es un form de edición); todos los campos con `readonly="true"` (`VAR-5.2`); lleva igualmente las cinco PI, con las secciones sin contenido vacías (`VAR-3.1`) — la única con contenido suele ser `<?sv-primary-actions?>`.
- `Ref@…-form` MUST llevar un `buttons-panel` con un único botón **Salir** (`btnCancel`, `outline="true"`, `colSpan="2" colOffset="10"`) que dispare un `action-group` con `<action name="close"/>`; la colocación de un botón principal → `forms.md` §"Botones principales y secundarios".

---

## Jerarquía de modelos

Un fichero de vistas puede contener bloques de varios modelos padre–hijo–nieto.
La ruta de entidad usa el **punto como separador** —`Ciclo` (raíz, pantalla principal), `Ciclo.Curso` (hijo, modal), `Ciclo.Curso.CursoModulo` (nieto, modal de segundo nivel)— y es idéntica en los `name` de **todos** los elementos XML (`<grid>`, `<form>`, `<action-group>`, `<action-record>`).

---

## Marcadores de bloque y sección (Processing Instructions)

La estructura de cada fichero de vistas se marca con **Processing Instructions** (PI) XML `<?target …?>`, que son la única fuente de verdad de la estructura: **MUST NOT** rotular bloques ni secciones con banners de comentarios (corridas de asteriscos, `: Vistas`, `: Acciones …`) (`VAR-3.4`).
Una PI es un nodo del DOM, así que los tests de vistas la validan con XPath como cualquier otra regla.

Vocabulario **cerrado** (no existen otras `sv-*`):

| PI | Rol | Precede a |
|---|---|---|
| `<?sv-view?>` | Abre un **bloque** y hace de cabecera de sus vistas | el primer `action-view`/`grid`/`form`/`tree`/`chart` del bloque |
| `<?sv-primary-actions?>` | Sección: acciones principales | `action-group` de botón/evento |
| `<?sv-validations?>` | Sección: validaciones en local | `action-validate`/`action-condition` |
| `<?sv-rules?>` | Sección: reglas que cambian campos simples | `action-record`/`action-attrs` |
| `<?sv-remotes?>` | Sección: llamadas remotas al servidor | `action-method`/`action-script` |

Reglas (normativa completa: `agent_docs/view-rules.md` Categoría 3, `VAR-3.1`…`VAR-3.6`):
- Un **bloque** es el tramo contiguo de elementos de alto nivel con el mismo **contexto** (todo lo anterior al primer `-`: marcador de módulo + variante + ruta de entidad, que es la parte del `name` tras la `@`: `Ciclo`, `Ciclo.Curso`, `Correo.Adjunto`); empieza en su `<?sv-view?>` y acaba en el siguiente (`VAR-3.5`).
- En **todo bloque** (mantenimiento, detalle, `Ref`, solo lectura — sin excepción) **MUST** aparecer las cinco PI **una vez cada una y en este orden**, aunque alguna sección quede vacía: `<?sv-view?>` → `<?sv-primary-actions?>` → `<?sv-validations?>` → `<?sv-rules?>` → `<?sv-remotes?>` (`VAR-3.1`).
- Cada acción va tras la PI de su sección; el criterio es la **sección**, no el tipo de elemento (un `action-group` que solo valida va bajo `<?sv-validations?>`); el orden de los elementos del bloque es `action-view` → `grid` → `form` → secciones de acciones (`VAR-3.2`/`VAR-3.3`, → `actions.md` §"Orden de las acciones en el código:").
- Dentro de `<?sv-primary-actions?>`: primero los `action-group` de los botones (en el orden en que están en el formulario) y, tras una línea en blanco, el resto de eventos (`onNew`, `onLoad`, …).
- Una `<selection>` (lista fija de opciones de un campo del bloque) va en la zona de `<?sv-view?>`, **después** de la vista principal (`form`/`tree`/`chart`), en el mismo fichero y con `name` `{contexto}-{campo}-selection`; el campo la referencia con `selection="…"` (en la vista o en el dominio XML).
- Los elementos de alto nivel cuyo `name` **no contiene `@`** (overrides de Axelor, p.ej. `user-preferences-form`) no forman bloque y **no** llevan `<?sv-view?>`.

## Ejemplo completo: fichero con un padre y un hijo

Esqueleto XML a seguir, sustituyendo `Ciclo` y `Curso` por los nombres reales.
Los `action-group` de los botones siguen `VAR-7.2`: en el form principal `remote-validation*` (global, de `DefaultModelController`) antes de `save`/`delete` y cierre con `force-back`, con la validación local, si la hay, como primera acción del grupo; en el form modal de un detalle solo `save-modal`/`delete-modal`/`close`, sin `remote-validation*` y con la validación local lo más completa posible (→ `forms.md` §"Form modal (entidad hija en `panel-related`)").

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns="http://axelor.com/xml/ns/object-views" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

    <?sv-view?>
    <action-view name="subsysSistemaEducativo.Main@Ciclo-action" title="Ciclos" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo">
        <view type="grid" name="subsysSistemaEducativo.Main@Ciclo-grid"/>
        <view type="form" name="subsysSistemaEducativo.Main@Ciclo-form"/>
        <view-param name="show-toolbar-form" value="false"/>
        <view-param name="forceEdit" value="true"/>
    </action-view>

    <grid name="subsysSistemaEducativo.Main@Ciclo-grid" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" title="" orderBy="name" newButtonTitle="Añadir un nuevo ciclo" allowSearchFields="true" canAdvanceSearch="false" canRefresh="false" canNew="true" editable="false" edit-icon="false" x-selector="none" canEdit="false" canDelete="false" canSave="false" canEditOnClick="true">
        <field name="code" width="200px"/>
        <field name="name"/>
    </grid>

    <form name="subsysSistemaEducativo.Main@Ciclo-form" title="Ciclo" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" width="large" canAttach="false" canBack="false" canDelete="false" canNew="false" canSave="false" canMore="false" canBackOnSave="true">
        <panel name="Ciclo" title="Ciclo">
            <field name="code" colSpan="3"/>
            <field name="name" colSpan="6" colOffset="3"/>
        </panel>

        <panel-related name="cursos" field="cursos" title="Cursos" grid-view="subsysSistemaEducativo.Main@Ciclo.Curso-grid" form-view="subsysSistemaEducativo.Main@Ciclo.Curso-form" colSpan="12" newButtonTitle="Añadir un nuevo curso" showFooter="false" canEdit="false" canRemove="false" forceEdit="true"/>

        <panel name="buttons-panel" title="" colSpan="12" showFrame="false">
            <button name="btnDelete" title="Borrar" onClick="subsysSistemaEducativo.Main@Ciclo-btnDelete-action" css="btn-danger" colSpan="2" outline="true" showIf="(id!=null) || (cid!=null)"/>
            <button name="btnCancel" title="Cancelar" onClick="subsysSistemaEducativo.Main@Ciclo-btnCancel-action" colSpan="2" colOffset="6" outline="true"/>
            <button name="btnSave" title="Guardar" onClick="subsysSistemaEducativo.Main@Ciclo-btnSave-action" colSpan="2"/>
        </panel>
    </form>

    <?sv-primary-actions?>
    <action-group name="subsysSistemaEducativo.Main@Ciclo-btnDelete-action">
        <action name="remote-validationDelete-action"/>
        <action name="delete"/>
    </action-group>
    <action-group name="subsysSistemaEducativo.Main@Ciclo-btnCancel-action">
        <action name="back"/>
    </action-group>
    <action-group name="subsysSistemaEducativo.Main@Ciclo-btnSave-action">
        <action name="remote-validationSave-action"/>
        <action name="save"/>
        <action name="force-back"/>
    </action-group>

    <?sv-validations?>

    <?sv-rules?>

    <?sv-remotes?>


    <?sv-view?>
    <grid name="subsysSistemaEducativo.Main@Ciclo.Curso-grid" model="com.educaflow.subsystem.sistemaeducativo.db.Curso" title="" orderBy="name" newButtonTitle="Añadir un nuevo curso" allowSearchFields="true" canAdvanceSearch="false" canRefresh="false" canNew="true" editable="false" edit-icon="false" x-selector="none" canEdit="false" canDelete="false" canSave="false" canEditOnClick="true">
        <field name="code" width="150px"/>
        <field name="name"/>
    </grid>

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

    <?sv-primary-actions?>
    <action-group name="subsysSistemaEducativo.Main@Ciclo.Curso-btnDelete-action">
        <action name="delete-modal"/>
    </action-group>
    <action-group name="subsysSistemaEducativo.Main@Ciclo.Curso-btnCancel-action">
        <action name="close"/>
    </action-group>
    <action-group name="subsysSistemaEducativo.Main@Ciclo.Curso-btnSave-action">
        <action name="save-modal"/>
    </action-group>
    <action-group name="subsysSistemaEducativo.Main@Ciclo.Curso-onNew-action">
        <action name="subsysSistemaEducativo.Main@Ciclo.Curso-set-ciclo-parent-action"/>
    </action-group>

    <?sv-validations?>

    <?sv-rules?>
    <action-record name="subsysSistemaEducativo.Main@Ciclo.Curso-set-ciclo-parent-action" model="com.educaflow.subsystem.sistemaeducativo.db.Curso">
        <field name="ciclo" expr="eval: __parent__"/>
    </action-record>

    <?sv-remotes?>

</object-views>
```

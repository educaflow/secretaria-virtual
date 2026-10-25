---
name: k-vistas
description: Referencia completa de vistas Axelor — namespace, estructura de ficheros, convenciones de nombres, `<grid>`, `<form>`, `<chart>`, `<tree>`, `<panel>`, `<panel-related>`, `<action-view>`, `<action-group>`, `<action-method>`, `<action-record>`, `<action-attrs>`, `<action-validate>`, `<action-condition>`, `<action-script>`, `<menuitem>`. Úsalo al crear, editar o revisar un XML de `views/`, `menus.xml` o `hide-menus.xml`, o al dudar cómo se llama, se maqueta o se ordena una vista o una acción.
---

# k-vistas

Convenciones del proyecto para escribir las vistas Axelor (XML de `views/`, `menus.xml` y `hide-menus.xml`) de sistemas y subsistemas que no son trámites; lo cargan `k-sistemas`, `developer-view-reviewer` y los pasos del pipeline SDD que diseñan o implementan vistas.

## Índice

| Fichero | Qué contiene | Cuándo cargarlo |
|---|---|---|
| `grids.md` | `<grid>`: atributos, columnas, clic sobre la fila (`action`/`actionSignal`), `<help>` y nombres `Main@…-grid`/`Ref@…-grid` | Al definir o revisar un `<grid>` |
| `forms.md` | `<form>`: plantillas principal/modal/popup, botones y su cierre, `panel-related`, widgets, nombres; punteros a la maquetación | Al crear o editar cualquier `<form>` |
| `maquetacion-ascii-layout.md` | Procedimiento REQUIRED de maquetación «ASCII Layout», campos condicionales (`showIf`) y principios de diseño visual del `<form>` | Antes de escribir `colSpan`/`colOffset` en un `<form>` |
| `auditoria-ascii-layout.md` | Reconstruir el ASCII Layout de un `<form>` existente desde `colSpan`/`colOffset` | Al auditar o revisar un `<form>` ya escrito |
| `botones-por-estado.md` | Botones con `showIf` por estado en el `buttons-panel` | Cuando el `buttons-panel` tenga botones con `showIf` |
| `vistas-ref.md` | Vistas de referencia `Ref@…-grid`/`Ref@…-form` | Al crear o editar vistas `Ref@…` |
| `actions.md` | `action-view`, `action-group`, `action-method`, `action-record`, `action-attrs`, `action-validate`, `action-condition`, `action-script`: uso en el proyecto, nombres y orden | Al escribir cualquier acción |
| `validacion-local.md` | Patrón `Local-validate…-action` directo o como `<action-group>` | Al escribir un `Local-validate…-action` |
| `menus.md` | `<menuitem>`: ficheros `menus.xml`/`hide-menus.xml`, atributos, formato, contadores y nombres | Al tocar un `<menuitem>` |
| `menus-visibilidad.md` | Visibilidad fina de los menús con `MenuSecurityService` | Al condicionar un menú por cargo, tipo de usuario o perfil |
| `tree.md` | `<tree>` (`<node>`, `<column>`, `<button>`) y su `action-view` | Al valorar o definir un `<tree>` |
| `charts.md` | `<chart>`: patrón `type="rpc"` → `action-method` → servicio, `<category>`, `<series>`, tipos de gráfica y nombres | Al definir un `<chart>` |
| `examples/fichero-padre-hijo.md` | Esqueleto XML de un `Main-{Entidad}.xml` con maestro y detalle | Al crear un fichero de vistas con maestro y detalle |
| `examples/tree-patrones.md` | Ejemplos completos de `<tree>` | Al escribir el XML de un `<tree>` |
| `examples/chart-sql-jpql.md` | Variantes `type="sql"` y `type="jpql"` del `<dataset>` | Solo si el usuario pide expresamente una gráfica con SQL o JPQL |
| `references/grid.md` | Catálogo completo de atributos y elementos del `<grid>` (documentación Axelor) | Si un atributo del `<grid>` no está en `grids.md` |
| `references/form.md` | Catálogo completo de atributos y elementos del `<form>` y de los paneles | Si un atributo del `<form>` o de un panel no está en `forms.md` |
| `references/widgets.md` | Catálogo de los widgets y sus atributos `x-*` | Al usar un widget o un atributo `x-*` que no está en `forms.md` |
| `references/actions.md` | Sintaxis completa de todos los tipos de acción, expresiones y variables built-in | Si la sintaxis de una acción no está en `actions.md` |
| `references/action-script.md` | Sintaxis de `<action-script>` y sus variables | Al leer o mantener un `<action-script>` existente |
| `references/menu.md` | Atributos completos de `<menuitem>` | Si un atributo de `<menuitem>` no está en `menus.md` |
| `references/charts.md` | `<chart>` completo: `<dataset>`, `<config>` y `<actions>` | Si un atributo del `<chart>` no está en `charts.md` |
| `references/extensions.md` | Tags de extensión de vistas (`insert`, `replace`, `move`, `attribute`) | Al extender o modificar una vista existente sin reescribirla |
| `assets/` | Capturas de los widgets que enlaza `references/widgets.md` | No se cargan: solo las enlaza `references/widgets.md` |

Ante cualquier duda sobre si un atributo o etiqueta existe o qué valores admite, la fuente de verdad es el XSD oficial de AOP: `../axelor-open-platform/axelor-core/src/main/resources/object-views.xsd`.
Las convenciones verificables (`VAR-*`) viven en `agent_docs/view-rules.md`; aquí se citan en una línea.

Toda vista sigue un modelo de dominio existente: MUST NOT diseñar vistas sin modelo de dominio definido.

## Namespace y declaración de fichero

Cada fichero XML de vistas **MUST** empezar así (`VAR-1.1`):

```xml
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<object-views xmlns="http://axelor.com/xml/ns/object-views" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">

</object-views>
```

- ❌ `xsi:schemaLocation` a `object-views_7.0.xsd` (la versión del XSD es la 8.1); raíz sin `xmlns="http://axelor.com/xml/ns/object-views"` (el fichero no se procesa como vista)

## Organización de ficheros

- Cada fichero de vistas se llama `views/{Variante}-{Entidad}.xml`, dos palabras UpperCamelCase separadas por guion (`VAR-1.2`).
  - ✅ `views/Main-Correo.xml`
  - ❌ `views/Correo.xml` (falta la variante)
- Cada variante de una entidad vive en **su propio fichero**, que contiene el bloque maestro y, si aplica, los bloques de sus detalles.
- Los ficheros de i18n → `CLAUDE.md` §"i18n".
- Dónde van los `<menuitem>`: → `menus.md` (`VAR-1.3`; cárgalo al tocar un `<menuitem>`).

## Nombre de las vistas y acciones

Un `name` se parte en dos por el `@`:

- **prefijo** — marcador de módulo (§Marcador de módulo) + `.` + **variante** (`Main`, `Mis`, `Pendiente`, `Ref`…: para qué sirve el bloque).
- **sufijo** — la **ruta de entidad** `{Entidad}[.{EntidadHija}]*` (entidades separadas por `.`, de maestro a detalle; `{Entidad}` es el nombre exacto de la clase Java) seguida del tipo de vista (`-grid`, `-form`, `-tree`, `-chart`) o del segmento de acción (`[-{mas cosas}]*-action`).

| Nombre | Uso |
|---|---|
| `{marcadorMódulo}.Main@{Entidad}[.{EntidadHija}]*-grid` | pantalla principal de listado de la entidad |
| `{marcadorMódulo}.Main@{Entidad}[.{EntidadHija}]*-form` | pantalla principal de edición de la entidad |
| `{marcadorMódulo}.Main@{Entidad}-action` | abre la pantalla principal desde el menú o desde otras vistas |
| `{marcadorMódulo}.[Main\|otra variante]@{Entidad}[-{mas cosas}]*-action` | cualquier acción (→ `actions.md` §"Convenciones de nombres para las acciones", `VAR-2.2`) |
| `{marcadorMódulo}.Ref@{Entidad}-grid` / `-form` | selector y form de solo lectura de los campos many-to-one (§Vistas de referencia) |

- ✅ `subsysSistemaEducativo.Main@Ciclo.Curso-form`, `subsysSistemaEducativo.Main@Ciclo.Curso-btnSave-action`
- ❌ `subsysSistemaEducativo.Main@Curso-form` para el detalle de `Ciclo` (falta la ruta de entidad completa)

MUST seguir esta convención de nombres; el sufijo y los ejemplos de cada tipo están en el fichero de su tipo de vista: `grids.md`, `forms.md`, `tree.md` (cárgalo al valorar o definir un `<tree>`) y `charts.md` (cárgalo al definir un `<chart>`).
Todo `name` de vista o acción **MUST** ser globalmente único (`VAR-2.6`).

### Marcador de módulo

El marcador de capa (`subsys`/`sys`) pegado al nombre del módulo/carpeta, PascalCase sin separador:

- Subsistemas: `subsys{Subsistema}`; sistemas: `sys{Sistema}`.
- ✅ `subsysFirmas`, `subsysRegistroEntradaSalida`, `sysImportar`
- ❌ `subsys-firmas` (lleva separador y no está en PascalCase)
- Excepción: el marcador `exp-` se reserva exclusivamente para las vistas del framework de tipos de expediente.

---

## Vistas de mantenimiento (`Main@…`)

Para cada tabla del modelo de dominio siempre hay (salvo indicación contraria) un `<action-view>`, un `<grid>` y un `<form>` de mantenimiento, todos en `views/Main-{Entidad}.xml` (→ `actions.md`, `grids.md` y `forms.md`, que cubre también las pantallas modales; carga cada uno al escribir su pieza).

- CRITICAL: antes de escribir `colSpan`/`colOffset` en cualquier `<form>` → `maquetacion-ascii-layout.md` §"Maquetación de un formulario: dibuja el ASCII Layout ANTES del XML (REQUIRED)"; los condicionales → `maquetacion-ascii-layout.md` §"CRITICAL: Campos condicionales y el problema de los huecos en el grid".
- Atributo `archived` en los grid → `grids.md` §"Ejemplo de grid".

---

## Vistas de referencia (`Ref@…-grid` y `Ref@…-form`)

En un campo relacional, `grid-view` apunta al `Ref@…-grid` (búsqueda al pulsar la lupa) y `form-view` al `Ref@…-form` (solo lectura del registro seleccionado) (`VAR-6.3`):

```xml
<field name="ciclo" colSpan="6" grid-view="subsysSistemaEducativo.Ref@Ciclo-grid" form-view="subsysSistemaEducativo.Ref@Ciclo-form"/>
```

→ `vistas-ref.md` (cárgalo al crear o editar vistas `Ref@…`).

---

## Jerarquía de modelos

Un fichero de vistas puede contener bloques de varios modelos padre–hijo–nieto: `Ciclo` (raíz, pantalla principal), `Ciclo.Curso` (hijo, modal), `Ciclo.Curso.CursoModulo` (nieto, modal de segundo nivel).
Los bloques van de maestro a detalle (`VAR-3.6`).
La ruta de entidad es idéntica en los `name` de **todos** los elementos XML (`<grid>`, `<form>`, `<action-group>`, `<action-record>`).

---

## Marcadores de bloque y sección (Processing Instructions)

La estructura de cada fichero de vistas se marca con **Processing Instructions** (PI) XML `<?target …?>`, única fuente de verdad de la estructura: **MUST NOT** rotular bloques ni secciones con banners de comentarios (corridas de asteriscos, `: Vistas`, `: Acciones …`) (`VAR-3.4`).

Vocabulario **cerrado** (no existen otras `sv-*`):

| PI | Rol |
|---|---|
| `<?sv-view?>` | Abre un **bloque** y hace de cabecera de sus vistas |
| `<?sv-primary-actions?>` | Sección: acciones principales |
| `<?sv-validations?>` | Sección: validaciones en local |
| `<?sv-rules?>` | Sección: reglas que cambian campos simples |
| `<?sv-remotes?>` | Sección: llamadas remotas al servidor |

Reglas (normativa completa: `agent_docs/view-rules.md` Categoría 3, `VAR-3.1`…`VAR-3.6`):
- Un **bloque** es el tramo contiguo de elementos de alto nivel con el mismo **contexto** (lo anterior al primer `-` del `name`: marcador de módulo + variante + ruta de entidad, p.ej. `…@Ciclo.Curso`); empieza en su `<?sv-view?>` y acaba en el siguiente (`VAR-3.5`).
- En **todo bloque** (mantenimiento, detalle, `Ref`, solo lectura — sin excepción) **MUST** aparecer las cinco PI **una vez cada una y en este orden**, aunque alguna sección quede vacía: `<?sv-view?>` → `<?sv-primary-actions?>` → `<?sv-validations?>` → `<?sv-rules?>` → `<?sv-remotes?>` (`VAR-3.1`).
  - ✅ un bloque `Ref` con las cinco PI seguidas aunque `<?sv-validations?>` y `<?sv-rules?>` queden vacías
  - ❌ omitir `<?sv-validations?>` porque no hay validaciones (falta una PI); `<?sv-rules?>` antes de `<?sv-validations?>` (orden roto)
- Qué elementos van tras cada PI y en qué orden (`VAR-3.2`/`VAR-3.3`) → `actions.md` §"Orden de las acciones en el código:".
- Una `<selection>` (lista fija de opciones de un campo del bloque) va en el mismo fichero y con `name` `{contexto}-{campo}-selection`; el campo la referencia con `selection="…"` (en la vista o en el dominio XML).
  - ✅ `subsysMiSistema.Main@MiEntidad-color-selection`
  - ❌ `subsysMiSistema.Main@MiEntidad-selection` (falta el campo); `color-selection` (falta el contexto)
- Los elementos de alto nivel cuyo `name` **no contiene `@`** (overrides de Axelor, p.ej. `user-preferences-form`) no forman bloque y **no** llevan `<?sv-view?>`.

## Ejemplo completo: fichero con un padre y un hijo

Los `action-group` de los botones (`VAR-7.2`): los del form principal → `forms.md` §"Plantilla básica de un formulario"; los del form modal de un detalle → `forms.md` §"Form modal (entidad hija en `panel-related`)".

→ `examples/fichero-padre-hijo.md` (cárgalo al crear un fichero de vistas con maestro y detalle: esqueleto XML a seguir).

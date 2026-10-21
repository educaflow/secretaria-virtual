# Qué es un grid en Axelor

Vista tabular (`<grid>`) que lista registros de un modelo; cada columna es un `<field>` y las acciones rápidas, `<button>`.

## Ejemplo de grid

```xml
<grid name="subsysSistemaEducativo.Main@Ciclo.Curso-grid" model="com.educaflow.subsystem.sistemaeducativo.db.Curso" canNew="true" newButtonTitle="Añadir un nuevo ciclo" allowSearchFields="true" orderBy="name" canEditOnClick="true" canAdvanceSearch="false" canRefresh="false" editable="false" edit-icon="false" x-selector="none" canEdit="false" canDelete="false" canSave="false" title="">
    <field name="code" width="150px" />
    <field name="name" width="200px" title="Nombre" />
    <field name="leyEducativa"   />
</grid>
```

- En `<grid>` MUST estar todos los atributos de la plantilla con los valores indicados (`VAR-5.1`).
  Excepciones:
  - Se pueden crear entidades desde el grid → `canNew="true" newButtonTitle="…"`; si no → `canNew="false"` sin `newButtonTitle` (`VAR-8.2`).
  - `newButtonTitle` es una modificación nuestra de AOP: cambia el «+» por un botón `primary` con ese texto; vale también en la cabecera de un `<panel-dashlet>` que muestra ese grid, donde el texto se toma del `newButtonTitle` del **grid**.
  - Se pueden editar desde el grid → `canEditOnClick="true"` sin `canViewOnClick`; solo ver → `canViewOnClick="true"` sin `canEditOnClick`; con `action` → ninguno de los dos (`VAR-8.1`, ver «Clic sobre la fila»).
  - `allowSearchFields` normalmente `true`; puede ponerse `false`.
  - `orderBy` normalmente `name`; puede ser otro campo relevante (p.ej. una fecha).

## Clic sobre la fila: `action` y `actionSignal`

Extensión del fork de AOP: con `action`, un **clic simple** sobre una fila ejecuta esa acción con el **registro en el contexto**; `handleCellClick` consulta `action` **antes** que `canViewOnClick`/`canEditOnClick`, así que un grid con `action` **MUST NOT** declarar ninguno de los dos (serían declaraciones muertas; exención en `VAR-8.1`).

| Atributo | Para qué sirve |
|---|---|
| `action` | Acción a ejecutar al hacer clic en la fila. Recibe el registro en el contexto. Resuelve a cualquier acción declarada (`VAR-4.1`) |
| `actionSignal` | Valor de `_signal` que se envía en el contexto de esa acción. Si se omite, es el `name` del grid |

```xml
<grid name="sysVentanilla.Main@Tramite-grid" model="com.educaflow.subsystem.expedientes.db.Tramite" title="" orderBy="name" allowSearchFields="true" action="sysVentanilla.Main@Tramite-seleccionar-action" canAdvanceSearch="false" canRefresh="false" canNew="false" editable="false" edit-icon="false" x-selector="none" canEdit="false" canDelete="false" canSave="false">
    <field name="name"/>
</grid>
```

- ✅ `<grid action="…-seleccionar-action">` **sin** `canEditOnClick` ni `canViewOnClick`.
- ❌ `<grid action="…-seleccionar-action" canViewOnClick="true">` (declaración muerta).
- ❌ grid **sin** `action` y sin `canEditOnClick`/`canViewOnClick` (fila muerta).

## Mensaje de ayuda (`<help>`)

`<help>` es una **etiqueta hija** del `<grid>` (no un atributo) y va la **primera**, antes de los `<field>` (`VAR-8.3`).

```xml
<grid name="subsysSistemaEducativo.Main@Ciclo-grid" model="com.educaflow.subsystem.sistemaeducativo.db.Ciclo" ...>
    <help>Aquí se listan todos los ciclos que hay en el sistema</help>
    <field name="code" width="200px" />
    <field name="name" />
</grid>
```

- ✅ `<help>...</help>` como primer hijo de `<grid>`.
- ❌ atributo `help="..."` en `<grid>` (`help` como atributo solo existe en los campos).

## Nombre de los grids

`{marcadorMódulo}.[Main|Ref|otra variante]@{Entidad}[.{EntidadHija}]*-grid`

Marcador de módulo, separadores y obligatoriedad de la convención → `SKILL.md` §"Nombre de las vistas y acciones" y §"Marcador de módulo".

| Caso                       | Patrón                                                          | Ejemplo                                                |
|----------------------------|-----------------------------------------------------------------|--------------------------------------------------------|
| Grid principal             | `subsys{Subsistema}.Main@{Entidad}-grid`                        | `subsysSistemaEducativo.Main@Ciclo-grid`               |
| Grid de busqueda           | `subsys{Subsistema}.Ref@{Entidad}-grid`                      | `subsysSistemaEducativo.Ref@Ciclo-grid`             |
| Grid con nombre            | `subsys{Subsistema}.{Variante}@{Entidad}-grid`                    | `subsysSistemaEducativo.Pendiente@Ciclo-grid`          |
| Entidad anidada            | `subsys{Subsistema}.Main@{EntidadPadre}.{EntidadHija}-grid`     | `subsysSistemaEducativo.Main@Ciclo.Curso-grid`         |
| Entidad anidada con estado | `subsys{Subsistema}.{Variante}@{EntidadPadre}.{EntidadHija}-grid` | `subsysSistemaEducativo.Pendiente@Ciclo.Curso-grid`    |

## Field

Atributos de `<field>` en el grid:
- `name`: atributo del modelo que se muestra. Obligatorio.
- `width`: ancho fijo de la columna, en cualquier unidad CSS (`px`, `em`, `%`). Opcional pero recomendable para la legibilidad; sin `width` la columna se ajusta al contenido, lo normal en textos largos como el nombre de una entidad.
- `title`: título de la cabecera. Opcional; por defecto, el título del atributo del modelo.

## Referencia

Atributos y elementos completos → `references/grid.md`.

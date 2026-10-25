# Vista `<tree>` — referencia

`<tree>` muestra registros en niveles jerárquicos (nodos padre–hijo) y se usa donde iría un `<grid>`: pantalla principal desde menú, dashlet o vista de un `<action-view>`.
Criterio: cuando haya que usar un grid, valora si un tree aporta agrupación visual.

## Índice

- Estructura básica
- Atributos de `<tree>`
- Elemento `<column>`
- Elemento `<node>` y sus atributos
- Elemento `<field>` dentro de `<node>`
- Elemento `<button>` dentro de `<node>`
- Integración con `<action-view>`
- Patrones de uso habituales
- Convención de nombres

## Estructura básica

```xml
<tree name="{marcadorMódulo}.{Variante}@{Entidad}-tree" title="Título" showHeader="true|false">

    <column name="name" />
    <column name="campo1" width="200px" title="Columna 1"/>
    <column name="campo2" type="date" width="100px" title="Fecha"/>
    <column name="btnAccion" type="button" title="Acción"/>

    <node model="com.educaflow.subsystem.xyz.db.ModeloPadre" domain="EXISTS (SELECT 1 FROM ModeloHijo h WHERE h.campoPadre=self)">
        <field name="name" as="name"/>
    </node>

    <node model="com.educaflow.subsystem.xyz.db.ModeloHijo" domain="filtroJPQL" parent="campoPadre" draggable="false" onClick="{marcadorMódulo}.{Variante}@{Entidad}-onClick-action">
        <field name="name"/>
        <field name="campo1"/>
        <field name="campo2"/>
        <button name="btnAccion" onClick="{marcadorMódulo}.{Variante}@{Entidad}-btnAccion-action" icon="help" help="Descripción"/>
    </node>

</tree>
```

## Atributos de `<tree>`

| Atributo     | Tipo    | Obligatorio | Descripción                                              |
|--------------|---------|-------------|----------------------------------------------------------|
| `name`       | string  | sí          | Nombre único de la vista (→ Convención de nombres)       |
| `title`      | string  | sí          | Título de la cabecera                                    |
| `showHeader` | boolean | no          | Si se muestran las cabeceras de columna. Por defecto: `true` |
| `groups`     | string  | no          | Grupos Axelor autorizados (separados por coma)           |
| `css`        | string  | no          | Clases CSS adicionales                                   |
| `width`      | string  | no          | Ancho preferido: `mini`, `mid`, `large`, px, %           |

## Elemento `<column>`

Todos los nodos comparten el mismo conjunto de columnas.

| Atributo    | Tipo   | Descripción                                                                              |
|-------------|--------|------------------------------------------------------------------------------------------|
| `name`      | string | Nombre de la columna (debe coincidir con `as` del `<field>` o `name` del `<button>`)     |
| `title`     | string | Etiqueta visible en la cabecera. Si se omite, se usa el label del campo del modelo       |
| `type`      | enum   | Tipo de la columna: `string`, `integer`, `boolean`, `decimal`, `datetime`, `date`, `enum`, `reference`, `button` |
| `width`     | string | Ancho de la columna: valor en `px` o `%` (p.ej. `100px`, `30%`)                        |
| `target`    | string | Modelo destino para columnas de tipo `reference`                                         |
| `target-name` | string | Campo nombre para columnas de tipo `reference`                                         |
| `selection` | string | Nombre de la selección para columnas de tipo `enum`                                      |
| `widget`    | string | Widget de renderizado personalizado                                                      |

`colSpan`, `multiple` y `required` **MUST NOT** usarse en `<column>` de un tree (`VAR-11.3`).

## Elemento `<node>`

Se declaran de raíz a hoja: primero el raíz (sin `parent`), luego los hijos (con `parent`); puede haber más de dos niveles (`VAR-11.4`).

```xml
<node model="com.educaflow.subsystem.common.db.TipoUsuario" domain="EXISTS (SELECT 1 FROM Tramite t WHERE t.tipoUsuario=self AND t.id IN :_tramiteIds)">
    <field name="tituloTramites" as="name"/>
</node>

<node model="com.educaflow.subsystem.expedientes.db.Tramite" domain="self.id IN :_tramiteIds" parent="tipoUsuario" draggable="false" onClick="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-onClick-action">
    <field name="name" as="name"/>
</node>
```

### Atributos de `<node>`

| Atributo    | Tipo    | Obligatorio | Descripción                                                                                  |
|-------------|---------|-------------|----------------------------------------------------------------------------------------------|
| `model`     | string  | sí          | Nombre completo de la clase del modelo (FQCN)                                                |
| `domain`    | string  | no          | Filtro JPQL para los registros de este nodo. Puede usar parámetros de contexto (`:param`)    |
| `parent`    | string  | no          | Campo de relación hacia el modelo padre. Ausente en el nodo raíz                             |
| `draggable` | boolean | no          | Si el nodo se puede arrastrar. Si hay `parent` y `draggable=true`, permite cambiar el padre  |
| `onClick`   | string  | no          | Acción a ejecutar al hacer clic sobre el nodo (recibe el registro del nodo como contexto)    |
| `onMove`    | string  | no          | Acciones separadas por coma a ejecutar al mover el nodo (drag & drop)                        |
| `orderBy`   | string  | no          | Campo por el que ordenar los registros de este nodo                                          |

## Elemento `<field>` dentro de `<node>`

| Atributo    | Tipo   | Descripción                                                                 |
|-------------|--------|-----------------------------------------------------------------------------|
| `name`      | string | Nombre del campo en el modelo                                               |
| `as`        | string | Nombre de la columna del tree a la que se mapea. Si coincide, se puede omitir |
| `selection` | string | Nombre de la selección para renderizar el valor como etiqueta               |

## Elemento `<button>` dentro de `<node>`

Añade un botón en una `<column type="button">`: el `name` MUST coincidir con el de la columna; se declara en el nodo hoja y no en el raíz (la columna queda vacía en los agrupadores).

| Atributo  | Tipo   | Obligatorio | Descripción                                                              |
|-----------|--------|-------------|--------------------------------------------------------------------------|
| `name`    | string | sí          | El de la columna (ver arriba)                                            |
| `onClick` | string | sí          | Acción a ejecutar al hacer clic                                          |
| `icon`    | string | no          | Icono del botón (nombre de icono Material o ruta de imagen)              |
| `help`    | string | no          | Texto de tooltip que aparece al pasar el ratón                           |
| `prompt`  | string | no          | Mensaje de confirmación antes de ejecutar la acción                      |

En botones de `<node>` **MUST NOT** usarse `iconHover`, `link`, `outline`, `size`, `showTitle`, `widget`, `css`, `height`, `width`, `depends`, `colSpan`, `colOffset`, `rowSpan` y `rowOffset`.

## Integración con `<action-view>`

```xml
<action-view name="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-action" title="Trámite" model="com.educaflow.system.ventanilla.db.AsistenteNuevoExpediente">
    <view type="tree" name="sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-tree"/>
    <context name="_centroId" expr="eval: centro?.id"/>
    <context name="_hayQueElegirCentro" expr="eval: hayQueElegirCentro"/>
    <context name="_presentadoEnPapel" expr="eval: presentadoEnPapel"/>
    <context name="_tramiteIds" expr="eval: tramitesDisponibles?.collect{it.id}"/>
</action-view>
```

- `model` → `actions.md` §"`<action-view>`", aunque el tree tenga nodos de distintos modelos.
- Los ejemplos de tree salen de `ventanilla`, exenta de las `VAR-*`.
- `home="true"` en el `<action-view>` permite usarla como acción de inicio (home action).
- Los `<context>` del action-view y los `<search-fields>` de un dashlet llegan a los `domain` de los nodos como `:nombreParam`.

## Patrones de uso habituales

→ `examples/tree-patrones.md` (cárgalo cuando escribas el XML de un `<tree>` y necesites un ejemplo completo: dos niveles, columnas de botones, parámetros de búsqueda).

## Convención de nombres

Convención general → `SKILL.md` §"Nombre de las vistas y acciones"; el tree lleva sufijo `-tree` (`{marcadorMódulo}.{Variante}@{Entidad}-tree`, p.ej. `sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-tree`) y su action-view `-action`.
El `onClick` de un `<node>` o de un `<button>` apunta a un `<action-group>` `{contexto}-onClick-action` / `{contexto}-{botón}-action` (`VAR-4.1`), p.ej. `sysVentanilla.ElegirTramite@AsistenteNuevoExpediente.Tramite-onClick-action`.

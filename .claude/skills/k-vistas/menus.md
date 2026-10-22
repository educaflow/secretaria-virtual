# Menús de Axelor

Los menús se definen con `<menuitem>` en ficheros XML con el formato estándar de las vistas (namespace, schema → `SKILL.md`).

## Tipos de menuitems
- raíz: sección principal del menú; sin `action` ni `parent`, solo `title` y `order`.
- hoja: entrada final que abre una vista; `action` apuntando a una `action-view` y `parent` apuntando al raíz o subsección al que pertenece.
- de ocultación: no declara ningún menú de la secretaría virtual, **redefine** uno de Axelor (`menu-team`, `menu-dms`, `menu-admin`…) para que no se muestre. Ver «Ocultar un menú de Axelor».

## Ubicación de los menuitems
- TODOS los `<menuitem>` viven en `src/main/java/com/educaflow/secretariavirtual/menus/`, en dos ficheros y solo dos (VAR-1.3):
  - `menus.xml`: el árbol de la aplicación (raíz y hoja); los menús de sistemas y subsistemas nuevos se AÑADEN a este fichero.
  - `hide-menus.xml`: SOLO menuitems de ocultación.
- **MUST NOT** crear `menus-<subsistema>.xml` ni ningún otro fichero de menuitems (tampoco en `views/`); si un diseño los lista, es un error del diseño que se corrige antes de implementar.
- **MUST NOT** declarar un menú normal en `hide-menus.xml` ni ocultar desde `menus.xml` (VAR-10.5).
- Cada `<menuitem>` hoja va justo debajo del raíz al que pertenece.

## Ocultar un menú de Axelor
Para quitar un menú de Axelor **NO se toca AOP**: se redefine en `hide-menus.xml`.

```xml
<menuitem id="secretariaVirtual-hide-menu-dms" name="menu-dms" title="Documents__!!" hidden="true"/>
```

Reglas de un menuitem de ocultación (**MUST**, las tres; VAR-10.5):
- `name` = nombre EXACTO del menú de Axelor, sin sufijo `-menuitem`.
- `hidden="true"`.
- `id` que empieza por `secretariaVirtual-`. **CRITICAL**: sin `id` la ocultación NO funciona.
- No lleva `order` ni `groups`; el `title` es el de Axelor con `__!!` (para que el generador de i18n no pida traducirlo).

Ocultar un raíz oculta también todo su submenú.

## Etiqueta `<menuitem>`

### Atributos

| Atributo | Descripción | Obligatorio |
|---|---|---|
| `name` | Identificador único (ver convención de nombres) | Sí |
| `title` | Texto visible | Sí |
| `order` | Entero desde 1; no se repite dentro del mismo submenú (VAR-10.2) | Sí |
| `parent` | Menuitem padre | Solo hojas |
| `action` | `action-view` que abre | Solo hojas |
| `icon` | Icono | No |
| `groups` | **Exactamente** `admins`, `admins,users` o `users`; ni otros roles ni `users,admins` (VAR-10.1) | Sí |
| `if` | **MUST NOT** escribirse: lo añade el preprocesador (→ `menus-visibilidad.md`) | No |
| `tag-count` | `true` pinta el número de filas del `<domain>` de su `action-view`; solo en hojas con `action` | No |
| `tag-count-hide-at-zero` | → §"Contadores (`tag-count`)" | Sí, si hay `tag-count="true"` |

### Formato del XML
**MUST** (VAR-10.3): cada `<menuitem>` en una única línea; atributos en el orden `name`, `parent`, `title`, `action`, `tag-count`, `tag-count-hide-at-zero`, `icon`, `groups`, `order` (los que no apliquen se omiten; `order` SIEMPRE al final); separados por un único espacio; indentación 4 espacios por nivel de `parent` (raíz a 0).

- ✅ `<menuitem name="registro-entrada-menuitem" parent="registro-menuitem" title="Entrada" action="subsysRegistroEntradaSalida.Main@RegistroEntrada-action" groups="admins,users" order="1"/>`
- ❌ `<menuitem name="registro-entrada-menuitem" order="1" parent="registro-menuitem" …/>` (`order` no al final); `<menuitem name="x-menuitem"    parent="y-menuitem" …/>` (espacios de alineación); atributos partidos en varias líneas.

## Visibilidad por usuario (`MenuSecurityService`)

→ `menus-visibilidad.md` (cárgalo cuando haya que condicionar un menú por cargo, tipo de usuario o perfil).

## Contadores (`tag-count`)

- `tag-count="true"` solo en bandejas de **pendientes**; no en históricos (cerrados, finalizados, todos).
- `tag-count-hide-at-zero="true"` oculta el contador mientras vale 0 (reaparece sin recargar); si falta o no vale `true`, el 0 se ve.
- **MUST** acompañar `tag-count="true"` con `tag-count-hide-at-zero` explícito `true` o `false` (VAR-10.6), para que ocultar el cero sea una decisión y no un olvido.

✅ `<menuitem name="firmas-pendientes-menuitem" parent="firmas-menuitem" title="Pendientes" action="subsysFirmas.Pendiente@TareaFirma-action" tag-count="true" tag-count-hide-at-zero="true" groups="admins,users" order="1"/>`
❌ `tag-count="true"` sin `tag-count-hide-at-zero`; `tag-count-hide-at-zero="true"` sin `tag-count="true"`.

## Convención de nombres de menuitems raiz:

(VAR-10.4)
- raíz: título en camelCase + `-menuitem`.
- hoja: nombre del padre sin `-menuitem` + `-` + título en camelCase + `-menuitem`.

#### Ejemplos

| Titulo del menú         | parent                         | Nombre                                      |
|-------------------------|--------------------------------|---------------------------------------------|
| Expedientes             |                                | `expedientes-menuitem`                      |
| Abiertos                | `expedientes-menuitem`         | `expedientes-abiertos-menuitem`             |
| Cerrados por el cliente | `expedientes-menuitem`         | `expedientes-cerradosCliente-menuitem` |
| Firmar documentos       |                                | `firmarDocumentos-menuitem`                 |
| Pendientes              | `firmarDocumentos-menuitem`    | `firmarDocumentos-pendientes-menuitem`      |

## Ejemplos completos

### Menú raíz — fichero en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml`

```xml
<menuitem name="sistemaEducativo-menuitem" title="Sistema educativo" groups="admins" order="1"/>
    <menuitem name="sistemaEducativo-ciclos-menuitem" parent="sistemaEducativo-menuitem" title="Ciclos" action="subsysSistemaEducativo.Main@Ciclo-action" groups="admins" order="1"/>
    <menuitem name="sistemaEducativo-centro-menuitem" parent="sistemaEducativo-menuitem" title="Centro" action="subsysSistemaEducativo.Main@Ciclo-action" groups="admins" order="2"/>

<menuitem name="firmarDocumentos-menuitem" title="Firmar documentos" groups="admins,users" order="2"/>
    <menuitem name="firmarDocumentos-todos-menuitem" parent="firmarDocumentos-menuitem" title="Todos" action="subsysFirma.Todos@TareaFirma-action" groups="admins,users" order="1"/>
    <menuitem name="firmarDocumentos-pendientes-menuitem" parent="firmarDocumentos-menuitem" title="Pendientes" action="subsysFirma.Pendiente@TareaFirma-action" groups="admins,users" order="2"/>
    <menuitem name="firmarDocumentos-firmados-menuitem" parent="firmarDocumentos-menuitem" title="Firmados" action="subsysFirma.Firmado@TareaFirma-action" groups="admins,users" order="3"/>
    <menuitem name="firmarDocumentos-rechazados-menuitem" parent="firmarDocumentos-menuitem" title="Rechazados" action="subsysFirma.Rechazado@TareaFirma-action" groups="admins,users" order="4"/>
```

Se deja una línea en blanco entre cada grupo de menú raíz.

## Referencia
Detalle completo de atributos y elementos: `references/menu.md`.

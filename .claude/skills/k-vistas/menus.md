# Menús de Axelor

Los menús se definen con `<menuitem>` en ficheros XML con el formato estándar de las vistas (namespace, schema → `SKILL.md`).

## Índice

- Tipos de menuitems
- Ubicación de los menuitems
- Ocultar un menú de Axelor
- Etiqueta `<menuitem>`: atributos y formato del XML
- Visibilidad por usuario (`MenuSecurityService`)
- Contadores (`tag-count`)
- Convención de nombres de menuitems
- Ejemplos completos
- Referencia

## Tipos de menuitems
- raíz: sección principal del menú; sin `action` ni `parent`, solo `title`, `groups` y `order`.
- hoja: entrada final que abre una vista; `action` apuntando a una `action-view` y `parent` apuntando al raíz o subsección al que pertenece.
- de ocultación: no declara ningún menú de la secretaría virtual, **redefine** uno de Axelor (`menu-team`, `menu-dms`, `menu-admin`…) para que no se muestre. Ver «Ocultar un menú de Axelor».

## Ubicación de los menuitems
- Todos los `<menuitem>` viven en `src/main/java/com/educaflow/secretariavirtual/menus/`, en dos ficheros y solo dos (VAR-1.3):
  - `menus.xml`: el árbol de la aplicación (raíz y hoja); los menús de sistemas y subsistemas nuevos se añaden a este fichero.
  - `hide-menus.xml`: solo menuitems de ocultación.
- **MUST NOT** crear `menus-<subsistema>.xml` ni ningún otro fichero de menuitems (tampoco en `views/`); si un diseño los lista, es un error del diseño que se corrige antes de implementar.
- **MUST NOT** declarar un menú normal en `hide-menus.xml` ni ocultar desde `menus.xml` (VAR-10.5).
- Cada `<menuitem>` hoja va justo debajo del raíz al que pertenece.

## Ocultar un menú de Axelor
Para quitar un menú de Axelor **MUST NOT** tocarse AOP: se redefine en `hide-menus.xml`.

- ✅ `<menuitem id="secretariaVirtual-hide-menu-dms" name="menu-dms" title="Documents__!!" hidden="true"/>`
- ❌ `<menuitem name="menu-dms" title="Documents__!!" hidden="true"/>` (sin `id` no oculta); `<menuitem id="secretariaVirtual-hide-menu-dms" name="menu-dms-menuitem" …/>` (`name` no es el del menú de Axelor)

Reglas de un menuitem de ocultación (**MUST**, las tres; VAR-10.5):
- `name` = nombre exacto del menú de Axelor, sin sufijo `-menuitem`.
- `hidden="true"`.
- `id` que empieza por `secretariaVirtual-`. **CRITICAL**: sin `id` la ocultación no funciona.

No lleva `order` ni `groups`; el `title` es el de Axelor con `__!!` (→ CLAUDE.md §"i18n").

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
| `groups` | **MUST** ser `admins`, `admins,users` o `users`; ni otros roles ni `users,admins` (VAR-10.1) | Sí |
| `if` | **MUST NOT** escribirse: lo añade el preprocesador (→ `menus-visibilidad.md`) | No |
| `tag-count` | `true` pinta el número de filas del `<domain>` de su `action-view`; solo en hojas con `action` | No |
| `tag-count-hide-at-zero` | → §"Contadores (`tag-count`)" | Sí, si hay `tag-count="true"` |

### Formato del XML
**MUST** (VAR-10.3):
- Una línea por `<menuitem>` → `CLAUDE.md` §"Formato de código".
- Atributos en el orden `name`, `parent`, `title`, `action`, `tag-count`, `tag-count-hide-at-zero`, `icon`, `groups`, `order`; los que no apliquen se omiten y `order` **MUST** ir al final.
- Atributos separados por un único espacio.
- Indentación de 4 espacios por nivel de `parent` (raíz a 0).

- ✅ `<menuitem name="registro-entrada-menuitem" parent="registro-menuitem" title="Entrada" action="subsysRegistroEntradaSalida.Main@RegistroEntrada-action" groups="admins,users" order="1"/>`
- ❌ `<menuitem name="registro-entrada-menuitem" order="1" parent="registro-menuitem" …/>` (`order` no al final); `<menuitem name="x-menuitem"    parent="y-menuitem" …/>` (espacios de alineación).

## Visibilidad por usuario (`MenuSecurityService`)

→ `menus-visibilidad.md` (cárgalo cuando haya que condicionar un menú por cargo, tipo de usuario o perfil).

## Contadores (`tag-count`)

- `tag-count="true"` solo en bandejas de **pendientes**; no en históricos (cerrados, finalizados, todos).
- `tag-count-hide-at-zero="true"` (atributo del fork de AOP de EducaFlow, no está en `references/menu.md`) oculta el contador mientras vale 0 (reaparece sin recargar); si falta o no vale `true`, el 0 se ve.
- **MUST** acompañar `tag-count="true"` con `tag-count-hide-at-zero` explícito `true` o `false` (VAR-10.6).

✅ `firmarDocumentos-pendientes-menuitem` de §"Ejemplos completos".
❌ `tag-count="true"` sin `tag-count-hide-at-zero` (el 0 se ve sin que nadie lo haya decidido); `tag-count-hide-at-zero="true"` sin `tag-count="true"` (no hay contador que ocultar).

## Convención de nombres de menuitems

(VAR-10.4)
- raíz: título en camelCase + `-menuitem`.
- hoja: nombre del padre sin `-menuitem` + `-` + título en camelCase + `-menuitem`.
- ❌ `ciclos-menuitem` colgando de `sistemaEducativo-menuitem` (falta el prefijo del padre); `sistemaEducativo-ciclos` (falta `-menuitem`); `sistemaEducativo-Ciclos-menuitem` (el título no está en camelCase).

### Ejemplos

| Título del menú         | parent                         | Nombre                                      |
|-------------------------|--------------------------------|---------------------------------------------|
| Expedientes             |                                | `expedientes-menuitem`                      |
| Cerrados por el cliente | `expedientes-menuitem`         | `expedientes-cerradosPorElCliente-menuitem` |

## Ejemplos completos

### Menú raíz — fichero en `src/main/java/com/educaflow/secretariavirtual/menus/menus.xml`

```xml
<menuitem name="sistemaEducativo-menuitem" title="Sistema educativo" groups="admins" order="1"/>
    <menuitem name="sistemaEducativo-ciclos-menuitem" parent="sistemaEducativo-menuitem" title="Ciclos" action="subsysSistemaEducativo.Main@Ciclo-action" groups="admins" order="1"/>

<menuitem name="firmarDocumentos-menuitem" title="Firmar documentos" groups="admins,users" order="2"/>
    <menuitem name="firmarDocumentos-pendientes-menuitem" parent="firmarDocumentos-menuitem" title="Pendientes" action="subsysFirmas.Pendiente@TareaFirma-action" tag-count="true" tag-count-hide-at-zero="true" groups="admins,users" order="2"/>
```

Se deja una línea en blanco entre cada grupo de menú raíz.

## Referencia
Detalle completo de atributos y elementos: `references/menu.md` (cárgalo si un atributo de `<menuitem>` no está aquí).

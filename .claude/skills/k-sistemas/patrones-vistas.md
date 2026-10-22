# Patrones estructurales de vistas

### Patrón 1 — Maestro-Detalle

Para una `one-to-many` que se edita inline:

- `<panel-related>` con `grid-view` y `form-view` → `k-vistas` `forms.md` §"`<panel-related>`".
- Form hijo con `onNew="subsys{X}.Main@{Padre}.{Hijo}-onNew-action"` → `k-vistas` `forms.md` §"Form modal (entidad hija en `panel-related`)".
- La `action-record` del `onNew` asigna `eval: __parent__` al campo de relación inversa → `k-vistas` `actions.md` §"`<action-record>`".
- Si hay varias colecciones, agrúpalas dentro de `<panel-tabs>`.
- Aplica a cualquier profundidad: cada nivel repite su `panel-related`, su form hijo con `onNew` y su `action-record` con `__parent__`; el nombre refleja todos los niveles (`subsysSistemaEducativo.Main@Ciclo.Curso.CursoModulo-grid`) → `k-vistas` `SKILL.md` §"Jerarquía de modelos".

Para los marcadores (Processing Instructions) que separan las vistas y las secciones de acciones, consultar el skill `k-vistas` (sección "Marcadores de bloque y sección (Processing Instructions)").

### Patrón 2 — Fichero de menú

- El fichero de menú (`secretariavirtual/menus/{NNN}_menuitem_{nombre}.xml`) contiene **solo `<menuitem>`**.
- La `<action-view>` que abre la vista vive en el fichero de vistas del subsistema/sistema, no en el de menú.
- Raíz sin `action` (solo `title` y `order`) e hijos apuntando a la `action-view` → `k-vistas` `menus.md` §"Tipos de menuitems".

### Patrón 3 — Selector en campos many-to-one

→ `k-vistas` `forms.md` §"Plantilla básica de un formulario" (`grid-view` → `Ref@…-grid`, `form-view` → `Ref@…-form`, `VAR-6.3`) y §"Atributos" (`domain` filtra los elegibles sobre `self.`).

### Patrón 4 — Máquina de estados en un form

- El form tiene un campo `<field name="pasoActual" showIf="false" />` que define el estado actual.
- Paneles con `showIf="pasoActual=='paso1Inicio'"` para mostrar/ocultar según el estado.
- `action-record` que asignan `pasoActual` al nuevo estado, en la sección de acciones básicas (ejemplo → `k-vistas` `actions.md` §"`<action-record>`").
- `onLoad="subsys{X}.{Estado}@{Entidad}-set-pasoActual-{pasoInicial}-action"` para inicializar al primer paso al abrir el formulario.

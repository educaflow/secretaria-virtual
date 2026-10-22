# Menuitem

## Atributos

| Nombre | Descripción |
|---|---|
| **name** | Nombre único del menuitem |
| parent | Nombre del menuitem padre |
| **title** | Texto visible en el menú |
| icon | Nombre del icono |
| icon-background | Color de fondo del icono (predefinido o hex HTML) |
| action | Acción al hacer clic (debe ser una `action-view`) |
| order | Orden de aparición en el menú |
| groups | Grupos de usuarios, separados por comas, que pueden verlo |
| top | Si se muestra en la barra superior |
| left | Si se muestra en el panel izquierdo |
| hidden | Si se oculta |
| tag | Etiqueta estática sobre el menuitem |
| tag-count | Usa como etiqueta el conteo de registros de la acción |
| tag-count-hide-at-zero | Oculta la etiqueta cuando vale 0 (fork de AOP de EducaFlow) → `menus.md` §"Contadores (`tag-count`)" |
| tag-get | Método que devuelve el valor de la etiqueta |
| tag-style | Estilo de la etiqueta: `default`, `important`, `success`, `warning`, `inverse`, `info` |

## Reglas de visibilidad

- Raíz (sin `parent`): restringido por defecto, requiere `groups` o `roles`.
- Hijo (con `parent`): visible para todos por defecto salvo `groups` o `roles`.

## Ejemplo completo

```xml
<!-- Menú raíz -->
<menuitem name="subsysFirma-menuitem" title="Firmar documentos" groups="admins" order="550"/>

<!-- Entradas hijo con acción -->
<menuitem name="subsysFirma-pendiente-menuitem" parent="subsysFirma-menuitem" title="Pendientes" action="subsysFirma.Pendiente@TareaFirma-action" groups="admins" order="1"/>

<!-- Entrada con tag dinámico -->
<menuitem name="subsysFirma-pendiente-menuitem" parent="subsysFirma-menuitem" title="Pendientes" action="subsysFirma.Pendiente@TareaFirma-action" tag-count="true" tag-style="warning" order="1"/>
```

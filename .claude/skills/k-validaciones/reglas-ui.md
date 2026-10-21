# Reglas de UI (`RUI-`)

Una regla de UI (`RUI-`) solo afecta a lo que ve y puede editar el usuario: **no bloquea operaciones ni modifica el estado del sistema**.
Qué es la define la spec; aquí solo **cómo se implementa**.

---

## 1. Tabla de decisión: qué mecanismo usar

| Necesidad | Mecanismo | `disparador` (spec) |
|---|---|---|
| Mostrar/ocultar campo o panel según expresión simple | `showIf` / `hideIf` en el `<field>` o `<panel>` | `continuo` |
| Marcar readonly o required según expresión simple | `readonlyIf` / `requiredIf` en el `<field>` | `continuo` |
| Cambiar otro atributo (`domain`, `title`, `hidden`, …) | `<action-attrs>` desde `onNew`, `onLoad` u `onChange` | `al crear` → `onNew`; `al cargar` → `onLoad`; `al cambiar <campo>` → `onChange` del campo disparador |
| Fijar valor por defecto al crear | `<action-record>` desde el `onNew` del formulario | `al crear` |
| Asignar valor a un campo cuando cambia otro | `<action-record>` desde el `onChange` del campo disparador | `al cambiar <campo>` |
| Filtrar opciones de un campo relacional | `<action-attrs>` con `name="domain"` sobre el campo relacional | `al cambiar <campo>` |

Regla práctica: expresión booleana corta sobre el propio registro → atributo inline (`showIf`, `readonlyIf`, `requiredIf`); lógica condicional, varias asignaciones o filtros dinámicos → `<action-attrs>` o `<action-record>` desde un evento.

---

## 2. Atributos inline (`showIf`, `hideIf`, `readonlyIf`, `requiredIf`)

Los `*If` se reevalúan solos: **MUST NOT** añadir `onChange` para lo que ya hace un `*If`.

```xml
<panel name="paso2Rechazado" title="Rechazar firmar el documento"
       showIf="pasoActual == 'paso2Rechazado'">
    ...
</panel>

<field name="fechaResolucion" readonlyIf="estado == 'CERRADO'"/>
<field name="motivoRechazo"  requiredIf="estado == 'RECHAZADO'"/>
```

---

## 3. `<action-attrs>` desde un evento

Cada `<attribute>` modifica un atributo del campo/panel indicado en `for`: `name` (atributo a cambiar), `expr` (valor o expresión `eval:`), opcionalmente `if` (solo se aplica si la condición es cierta).

| `name` del atributo | Para qué |
|---|---|
| `hidden` | Ocultar/mostrar el campo, panel o botón (alternativa a `showIf`/`hideIf`) |
| `readonly` | Marcar solo lectura (alternativa a `readonlyIf`) |
| `required` | Marcar requerido (alternativa a `requiredIf`) |
| `domain` | Filtrar el dominio de un campo relacional |
| `value` | Asignar un valor (alternativa imperativa a `<action-record>`) |
| `value:add` / `:del` | Añadir/quitar elementos a un campo many-to-many o lista |
| `selection-in` | Restringir las opciones disponibles de un campo `<selection>` |
| `title` | Cambiar el título del campo |
| `active` | Activar (poner como tab visible) un `<panel>` dentro de un `<panel-tabs>` |

```xml
<!-- Filtrar dinámicamente el dominio de plantilla según el tipoDocumento elegido -->
<action-attrs name="subsysXxx.Main@MiEntidad-set-plantilla.domain-tipoDocumento-action">
    <attribute for="plantilla" name="domain"
               expr="eval: &quot;self.tipoDocumento.id = ${tipoDocumento?.id}&quot;"/>
</action-attrs>

<!-- Restringir las opciones de estado según un flag, con if= -->
<action-attrs name="subsysXxx.Main@MiEntidad-set-estado.selection-in-action">
    <attribute for="estado" name="selection-in" expr="eval: ['BORRADOR', 'ENVIADO']" if="!esAdmin"/>
    <attribute for="estado" name="selection-in" expr="eval: ['BORRADOR', 'ENVIADO', 'APROBADO']" if="esAdmin"/>
</action-attrs>
```

Desde la vista, en el evento adecuado, siempre a través de un `<action-group>` (`k-vistas/actions.md` §"Eventos habituales donde se usan"):

```xml
<action-group name="subsysXxx.Main@MiEntidad-onChange-tipoDocumento-action">
    <action name="subsysXxx.Main@MiEntidad-set-plantilla.domain-tipoDocumento-action"/>
</action-group>

<field name="tipoDocumento" onChange="subsysXxx.Main@MiEntidad-onChange-tipoDocumento-action"/>
```

---

## 4. `<action-record>` para valores por defecto y asignaciones

```xml
<action-record name="subsysXxx.Main@MiEntidad-set-centro-currentUser-action" model="com.educaflow.subsystem.xxx.db.MiEntidad">
    <field name="centro" expr="eval: __user__.centro"/>
</action-record>
```

Se referencia desde el `onNew` del formulario, que apunta a un `<action-group>` que incluye la asignación de valores por defecto (→ `k-vistas/actions.md`).

> Un valor por defecto al crear es una `RUI-`, no una `RN-`: no se escribe nada en BD hasta que el usuario pulsa Guardar.

---

## 5. Referencias

- [`validaciones.md`](validaciones.md) — `VAL-` (bloquean); `RUI-` solo UX.
- [`reglas-negocio.md`](reglas-negocio.md) — `RN-` (modifican el estado del sistema); `RUI-` solo formulario.
- `k-vistas/actions.md` — sintaxis completa de `<action-attrs>`, `<action-record>` y `<action-group>` con eventos (`onNew`, `onLoad`, `onChange`).

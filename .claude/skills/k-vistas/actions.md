# Action (Acciones)

## Índice

- Tipos de acciones en Axelor: `<action-view>`, `<action-method>`, `<action-attrs>`, `<action-record>`, `<action-group>`, `<action-validate>`, `<action-condition>`, patrón `Local-validateXXX-action`, `<action-script>`
- Convenciones de nombres para las acciones
- Eventos habituales donde se usan
- Acciones predefinidas del framework de Axelor
- Orden de las acciones en el código
- Referencia

## Tipos de acciones en Axelor

### `<action-view>`

Se llama desde los menús: abre un grid y/o un form para un modelo.

```xml
<action-view name="subsysFirmas.Pendiente@TareaFirma-action" title="Documentos pendientes de firma" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <view type="grid" name="subsysFirmas.Pendiente@TareaFirma-grid"/>
    <view type="form" name="subsysFirmas.Pendiente@TareaFirma-form"/>
    <view-param name="show-toolbar-grid" value="false"/>
    <view-param name="show-toolbar-form" value="false"/>
    <view-param name="forceEdit" value="true"/>
    <view-param name="reload-grid" value="true"/>
    <domain>self.estadoTareaFirma= :estadoTareaFirma and firmante.id= :firmanteId</domain>
    <context name="estadoTareaFirma" expr="PENDIENTE"/>
    <context name="firmanteId" expr="eval:__user__.id"/>
</action-view>
```

- `model` es obligatorio (`VAR-9.1`), también si abre un `<tree>` o un `<chart>`: el de la `{Entidad}` del nombre.
- Si un grid llama a un form, **MUST** ir primero el grid y después el form (`VAR-9.1`).
- Si el grid no tendrá botón de nuevo: `<view-param name="show-toolbar-grid" value="false"/>`.
- Si abre un form: `<view-param name="show-toolbar-form" value="false"/>` (`VAR-9.2`).
- Si su `<view type="grid">` referencia un grid con `canEditOnClick="true"`: `<view-param name="forceEdit" value="true"/>` (el form se abre en edición) (`VAR-9.2`).
- Filtrar el grid: `<domain>` con sintaxis de dominios de Axelor y parámetros con `<context name="param" expr="valor"/>`.

### `<action-method>`

Llama a un método Java de un controlador.

- Acciones **globales** (no pertenecen a ninguna entidad: definidas una sola vez en `DefaultModelController.xml`, `base/infrastructure/controller`, sin atributo `model`, y referenciadas tal cual): `remote-validationSave-action`, `remote-validationDelete-action` y `remote-refreshTab-action` (esta, en el popup sin grid, → `forms.md` §"Plantilla básica de un formulario").
- **MUST NOT** crear un `<action-method>` de validación por entidad para guardar/borrar: se usan las globales (`VAR-2.5`/`VAR-7.3`, `k-validaciones/validaciones.md` §5).
  Los `<action-method>` propios de una entidad son para **operaciones custom**.

```xml
<action-method name="subsysFirmas.Pendiente@TareaFirma-Remote-marcarComoFirmada-action" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <call class="com.educaflow.subsystem.firmas.controller.TareaFirmaController" method="marcarComoFirmada" />
</action-method>
```

- `model`: opcional pero recomendable; si se pone, el modelo principal sobre el que actúa la acción.
- `class`: clase Java del controlador; `method`: el método, anotado con `@CallMethod`.
- Sin argumentos, la firma Java es `(ActionRequest actionRequest, ActionResponse actionResponse)`.
- Con argumentos (`method="enviarCorreo(id,nombre)"`) el método recibe los valores del contexto como parámetros (`public void enviarCorreo(Long id,String nombre)`) → `references/actions.md` §"Method Action".

### `<action-attrs>`

Cambia atributos de campos (`readonly`, `hidden`, `required`, `domain`, `value`…) según expresiones:

```xml
<action-attrs name="subsysSistemaEducativo.Main@LeyEducativa-set-code.readonly-true-action">
  <attribute for="code" name="readonly" expr="true" />
</action-attrs>
```

Atributos `for`/`name`/`expr` → `references/actions.md` §"Attrs Action".

### `<action-record>`

Asigna valores, por defecto o calculados, a campos del registro (atributos `name`/`expr` del `field` → `references/actions.md` §"Record Action").

```xml
<action-record name="subsysSistemaEducativo.Main@Ciclo.Curso-set-ciclo-parent-action" model="com.educaflow.subsystem.sistemaeducativo.db.Curso">
    <field name="ciclo" expr="eval: __parent__"/>
</action-record>
```

- `expr="eval: __parent__"` asigna el registro padre en una vista anidada.

```xml
<action-record name="subsysFirmas.Pendiente@TareaFirma-set-situacionFirma-calculada-action" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <field name="situacionFirma" expr="call:com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController:getSituacionFirma()"/>
</action-record>
```

- `expr="call:{FQCN}:{metodo}(args)"` llama a un método **type3** del controlador (`k-sistemas/controladores.md` §"Estructura del controlador") y asigna al campo lo que devuelve.
  - El método **MUST** llevar `@CallMethod`.
  - Los **paréntesis son obligatorios** aunque no haya argumentos.
  - ✅ `expr="call:com.educaflow.system.ventanilla.controller.BandejaController:idsPendientesDeMi()"`
  - ❌ `expr="call:…BandejaController:idsPendientesDeMi"` (sin paréntesis Axelor busca la firma `(ActionRequest, ActionResponse)`)
  - Los argumentos se resuelven contra el **contexto del formulario** (`id`, el valor de un campo…): `…:calcularAlgo(id)`.
  - Sirve para campos del modelo y para **campos dummy de vista** (no existen en `domains.xml`, solo alimentan `showIf`).
  - Úsalo en vez de un `<action-method>` cuando el servidor solo **calcula un valor para un campo**; si hay que mostrar mensajes, cerrar la ventana o tocar varios campos → `<action-method>` con método type1.

### `<action-group>` — secuencia de acciones principales

```xml
<action-group name="subsysSistemaEducativo.Main@LeyEducativa-btnSave-action">
    <action name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-action"/>
    <action name="remote-validationSave-action"/>
    <action name="save"/>
    <action name="force-back"/>
</action-group>
```

- Lista las acciones en orden; si una falla, no sigue.
- Secuencias de los botones estándar del form principal (`btnSave`, `btnDelete`, `btnCancel`, popup sin grid; `VAR-7.2`) y su motivo → `forms.md` §"Plantilla básica de un formulario".
- Form **modal** de un detalle (`save-modal`/`delete-modal`, sin `remote-validation*`) → `forms.md` §"Form modal (entidad hija en `panel-related`)".
- Form **maestro en popup** (`save-modal`/`close`) → `forms.md` §"Form maestro en popup (abierto desde un `panel-dashlet`)".
- Operaciones custom: si el controlador de `Remote-{Op}-action` tiene `validate{Op}`, el fichero **MUST** declarar `Remote-validate{Op}-action` (mismo contexto) y la validación **MUST** ir **inmediatamente antes** de la operación, sin acciones intercaladas (`VAR-7.4`):

```xml
<action-group name="subsysNotificaciones.Main@Correo-btnReenviar-action">
    <action name="subsysNotificaciones.Main@Correo-Remote-validateReenviar-action"/>
    <action name="subsysNotificaciones.Main@Correo-Remote-reenviar-action"/>
</action-group>
```

- ✅ el bloque de arriba: `Remote-validateReenviar` justo antes de `Remote-reenviar`.
- ❌ `Remote-validateReenviar` → `remote-refreshTab-action` → `Remote-reenviar` (acción intercalada entre la validación y la operación).

### `<action-validate>`

Validaciones locales de todo el formulario, sin campo concreto, con mensajes `error`/`alert`/`info`/`notify`:

```xml
<action-validate name="subsysVentas.Main@Producto-Local-validateSave-action">
    <error message="Ni el nombre ni el código pueden ser dd" if="name=='dd' || code=='dd'"/>
    <error message="Si el estado está cancelado no es posible que el precio sea mayor que cero" if="state=='CANCELADO' &amp;&amp; precio>0"/>
</action-validate>
```

Sintaxis completa de `error`/`alert`/`info`/`notify` → `references/actions.md` §"Validate Action".

### `<action-condition>`

Validaciones de un campo concreto, con el error bajo el campo:

```xml
<action-condition name="subsysFirmas.Pendiente@TareaFirma-Local-validateMarcarComoRechazada-action">
  <check field="motivoRechazo"/>
</action-condition>
```

Atributos de `<check>` (`field`/`if`/`error`; sin `if` comprueba que no esté vacío) → `references/actions.md` §"Condition Action".

### Patrón: `Local-validateXXX-action` directo o como `<action-group>`

→ `validacion-local.md` (cárgalo cuando escribas un `Local-validate…-action`).

### `<action-script>`

Existe en Axelor (script `js`/`groovy` en lugar de un controlador; sintaxis y variables `$request`/`$response`/`$em` → `references/action-script.md`, cárgalo cuando haya que leer o mantener un `<action-script>`).
En este proyecto **MUST NOT** usarse; en su lugar, controlador Java + servicio (→ `k-sistemas/controladores.md`).

## Convenciones de nombres para las acciones

```
{marcadorMódulo}.{Variante}@{Entidad}[.{Entidad}]*-[{evento}|Local-{nombreValidacion}|Remote-{nombreFuncionJava}|set-{asignacion}]-action
```

| Parte                            | Descripción                                                                     | Ejemplo                                         |
|----------------------------------|---------------------------------------------------------------------------------|-------------------------------------------------|
| `{marcadorMódulo}`                      | → `SKILL.md` §"Marcador de módulo"                                             | `subsysSistemaEducativo`, `subsysFirmas`         |
| `{Entidad}`                      | Nombre exacto de la clase Java                                                  | `LeyEducativa`, `TareaFirma`                    |
| `{Variante}@`                       | Variante: para qué sirve el bloque                                             | `Main@…`, `Pendiente@…`, `Firmado@…`               |
| `{evento}`                       | Marcador `btn{Nombre}` u `on{Evento}`: `action-group` de botón o evento         | `onLoad`, `btnSave`                             |
| `Local-{nombreValidacion}`       | Validación cliente: `action-validate`, `action-condition` o `action-group`      | `Local-validateSave`                            |
| `Remote-{nombreFuncionJava}`     | Llamada a función Java en el servidor (`action-method` o `action-script`)       | `Remote-marcarComoFirmada`                      |
| `set-{campo}-{valor}`            | Asigna un valor a un campo (`<action-record>`)                                  | `set-centro-null`                               |
| `set-{campo}.{atributo}-{valor}` | Modifica un atributo de un campo (`<action-attrs>`)                             | `set-apellidos.readonly-true`                   |
| `-action`                        | Terminación fija siempre al final                                               |                                                 |

- ✅ `subsysFirmas.Pendiente@TareaFirma-Remote-marcarComoFirmada-action` (`VAR-2.2`).
- ❌ `subsysSistemaEducativo.Main@LeyEducativa-validateSave-action` (falta `Local-`); `subsysSistemaEducativo.Main@LeyEducativa-btnSave` (falta `-action`); `subsysSistemaEducativo.Main@LeyEducativa-Remote-MarcarComoFirmada-action` (la función Java empieza en minúscula).
- **MUST** seguirse la convención → `SKILL.md` §"Nombre de las vistas y acciones".
- Excepción: las acciones globales (§`<action-method>`) llevan su nombre tal cual.
- **MUST NOT** declarar una acción con `@` que nadie referencie (sitios de referencia de `VAR-4.1`: menú, botón, evento, `action` del grid, chart…): sin acciones huérfanas (`VAR-4.2`).

## Eventos habituales donde se usan

- Eventos de vista: `onNew`, `onLoad`, `onSave`, `onChange`, `onSelect`, `onClick`.
- Estos eventos **MUST** referenciar un `<action-group>`, nunca acciones individuales; si un evento necesita una sola acción, se crea un `<action-group>` con esa única acción y se referencia.
- Firma con AutoFirma: `onClick="serial:{contexto}-btn{X}-{sufijo}-action,{contexto}-btn{X}-action"`, para esperar la llamada asíncrona antes de seguir; **todos** los segmentos son `<action-group>` con el prefijo `{contexto}-btn{X}-` del botón, nunca un `<action-method>` suelto (`VAR-7.1`).
  - ✅ `onClick="serial:subsysFirmas.Pendiente@TareaFirma-btnPaso2FirmarGuardar-firmarConAutoFirma-action,subsysFirmas.Pendiente@TareaFirma-btnPaso2FirmarGuardar-action"`
  - ❌ `onClick="serial:subsysFirmas.Pendiente@TareaFirma-firmar-method,subsysFirmas.Pendiente@TareaFirma-btnPaso2FirmarGuardar-action"` (el primer segmento es un `<action-method>` suelto sin el prefijo del botón)

## Acciones predefinidas del framework de Axelor
Se usan sin definirlas:
- `save`: guarda el registro actual.
- `validate`: ejecuta las validaciones definidas en el formulario.
- `close`: cierra la vista actual.
- `back`: navega atrás; si el form está *dirty* pregunta antes.
- `force-back`: navega atrás sin preguntar.
- `delete`: elimina el registro actual sin modal de confirmación.
- `delete-modal`: en el form modal de un `<panel-related>`, pide confirmación y quita el registro de la colección en memoria del form padre (solo cliente; el borrado en BD llega al guardar el maestro).
- `save-modal`: en el form modal de un `<panel-related>`, confirma el registro en la colección en memoria del form padre y cierra el modal (solo cliente).
- `new`: crea un nuevo registro.
- Con qué acción cierra cada botón → `forms.md` §"Plantilla básica de un formulario" (form principal) y §"Form modal (entidad hija en `panel-related`)".

`save`/`delete` (form principal) y `save-modal`/`delete-modal` (form modal de `<panel-related>`) son las únicas formas correctas de persistir y borrar desde el cliente:

- `save`/`delete` pasan por el `ModelService` de la entidad (`validate` + `AllowProperties`).
- `save-modal`/`delete-modal` no llaman al servidor: el detalle se persiste y se valida con el `save` del maestro (sus `validate*` sí, sus `insert`/`update`/`fireActionRule_*` no).

**MUST NOT** sustituirlas por un `<action-method>` (`Remote-…-action`) propio para guardar o borrar (`VAR-2.5`/`VAR-7.3`, `k-sistemas/controladores.md`).

## Orden de las acciones en el código:

Orden obligatorio dentro de cada bloque (`VAR-3.2`/`VAR-3.3`; el `<menuitem>` → `menus.md`); el criterio de las secciones es el **rol** de la acción, no el tipo de elemento:

1. `<?sv-view?>`: `<action-view>` (solo en el bloque maestro) → `<grid>` → `<form>`/`<tree>`/`<chart>` → `<selection>`.
2. `<?sv-primary-actions?>`: primero los `<action-group>` de los botones (en el orden en que están en el formulario) y, tras una línea en blanco, los de los eventos (`onNew`, `onLoad`, …).
3. `<?sv-validations?>`: `<action-validate>`, `<action-condition>` y los `<action-group>` `Local-…`.
4. `<?sv-rules?>`: `<action-record>` y `<action-attrs>`.
5. `<?sv-remotes?>`: `<action-method>` y `<action-script>`.

### Marcadores para separar cada sección de acciones
→ `SKILL.md` §"Marcadores de bloque y sección (Processing Instructions)".

## Referencia
Atributos, sintaxis y ejemplos avanzados → `references/actions.md` (cárgalo si la sintaxis de una acción no está aquí).

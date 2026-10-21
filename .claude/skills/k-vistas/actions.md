# Action (Acciones)

Las acciones dan comportamiento a las vistas: validan, cambian atributos, ejecutan lógica, abren otras vistas y controlan la navegación.

## Tipos de acciones en Axelor

- `<action-view>`: abre una o varias vistas (`grid` y `form`) para un modelo.
- `<action-method>`: llama a un método Java de controlador (`@CallMethod`).
- `<action-attrs>`: cambia atributos de campos en tiempo real (`readonly`, `hidden`, `required`, `domain`, `value`, etc.).
- `<action-record>`: construye o completa un registro con valores por defecto o calculados.
- `<action-group>`: agrupa varias acciones y las ejecuta en secuencia.
- `<action-validate>`: lanza validaciones y mensajes generales (`error`, `alert`, `info`, `notify`).
- `<action-condition>`: valida condiciones sobre campos concretos y muestra errores bajo el campo.
- `<action-script>`: ejecuta lógica mediante script (`js` o `groovy`); en este proyecto no se usa (ver su sección).

### `<action-view>`

Se llama desde los menús: muestra un grid y/o un form para un modelo.

```xml
<action-view name="subsysFirma.Pendiente@TareaFirma-action" title="Documentos pendientes de firma" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <view type="grid" name="subsysFirma.Pendiente@TareaFirma-grid"/>
    <view type="form" name="subsysFirma.Pendiente@TareaFirma-form"/>
    <view-param name="show-toolbar-grid" value="false"/>
    <view-param name="show-toolbar-form" value="false"/>
    <view-param name="forceEdit" value="true"/>
    <view-param name="reload-grid" value="true"/>
    <domain>self.estadoTareaFirma= :estadoTareaFirma and firmante.id= :firmanteId</domain>
    <context name="estadoTareaFirma" expr="PENDIENTE"/>
    <context name="firmanteId" expr="eval:__user__.id"/>
</action-view>
```

- Grid: `<view type="grid" name="…"/>`; form: `<view type="form" name="…"/>`.
- Si un grid llama a un form, **obligatorio** primero el grid y después el form (`VAR-9.1`).
- Si el grid no tendrá botón de nuevo: `<view-param name="show-toolbar-grid" value="false"/>`.
- Siempre `<view-param name="show-toolbar-form" value="false"/>` y `<view-param name="forceEdit" value="true"/>` (con `canEditOnClick="true"` en el grid, el form se abre en edición) (`VAR-9.2`).
- Filtrar el grid: `<domain>` con sintaxis de dominios de Axelor y parámetros con `<context name="param" expr="valor"/>`.

### `<action-method>`

Llamada a un controlador Java.

- **MUST NOT** crear un `<action-method>` de validación por entidad para guardar/borrar: existen las globales `remote-validationSave-action` y `remote-validationDelete-action` (definidas una sola vez en `DefaultModelController.xml`, `base/infrastructure/controller`, sin atributo `model`) (`VAR-2.5`/`VAR-7.3`, `k-validaciones/validaciones.md` §5).
  La tercera global, `remote-refreshTab-action`, va entre `save` y `close` en un form abierto por código en popup sin grid (`VAR-7.2`).
  Los `<action-method>` propios de una entidad son para **operaciones custom**.

```xml
<action-method name="subsysFirma.Pendiente@TareaFirma-Remote-marcarComoFirmada-action" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <call class="com.educaflow.subsystem.firmas.controller.TareaFirmaController" method="marcarComoFirmada" />
</action-method>
```

- `model`: opcional pero recomendable; si se pone, el modelo principal sobre el que actúa la acción.
- `class`: clase Java del controlador; `method`: el método, anotado con `@CallMethod`.
- Sin argumentos, la firma Java es `(ActionRequest actionRequest, ActionResponse actionResponse)`:

```java
   @CallMethod
   public void marcarComoFirmada(ActionRequest actionRequest, ActionResponse actionResponse) {
  
   }
```

- Con argumentos (`method="enviarCorreo(id,nombre)"`) el método recibe los valores del contexto → `references/actions.md` §"Method Action":

```xml
<action-method name="subsysSistemaEducativo.Main@LeyEducativa-Remote-enviarCorreo-action" model="com.educaflow.subsystem.sistemaeducativo.db.LeyEducativa">
    <call class="com.educaflow.subsystem.sistemaeducativo.controller.LeyEducativaController" method="enviarCorreo(id,nombre)" />
</action-method>
```

```java
   public void enviarCorreo(Long id,String nombre) {
  
   }
```

### `<action-attrs>`

Asigna atributos de campos según expresiones (p. ej. `orderDate` de solo lectura):

```xml
<action-attrs name="subsysSistemaEducativo.Main@LeyEducativa-set-orderDate.readonly-confirmed-action">
  <attribute for="orderDate" name="readonly" expr="true" />
</action-attrs>
```

Atributos `for`/`name`/`expr` → `references/actions.md` §"Attrs Action".

### `<action-record>`

Asigna un valor a un campo (atributos `name`/`expr` del `field` → `references/actions.md` §"Record Action").

```xml
<action-record name="subsysFirma.Pendiente@TareaFirma-set-pasoActual-paso1Inicio-action" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <field name="pasoActual" expr="paso1Inicio" />
</action-record>
```

```xml
<action-record name="subsysSistemaEducativo.Main@Ciclo.Curso-set-ciclo-parent-action" model="com.educaflow.subsystem.sistemaeducativo.db.Curso">
    <field name="ciclo" expr="eval: __parent__"/>
</action-record>

```
- `expr="eval: __parent__"` asigna el registro padre en una vista anidada.

```xml
<action-record name="subsysFirmas.Pendiente@TareaFirma-set-situacionFirma-action" model="com.educaflow.subsystem.firmas.db.TareaFirma">
    <field name="situacionFirma" expr="call:com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController:getSituacionFirma()"/>
</action-record>
```

- `expr="call:{FQCN}:{metodo}(args)"` llama a un método **type3** del controlador (`[[k-sistemas]]`, `controladores.md` §"Estructura del controlador") y asigna al campo lo que devuelve.
  - El método **MUST** llevar `@CallMethod`.
  - Los **paréntesis son obligatorios** aunque no haya argumentos: sin ellos Axelor busca la firma `(ActionRequest, ActionResponse)`.
  - Los argumentos se resuelven contra el **contexto del formulario** (`id`, el valor de un campo…): `…:calcularAlgo(id)`.
  - Sirve para campos del modelo y para **campos dummy de vista** (no existen en `domains.xml`, solo alimentan `showIf`).
  - Usarlo en vez de un `<action-method>` cuando el servidor solo **calcula un valor para un campo**; si hay que mostrar mensajes, cerrar la ventana o tocar varios campos → `<action-method>` con método type1.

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
- Secuencias de los botones estándar (`btnSave`: [`Local-validateSave-action`] → `remote-validationSave-action` → `save` → `force-back`, **MUST** `force-back` y **MUST NOT** `back`; `btnDelete`: `remote-validationDelete-action` → `delete`; form abierto por código en popup sin grid: `save` → `remote-refreshTab-action` → `close`) → `agent_docs/view-rules.md` `VAR-7.2`.
  Motivo del cierre explícito: sin cambios `save` es no-op y `canBackOnSave` no cierra; `back` pregunta por el *dirty* que aún no está limpio tras `save`.
- Form **modal** de un detalle (`save-modal`/`delete-modal`, sin `remote-validation*`) → `[[forms.md]]` §"Form modal".
- Operaciones custom: si el controlador de `Remote-{Op}-action` tiene `validate{Op}`, el fichero **MUST** declarar `Remote-validate{Op}-action` (mismo contexto) y la validación **MUST** ir **inmediatamente antes** de la operación, sin acciones intercaladas (`VAR-7.4`):

```xml
<action-group name="subsysCorreos.Main@Correo-btnReenviar-action">
    <action name="subsysCorreos.Main@Correo-Remote-validateReenviar-action"/>
    <action name="subsysCorreos.Main@Correo-Remote-reenviar-action"/>
</action-group>
```

### `<action-validate>`

Validaciones locales de todo el formulario, sin campo concreto:

```xml
<action-validate name="subsysVentas.Main@Producto-Local-validateSave-action">
    <error message="Ni el nombre ni el código pueden ser dd" if="name=='dd' || code=='dd'"/>
    <error message="Si el estado está cancelado no es posible que el precio sea mayor que cero" if="state='CANCELADO' && precio>0"/>
</action-validate>
```

Sintaxis completa de `error`/`alert`/`info`/`notify` → `references/actions.md` §"Validate Action".

### `<action-condition>`

Validaciones de un campo concreto, con el error bajo el campo:

```xml
<action-condition name="subsysFirma.Pendiente@TareaFirma-Local-validateMarcarComoRechazada-action">
  <check field="createDate" if="orderDate > createDate" error="Order creation date is in the future."/>
</action-condition>
```

Atributos de `<check>` (`field`/`if`/`error`; sin `if` comprueba que no esté vacío) → `references/actions.md` §"Condition Action".

### Patrón: `Local-validateXXX-action` directo o como `<action-group>`

`<action-validate>` y `<action-condition>` **no se pueden mezclar en el mismo elemento**: el primero solo admite `<error>`/`<alert>`/`<info>`/`<notify>` y el segundo solo `<check>`.
Un nombre como `subsysXxx.Main@MiEntidad-Local-validateSave-action` se materializa según lo que necesite la entidad:

| Tipos de validación que se necesitan         | Forma de `Local-validateSave-action`                                      |
|----------------------------------------------|---------------------------------------------------------------------------|
| Solo errores generales del formulario        | Un único `<action-validate>` con ese nombre                               |
| Solo errores pegados a campos concretos      | Un único `<action-condition>` con ese nombre                              |
| Se necesitan **los dos**                     | Un `<action-group>` con ese nombre que encadena los dos con sub-nombres   |

El `<action-group>` del botón referencia siempre el mismo nombre `Local-validateSave-action`; lo que hay detrás es interno y no cambia el botón.

**Caso 1 — Solo un tipo (un único elemento):**

```xml
<action-condition name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-action">
    <check field="name" if="name == null" error="El nombre es obligatorio"/>
    <check field="code" if="code == null" error="El código es obligatorio"/>
</action-condition>
```

**Caso 2 — Hace falta combinar `<action-validate>` con `<action-condition>`:**

```xml
<action-group name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-action">
    <action name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-requiredFields-action"/>
    <action name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-codeFormat-action"/>
</action-group>

<action-condition name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-requiredFields-action">
    <check field="name" if="name == null" error="El nombre es obligatorio"/>
    <check field="code" if="code == null" error="El código es obligatorio"/>
</action-condition>

<action-validate name="subsysSistemaEducativo.Main@LeyEducativa-Local-validateSave-codeFormat-action">
    <error message="El código no puede empezar por número" if="code != null &amp;&amp; code ==~ /^[0-9].*/"/>
    <alert message="El código contiene caracteres especiales. ¿Continuar?" if="code != null &amp;&amp; code ==~ /.*[^a-zA-Z0-9].*/"/>
</action-validate>
```

Sub-nombres del Caso 2: `Local-{validacion}-{subPropósito}-action`, donde `{subPropósito}` describe **qué se valida**, no el tipo XML.
- ✅ `Local-validateSave-requiredFields-action`, `Local-validateSave-dateRange-action`
- ❌ `Local-validateSave-condition-action`, `Local-validateSave-validate-action`

### `<action-script>`

Existe en Axelor (script `js`/`groovy` en lugar de un controlador; sintaxis y variables `$request`/`$response`/`$em` → `references/actions.md` §"Script Action").
En este proyecto **no se usa**: controlador Java + servicio (→ `k-sistemas/controladores.md`).

## Convenciones de nombres para las acciones

```
{marcadorMódulo}.{Variante}@{Entidad}[.{Entidad}]*-[{evento}|Local-{nombreValidacion}|Remote-{nombreFuncionJava}|set-{asignacion}]-action
```


| Parte                            | Descripción                                                                     | Ejemplo                                         |
|----------------------------------|---------------------------------------------------------------------------------|-------------------------------------------------|
| `{marcadorMódulo}`                      | `subsys{Subsistema}` para subsistemas, `sys{Sistema}` para sistemas             | `subsysSistemaEducativo`, `subsysFirma`         |
| `{Entidad}`                      | Nombre exacto de la clase Java                                                  | `LeyEducativa`, `TareaFirma`                    |
| `{Variante}@`                       | Variante: para qué sirve el bloque                                             | `Main@…`, `Pendiente@…`, `Firmado@…`               |
| `{evento}`                       | Sin marcador: evento o botón para `action-group` (`on{Evento}` o `btn{Nombre}`)  | `onLoad`, `btnSave`                             |
| `Local-{nombreValidacion}`       | Validación cliente: `action-validate`, `action-condition` o `action-group`      | `Local-validateSave`                            |
| `Remote-{nombreFuncionJava}`     | Llamada a función Java en el servidor (`action-method` o `action-script`)       | `Remote-marcarComoFirmada`                      |
| `set-{campo}-{valor}`            | Asigna un valor a un campo (`<action-record>`)                                  | `set-centro-null`                               |
| `set-{campo}.{atributo}-{valor}` | Modifica un atributo de un campo (`<action-attrs>`)                             | `set-apellidos.readonly-true`                   |
| `-action`                        | Terminación fija siempre al final                                               |                                                 |

- Ejemplos: `subsysSistemaEducativo.Main@LeyEducativa-action`, `…-btnSave-action`, `…-onNew-action`, `…-Local-validateSave-action`, `subsysFirma.Pendiente@TareaFirma-Remote-marcarComoFirmada-action`, `…-set-nombre.readonly-true-action` (`VAR-2.2`).
- Obligatorio seguir la convención → `SKILL.md` §"Nombre de las vistas y acciones".
- Excepción: las acciones **globales** (`remote-validationSave-action`, `remote-validationDelete-action`, `remote-refreshTab-action`) no pertenecen a ninguna entidad: se definen una vez en `DefaultModelController.xml` y se referencian tal cual.


## Eventos habituales donde se usan

- Eventos de vista: `onNew`, `onLoad`, `onSave`, `onChange`, `onSelect`, `onClick`.
- Estos eventos referencian **obligatoriamente** un `<action-group>`, nunca acciones individuales; si un evento necesita una sola acción, se crea un `<action-group>` con esa única acción y se referencia.
- Única excepción: una acción remota de AutoFirma antes del grupo → `serial:accion-remota-autofirma,accion-de-grupo` (firmar con AutoFirma es externo a las acciones de Axelor).

## Acciones predefinidas del framework de Axelor
Se usan sin definirlas:
- `save`: guarda el registro actual.
- `validate`: ejecuta las validaciones definidas en el formulario.
- `close`: cierra la vista actual.
- `back`: navega atrás; si el form está *dirty* pregunta antes. Es el cierre del `btnCancel` del form **principal**.
- `force-back`: navega atrás sin preguntar. Es el cierre del `btnSave` del form **principal**, tras `save`.
- Ni `back` ni `force-back` se usan en el form **modal** de un `<panel-related>`: ahí el cierre es `save-modal` (Guardar) o `close` (Cancelar) (`VAR-7.2`).
- `delete`: elimina el registro actual sin modal de confirmación.
- `delete-modal`: en el form modal de un `<panel-related>`, pide confirmación y quita el registro de la colección en memoria del form padre (solo cliente; el borrado en BD llega al guardar el maestro).
- `save-modal`: en el form modal de un `<panel-related>`, confirma el registro en la colección en memoria del form padre y cierra el modal (solo cliente).
- `new`: crea un nuevo registro.

`save`/`delete` (form principal) y `save-modal`/`delete-modal` (form modal de `<panel-related>`) son las únicas formas correctas de persistir y borrar desde el cliente, y funcionan distinto:

- `save`/`delete` disparan el endpoint REST automático `/ws/rest/<FQN>` del modelo del form, que entra al `ModelService` de esa entidad aplicando `validate` y `AllowProperties`.
- `save-modal`/`delete-modal` no llaman al servidor.
  La persistencia de los detalles ocurre cuando el `save` del form raíz envía el árbol completo al endpoint REST **del maestro**: `ModelService` del maestro (los `insert`/`update` y `fireActionRule_*` del detalle no se invocan; los `validate*` del detalle **SÍ**, `ModelServiceValidationWalker` los ejecuta recursivamente), cascada JPA y `AllowProperties` del maestro.

**MUST NOT** sustituirlas por un `<action-method>` (`Remote-…-action`) propio para guardar o borrar (`VAR-2.5`/`VAR-7.3`, `[[controladores.md]]` de `k-sistemas`).


## Orden de las acciones en el código:

Orden obligatorio dentro de cada bloque (`VAR-3.3`/`VAR-3.6`; el `<menuitem>` no va aquí: vive en `menus.xml`, ver `menus.md`):

1. `<action-view>`
2. `<grid>`
3. `<form>`
4. `<action-group>` (botones y eventos como `onNew`)
5. `<action-validate>` y `<action-condition>`
6. `<action-record>` y `<action-attrs>`
7. `<action-method>` y `<action-script>`

### Marcadores para separar cada sección de acciones
Es **obligatorio** delimitar cada sección con su Processing Instruction, no con comentarios (`VAR-3.4`); las cuatro PI de sección aparecen en todo bloque, en orden `sv-primary-actions` → `sv-validations` → `sv-rules` → `sv-remotes`, aunque alguna quede vacía (`VAR-3.1`) → `SKILL.md` §"Marcadores de bloque y sección (Processing Instructions)".

- ✅ `<?sv-primary-actions?>`
- ❌ `<!-- *************** Ciclo : Acciones de las tareas principales *************** -->`

## Referencia
Para detalle completo de atributos, sintaxis y ejemplos avanzados:

- `references/actions.md`

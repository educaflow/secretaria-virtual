# Validaciones (`VAL-`)

Una validación (`VAL-`) es una comprobación bloqueante anclada a **una acción** de la entidad: si falla, la operación se cancela.
Si debe cumplirse en **toda** operación → [`restricciones.md`](restricciones.md).

## Índice

1. Principio fundamental: el servidor es la fuente de verdad
2. Capa servidor — `validate*`
3. Capa cliente (opcional — salvo en el form modal de un detalle)
4. Flujo completo: el patrón `action-group` Local → Remote → save
5. La validación remota: acciones globales de `DefaultModelController`
6. Guías para redactar el mensaje

---

## 1. Principio fundamental: el servidor es la fuente de verdad

Toda `VAL-` se garantiza **siempre** en el servidor (`validate*`): si una validación solo está en cliente, no existe, la siguiente llamada por API la salta.

| Capa | Dónde vive | Para qué sirve | Obligatoria |
|---|---|---|---|
| **Servidor** | `validateInsert/Update/Remove` del `*ServiceImpl` | Cruzadas entre campos, lookups en BD, dígitos de control, transiciones de estado, reglas con consulta. | **Sí** |
| **Cliente** | XML de vista (atributos, `<action-condition>`, `<action-validate>`) | Solo UX: mostrar el error sin esperar al roundtrip. No sustituye al servidor. | No, salvo en el form modal de un detalle (§3) |

**Validación o assert de la aplicación.**
Pregúntate: «¿puede el usuario que está en la pantalla corregir esto con lo que tiene delante?».
- **Sí** → validación (`validate*`, `BusinessMessages`, mensaje i18n).
- **No** (solo pasa si algo está mal programado o mal configurado; incluye los datos que fija el servidor: que falten es un assert) → **assert de la aplicación**: una `RuntimeException` (`IllegalStateException`…) dentro del código que lo necesita, con un mensaje para quien depura, sin regla ni i18n.
- **MUST NOT** convertir un assert en validación «para que se vea como validación».

- ✅ CORRECTO: el alumno elige una fecha de fin anterior a la de inicio → `VAL-` con mensaje (la corrige en el formulario).
- ❌ INCORRECTO: «el centro no tiene curso académico» como regla del validador con mensaje al alumno (no puede hacer nada: es un dato que fija el servidor, va como `IllegalStateException`).

---

## 2. Capa servidor — `validate*`

Tres métodos en el `*ServiceImpl`, uno por operación:

```java
Optional<BusinessMessages> validateInsert(T entity);
Optional<BusinessMessages> validateUpdate(T entity, T original);
Optional<BusinessMessages> validateRemove(T entity);
```

- Devuelven `Optional<BusinessMessages>` y **nunca lanzan excepciones**.
- Decide si hay errores con `BusinessMessages.isValid()` (semántico), no `isEmpty()`; retorno canónico:
  ```java
  return messages.isValid() ? Optional.empty() : Optional.of(messages);
  ```
  Estructura del servicio y `BusinessMessages` → `k-sistemas/servicios.md` §"Estructura de la implementación".
- **Salvaguarda de `DefaultModelService`**: el padre de todos los `*ServiceImpl` llama a `validateInsert/Update/Remove` antes de cada `insert/update/remove` (`.ifPresent(BusinessMessages::throwIfInvalid)` y después `repository.save/remove`); si hay mensajes, `throwIfInvalid` lanza `ValidationException` y la operación se aborta → `k-sistemas/servicios.md` §"Patrón validate + throw".
- La salvaguarda solo existe mientras **no** sobrescribas `insert/update/remove`; si los sobrescribes, pon tú `validateXxx(...).ifPresent(BusinessMessages::throwIfInvalid)` como primera línea → `k-sistemas/servicios.md` §"Persistir: siempre `repository`, nunca `super.*`".
- Una `VAL-` con `actor:` en la spec (la operación requiere un rol) también se comprueba en `validate*`, consultando el usuario/rol actual: ocultar el botón en la vista es solo UX, no autorización.
- **Maestro-detalle**: los `validate*` de un **detalle** de composición también los ejecuta la plataforma al guardar el **maestro** (`ModelServiceValidationWalker`, de `com.axelor.db.modelservice` en la versión propia de AOP, invocado desde `Resource.save`/`remove`, recorre los detalles recursivamente); se escriben una vez, en el servicio del detalle.
  Si un `validate*` del detalle depende de campos que fija el maestro al guardarse, protégelo con `if (padre.getId() == null) return Optional.empty();`.

---

## 3. Capa cliente (opcional — salvo en el form modal de un detalle)

**Cuándo duplicar en cliente local:**

| Tipo de validación                              | Servidor (obligatorio) | Duplicar en cliente local |
|-------------------------------------------------|------------------------|---------------------------|
| Campo obligatorio o de formato no declarado en el dominio (sin BD) | Sí                     | Recomendado               |
| Comparación entre campos del mismo registro     | Sí                     | Recomendado               |
| Unicidad / integridad referencial (requiere BD) | Sí                     | No es posible             |
| Reglas de negocio con consulta a BD             | Sí                     | No es posible             |

**Excepción — form modal de un detalle (maestro-detalle): la capa cliente deja de ser opcional.**
- `save-modal`/`delete-modal` no llaman al servidor y **MUST NOT** usarse `remote-validation*` en el modal: el maestro puede no existir en BD y el `validate*` del detalle fallaría espuriamente; la validación de servidor del detalle llega al guardar el maestro (§2).
- Por tanto el `Local-validate*` del modal **MUST** duplicar **todas** las validaciones del detalle evaluables en cliente: es la única forma de avisar al usuario antes de cerrar el modal. Ver `k-vistas/forms.md` §"Form modal".

**Cómo elegir el patrón:**

Lo declarable va en atributos del campo (`required`, `requiredIf`, `readonlyIf`, `showIf`), solo lo que el dominio no declara ya (→ `restricciones.md` §1); para el resto:

| Necesidad | Patrón |
|---|---|
| Error pegado a un campo concreto | `<action-condition>` + `<check>` (P1–P6) |
| Select o enum numérico obligatorio | `if="campo == null \|\| campo == 0"` (P1) |
| Obligatorio con el título y el mensaje del propio campo | `<check field="campo"/>` sin `if` ni `error` (P6) |
| Regla cruzada entre dos campos (ambos o ninguno) | un `<check>` por campo, cada uno con su `field`, para que el mensaje salga en el que falta (P3) |
| El error es de "todo el formulario" | `<action-validate>` + `<error>` (P7–P11) |
| Confirmación del usuario, puede cancelar | `<action-validate>` + `<alert>` (P12–P14) |
| Solo informar y seguir | `<action-validate>` + `<info>`, desde el evento que lo muestra (p.ej. `onLoad`) (P15) |
| Notificación discreta en esquina | `<action-validate>` + `<notify>` (P16) |
| Tras el error hay que limpiar el campo | añadir `action=` al `<error>` (P17) |
| Varios campos obligatorios a la vez | varios `<check>` en `<action-condition>` (P6) |
| Una regla con varias condiciones independientes | varios `<error>` en `<action-validate>` (P7) |
| Comparar con padre en `panel-related` | `__parent__.campo` (P4) |
| Comparar con la fecha del servidor | `__config__.date` (P5) |
| Usar el grupo del usuario actual | `__user__.group` (P11) |
| Interpolar valores del registro en el mensaje | `${campo}` (P14) |

→ Catálogo de los patrones con XML adaptable: [`examples/ejemplos-validaciones.md`](examples/ejemplos-validaciones.md). Sintaxis de `<action-condition>`/`<action-validate>` → `k-vistas/actions.md`.

**Combinar varios patrones a la vez** — errores pegados a campos (P1–P6) y errores generales del formulario (P7–P11) no caben en el mismo elemento (gramáticas distintas): `Local-validateSave-action` pasa a ser un `<action-group>` que encadena un `<action-condition>` y un `<action-validate>`:

```xml
<action-group name="subsysXxx.Main@MiEntidad-Local-validateSave-action">
    <action name="subsysXxx.Main@MiEntidad-Local-validateSave-requiredFields-action"/>
    <action name="subsysXxx.Main@MiEntidad-Local-validateSave-dateRange-action"/>
</action-group>
```

Detalle → `k-vistas/validacion-local.md`.

**Nombre de la acción local de validación que encadena `btnSave`/`btn<Operacion>` (§4):** `Local-validateSave-action` en guardar y `Local-validate<Operacion>-action` en una operación custom.

- ✅ CORRECTO: `subsysXxx.Main@MiEntidad-Local-validateAprobar-action`.
- ❌ INCORRECTO: `subsysXxx.Main@MiEntidad-Local-aprobarValidate-action` (el verbo `validate` va delante de la operación).

---

## 4. Flujo completo: el patrón `action-group` Local → Remote → save

El botón Guardar del form principal dispara un `<action-group>` con este orden fijo:

```xml
<!-- form PRINCIPAL. En el form modal de un detalle el grupo es [Local-…] → save-modal (§3). -->
<action-group name="subsysXxx.Main@MiEntidad-btnSave-action">
    <action name="subsysXxx.Main@MiEntidad-Local-validateSave-action"/>
    <action name="remote-validationSave-action"/>
    <action name="save"/>
    <action name="force-back"/>
</action-group>
```

- El paso 2 (`remote-validationSave-action`, §5) **siempre está presente en el form principal**; la única decisión opcional es el paso 1 (duplicar en cliente local, §3).
  En el form **modal** de un detalle el paso 2 **no existe** y el paso 1 es obligatorio y lo más completo posible (§3).
- El cierre tras `save` **MUST** ser `force-back`, nunca `back`.
  Excepciones (coherentes con `VAR-7.2`; en ambas el editor popup no tiene vista a la que volver y `force-back` no cierra):
    - **maestro en popup** (su `<action-view>` declara `<view-param name="popup" value="true"/>`): [`Local-…`] → `remote-validationSave-action` → `save-modal`, **sin** `save`/`back`/`force-back`;
    - **maestro abierto por código** (ningún `<action-view>` lo abre; lo abre un controlador en popup): [`Local-…`] → `remote-validationSave-action` → `save` → `remote-refreshTab-action` → `close` (`refresh-tab` refresca el listado de debajo).
  Detalle → `agent_docs/view-rules.md` `VAR-7.2` y su glosario.

- ❌ INCORRECTO: `save` → `back` (saca «Current changes will be lost» sobre un registro ya guardado).

Botón Borrar, con la acción global `remote-validationDelete-action`:

```xml
<action-group name="subsysXxx.Main@MiEntidad-btnDelete-action">
    <action name="remote-validationDelete-action"/>
    <action name="delete"/>
</action-group>
```

Solo las operaciones custom (`btnAprobar`, `btnRechazar`…) llevan acciones remotas **por entidad**, porque el método del servicio no es `save`/`delete` genérico:

```xml
<action-group name="subsysXxx.Main@MiEntidad-btnAprobar-action">
    <action name="subsysXxx.Main@MiEntidad-Local-validateAprobar-action"/>
    <action name="subsysXxx.Main@MiEntidad-Remote-validateAprobar-action"/>
    <action name="subsysXxx.Main@MiEntidad-Remote-aprobar-action"/>
</action-group>
```

---

## 5. La validación remota: acciones globales de `DefaultModelController`

La validación remota de `save`/`delete` **no se crea por entidad**: son dos acciones **globales**, definidas una única vez en `src/main/java/com/educaflow/base/infrastructure/controller/DefaultModelController.xml`, válidas para cualquier formulario:

| Acción global | Qué invoca | Se usa antes de |
|---|---|---|
| `remote-validationSave-action` | `validateInsert` (registro sin `id`) o `validateUpdate` (con `id`) | `save` (o `save-modal` en el maestro en popup) |
| `remote-validationDelete-action` | `validateRemove` | `delete` (form principal) |

- Son globales: **MUST NOT** llevar atributo `model` (`DefaultModelController` resuelve la entidad por el `_model` del contexto y llama a su `validate*` con el `allowProperties*` de la operación, sin persistir).
- **MUST NOT** usarse en el form modal de un detalle (§3).
- **MUST NOT** crear métodos `validateSave`/`validateDelete` en el controlador de una entidad ni `<action-method>` de validación por vista para `save`/`delete`: las dos acciones globales los sustituyen.
- Las **operaciones custom** (`aprobar`, `rechazar`…) sí llevan su `@CallMethod` en el controlador propio (`Remote-validate<Operacion>-action` + `Remote-<operacion>-action`) → `k-sistemas/controladores.md`.

- ❌ INCORRECTO: `<action-method name="subsysXxx.Main@MiEntidad-Remote-validateSave-action">` que llama a `MiEntidadController.validateSave` (patrón sustituido por la acción global; duplica `DefaultModelController`).

---

## 6. Guías para redactar el mensaje

El `mensaje` de cada `VAL-` lo fija la spec; al materializarlo:

- Incluye el valor recibido y, si es posible, los válidos.
- Empieza por el campo y el valor, no por "Error:", en lenguaje del usuario, no técnico.
- Di cómo debe ser, no cómo no debe ser.

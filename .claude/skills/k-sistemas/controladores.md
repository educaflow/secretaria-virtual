# Guia para desarrollar Controladores en Axelor

Un controlador expone métodos públicos `@CallMethod` (`com.axelor.meta.CallMethod`) que las vistas llaman con `<action-method>`; recibe `ActionRequest`/`ActionResponse`, llama a los servicios y muestra en la vista los errores de negocio.
Aplica igual a sistemas y subsistemas.

**El controlador no ejecuta lógica de negocio (validaciones, cálculos, persistencia…): toda va en los servicios.**

Referencias: [ActionRequest](references/ActionRequest.md), [ActionResponse](references/ActionResponse.md), [ActionMethod](references/action-method.md) (llamar al controlador desde las vistas), [Controller](references/controller.md).

## Regla fundamental: un controlador por entidad

**Cada entidad tiene exactamente su propio controlador**, `<NombreEntidad>Controller` (p.ej. `CertificadoDigitalController`), que solo contiene métodos para esa única entidad.

- ❌ INCORRECTO: `CorreoController` con un `@CallMethod descargarAdjunto` que construye `new ActionRequestHelper<>(actionRequest, AdjuntoCorreo.class)` (método de otra entidad: va en `AdjuntoCorreoController`).

## Regla fundamental: NO exponer insert/update/remove desde el controlador

- **MUST NOT** crear `@CallMethod` para `insert`, `update` o `remove`: ya los expone `/ws/rest/<FQN>` (con `validate*` y `allowProperties*`) y uno propio sería un segundo camino divergente.
- **MUST NOT** crear `@CallMethod` de validación `validateSave`/`validateDelete` (ni disfrazado como `validarAntesDeGuardar`/`validarAntesDeBorrar`): son las acciones globales `remote-validationSave-action`/`remote-validationDelete-action` de `DefaultModelController` (ver `k-validaciones/validaciones.md` §5).
- **MUST NOT** llamar manualmente a `validateInsert/Update/Remove` del servicio antes de `insert/update/remove`: lo hace Axelor automáticamente.
- El controlador propio **solo** expone `@CallMethod` para acciones de negocio **propias del subsistema** (con `validateXxx`/`allowPropertiesXxx` en la interfaz del servicio).
- Desde las vistas, guardar y borrar se hacen siempre con las acciones predefinidas de Axelor: `save`/`delete` en el form principal y `save-modal`/`delete-modal` en el form modal de un `<panel-related>`; **MUST NOT** sustituirlas por un `<action-method>` (`Remote-…-action`) a un controlador propio.
  Qué corre y qué no con `save-modal` → `k-vistas/actions.md` §"Acciones predefinidas del framework de Axelor".

## Anti-patrones prohibidos en el controlador

Cada uno se arregla moviendo la lógica a su sitio.

### MUST NOT — comprobaciones de autorización por rol en el controlador

```java
// ❌ MAL
@CallMethod
public void btnReenviar(ActionRequest actionRequest, ActionResponse actionResponse) {
    if (!isUsuarioAdministrador(SecurityUtil.getUser())) {
        actionResponse.setError(I18n.get("Solo el Administrador puede reenviar correos."));
        return;
    }
    // ...
    correoService.reenviar(correo);
}
```

Motivo: `/ws/rest/<FQN>` y cualquier otra entrada al servicio se la saltan.
En su lugar: dentro del método del servicio (`reenviar`, `validateInsert`…) con `SecurityUtil.getUser()` (→ `[[k-secure-coding]]` §4).

### MUST NOT — enforcement de inmutabilidad de campos `servidor` con `if` en el controlador

```java
// ❌ MAL
Correo correo = actionRequestHelper.getModel(correoService.allowPropertiesInsert());
if (correo.getHistorialEstadoExpediente() != null) {
    actionResponse.setError(I18n.get("La referencia al historial no puede asignarse desde la UI."));
    return;
}
```

Motivo: no se aplica cuando el cliente entra por `/ws/rest/<FQN>`.
En su lugar → `[[k-secure-coding]]` §3 (campo fuera de `allowPropertiesInsert/Update` y asignación incondicional en `*ServiceImpl.insert/update`).

### MUST NOT — lógica de negocio, I/O o acceso a BD en el controlador

```java
// ❌ MAL
@CallMethod
public void descargarAdjunto(ActionRequest actionRequest, ActionResponse actionResponse) {
    Long id = actionRequestHelper.getId();
    AdjuntoCorreo adjunto = JpaRepository.of(AdjuntoCorreo.class).find(id);
    String nombre = adjunto.getNombreFichero() != null ? adjunto.getNombreFichero() : "adjunto.bin";
    Path tmp = Files.createTempFile("correo-adjunto-", "-" + sanitizeFileName(nombre));
    Files.write(tmp, adjunto.getContenidoFichero());
    actionResponse.setExportFile(tmp.toString(), nombre);
}
```

Motivo: `JpaRepository.of(X.class).find(id)` en el controlador se salta el servicio y su autorización.
En su lugar: método en el servicio (p.ej. `AdjuntoCorreoService.prepararDescarga(Long id) → DescargaAdjunto(rutaFichero, nombre)`); el controlador solo monta la respuesta (`setExportFile`, `setValue`, `setSignal`…).

### MUST NOT — helpers privados que duplican utilidades de `base.util`

```java
// ❌ MAL
private String sanitizeFileName(String name) { return name.replaceAll("[^A-Za-z0-9._-]", "_"); }
private LocalDate toLocalDate(Object value) { /* parsing inline */ }
```

Motivo: diverge de la versión canónica y suele ser menos segura.
En su lugar: las de `src/main/java/com/educaflow/base/util/CLAUDE.md` §"Clases disponibles" (`TextUtil.sanitizeFileName`, `Convert.objectToLong`/`coerceToInt`, `JsonUtil`, `CryptoUtil`, `MetaFileUtil`…).

### MUST NOT — obtener servicios con `Beans.get(...)` cuando hay inyección

```java
// ❌ MAL
RegistroService registroService = com.axelor.inject.Beans.get(RegistroService.class);
```

Motivo: oculta dependencias y dificulta los tests.
En su lugar: `ModelService` → §"Obtener el servicio con ModelServiceFactory"; otra clase → `@Inject` en el campo (→ `servicios.md` §"Obtener otro servicio desde un servicio").

### MUST NOT — acceder a `actionRequest.getData().get("context")` con casts

```java
// ❌ MAL
Map<String, Object> context = (Map<String, Object>) actionRequest.getData().get("context");
if (context == null) return;
Object dniObj = context.get("dniDestinatario");
```

Motivo: cast frágil habiendo API tipada.
En su lugar: `ActionRequestHelper` (`getModel(allowProperties)`, `getOriginalModel()`, `getId()`, accesores tipados).

### MUST NOT — usar `actionResponse.setError(String)` para errores de negocio

```java
// ❌ MAL
actionResponse.setError(I18n.get("La fecha final no puede ser anterior a la fecha inicial."));
```

Motivo: se salta `BusinessMessages`/`BusinessException` y el contrato del servicio.
En su lugar: lo que devuelve el servicio (→ `servicios.md` §"Patrón validate + throw") se entrega con `actionResponseHelper.doResponseBusinessMessagesAsError(...)` o `doResponseBusinessMessages(...)`; `actionResponse.setError` solo para errores **técnicos** no recuperables.
Tampoco se valida inline con `throw new BusinessException` ni `actionResponse.addError(...)`.

### MUST NOT — capturar `BusinessException` del servicio en el controlador para extraer los mensajes

```java
// ❌ MAL
try {
    correoService.reenviar(correo);
} catch (BusinessException e) {
    actionResponseHelper.doResponseBusinessMessagesAsError(e.getBusinessMessages());
    return;
}
```

Motivo: es síntoma de que falta el `validateXxx` previo.
En su lugar: exponer `validateReenviar(...)` en el servicio y llamarlo antes de `reenviar(...)` (→ `servicios.md` §"Patrón validate + throw").

## Lista de tareas al desarrollar un controlador

1. Crear la clase Java del controlador con nombre `<NombreEntidad>Controller`.
2. Crear los métodos, eligiendo su tipo (§"Estructura del controlador") y los servicios a los que llaman.
3. Enlazarlos con `<action-method>` desde las vistas.
4. Crear casos de prueba de éxito y de error.

## Estructura del controlador

Existen 3 tipos de métodos en un controlador:

```java
public class HelloController {
  @CallMethod 
  public void type1(ActionRequest actionRequest, ActionResponse actionResponse) {
    Contact contact = actionRequest.getContext().asType(Contact.class);
    actionResponse.setFlash("Hello " + contact.getName()); 
  }

  @CallMethod 
  public Response type2(String email) { 
    Response response = new ActionResponse();
    response.addError("email", "Email required");
    return response;
  }

  @CallMethod
  public int type3(int a, int b) { 
    return a+b;
  } 
  
}
```
- **type1**: `ActionRequest` y `ActionResponse`; el más común: contexto del formulario o respuesta compleja (cerrar, mensajes, actualizar campos…).
- **type2**: parámetros Java → `Response`: sin contexto, con mensajes en la vista.
- **type3**: parámetros Java → valor concreto (`String`, `boolean`…) para actualizar un campo sin recargar la entidad.

> **REGLA DE NAMING — parámetros de los métodos type1:**
> Se nombran **siempre** `actionRequest` y `actionResponse`; prohibido `req`/`resp`/`request`/`response`.
> Razón: `request`/`response` colisionan con los nombres de HTTP/Servlet.
> Aplica también a las firmas de los diseños (`/sdd-designer`) y a los ejemplos de cualquier skill.

## Obtener el servicio con ModelServiceFactory

Un `ModelService` no se inyecta (→ `servicios.md` §"Obtener otro servicio desde un servicio"); se inyecta solo `ModelServiceFactory`:

```java
@Inject
private ModelServiceFactory modelServiceFactory;
```

Dentro de cada método se resuelve justo antes de usarlo, con cast:

```java
final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);
```

**NUNCA** crear un `Repository` explícito para pasárselo a `resolve`: `DefaultModelService` ya recibe el suyo por inyección.

```java
// MAL — no crear el Repository explícitamente
final Repository repository = JpaRepository.of(MiEntidad.class);
final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class, repository);
```

## ActionRequestHelper y ActionResponseHelper

**Imports correctos:**
```java
import com.educaflow.base.infrastructure.axelorhelper.ActionRequestHelper;
import com.educaflow.base.infrastructure.axelorhelper.ActionResponseHelper;
```

```java
package com.educaflow.{layer}.{nombre}.controller;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.CallMethod;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.educaflow.base.infrastructure.axelorhelper.ActionRequestHelper;
import com.educaflow.base.infrastructure.axelorhelper.ActionResponseHelper;
import com.axelor.db.modelservice.BusinessMessages;
import com.educaflow.base.util.AllowProperties;
import com.educaflow.subsystem.SUBSYSTEM.db.MiEntidad;
import com.educaflow.subsystem.SUBSYSTEM.service.MiEntidadService;
import com.google.inject.Inject;
import com.google.inject.persist.Transactional;

import java.util.Map;
import java.util.Optional;

public class MiEntidadController {

    @Inject
    private ModelServiceFactory modelServiceFactory;

    @CallMethod
    @Transactional
    public void hacerAlgoEspecial(ActionRequest actionRequest, ActionResponse actionResponse) {
        final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);

        ActionRequestHelper<MiEntidad> actionRequestHelper = new ActionRequestHelper(actionRequest, MiEntidad.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        MiEntidad entidadOriginal = actionRequestHelper.getOriginalModel();
        MiEntidad entidad = actionRequestHelper.getModel(miEntidadService.allowPropertiesHacerAlgoEspecial());

        miEntidadService.hacerAlgoEspecial(entidad, entidadOriginal);

        actionResponse.setSignal("force-back", null);
    }

    /**************************************************************************************/
    /****************************** Acciones de Validaciones ******************************/
    /**************************************************************************************/

    @CallMethod
    public void validateHacerAlgoEspecial(ActionRequest actionRequest, ActionResponse actionResponse) {
        final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);

        ActionRequestHelper<MiEntidad> actionRequestHelper = new ActionRequestHelper(actionRequest, MiEntidad.class);
        ActionResponseHelper actionResponseHelper = new ActionResponseHelper(actionResponse);

        MiEntidad entidad = actionRequestHelper.getModel(miEntidadService.allowPropertiesHacerAlgoEspecial());

        Optional<BusinessMessages> validationResult = miEntidadService.validateHacerAlgoEspecial(entidad);
        if (validationResult.isPresent()) {
            actionResponseHelper.doResponseBusinessMessagesAsError(validationResult.get());
        }
    }

    /******************************************************************************/
    /****************************** Métodos privados ******************************/
    /******************************************************************************/

}
```

> **REGLA DE NAMING — método de validación de una operación custom:**
> El `@CallMethod` que valida `<operacion>` **MUST** llamarse `validate<Operacion>` (como el del servicio en el que delega), porque la acción de la vista es `…-Remote-{nombreFuncionJava}-action` (→ `k-vistas/actions.md` §"Convenciones de nombres para las acciones"), es decir `…-Remote-validate<Operacion>-action`.
> Esa acción va **antes** de la que llama a `<operacion>` (→ `k-validaciones/validaciones.md` §4-§5).
>
> - ✅ CORRECTO: acción `subsysCorreos.Main@Correo-Remote-validateReenviar-action` → `CorreoController.validateReenviar` → delega en `CorreoService.validateReenviar`.
> - ❌ INCORRECTO: acción `…-Remote-validateReenviar-action` → `CorreoController.validarAntesDeReenviar` (el nombre del método no coincide con el `{nombreFuncionJava}` embebido en el nombre de la acción).

### Orden de los métodos

> Lo verifican los tests de `ordenmetodos` → `servicios.md` §"Orden de los métodos en la `*Impl`".

El controlador **MUST** ordenar sus métodos en estos tres bloques, en este orden:

1. **Acciones** (sin header) — los `@CallMethod` que ejecutan una operación o devuelven datos a la vista.
2. **Acciones de Validaciones** (con header) — los `@CallMethod` `validate<Operacion>`.
3. **Métodos privados** (con header) — los helpers `private` del controlador.

Reglas:

- Bloque 1: **en el orden de los métodos del servicio a los que llaman** (el de la interfaz `*Service`).
- Bloque 2: cada `validate<Operacion>` en el orden de su `<operacion>`.
- Headers de tres líneas de igual longitud → `servicios.md` §"Estructura de la implementación".
- Los dos headers **siempre**, aunque su bloque esté vacío.

```java
public class MiEntidadController {

    @CallMethod
    public void operacionA(ActionRequest actionRequest, ActionResponse actionResponse) { … }

    @CallMethod
    public void operacionB(ActionRequest actionRequest, ActionResponse actionResponse) { … }

    /**************************************************************************************/
    /****************************** Acciones de Validaciones ******************************/
    /**************************************************************************************/

    @CallMethod
    public void validateOperacionA(ActionRequest actionRequest, ActionResponse actionResponse) { … }

    @CallMethod
    public void validateOperacionB(ActionRequest actionRequest, ActionResponse actionResponse) { … }

    /******************************************************************************/
    /****************************** Métodos privados ******************************/
    /******************************************************************************/

    private static String getAlgoDelRequest(ActionRequestHelper<MiEntidad> actionRequestHelper) { … }
}
```

- ❌ INCORRECTO: cada `validate<Operacion>` justo debajo de su `<operacion>` (mezcla los bloques 1 y 2).
- ❌ INCORRECTO: `operacionB` antes que `operacionA` cuando la interfaz del servicio declara `operacionA` primero (orden distinto al del servicio).
- ❌ INCORRECTO: un helper `private` entre dos `@CallMethod` (va al final, en «Métodos privados»).

### Reglas del controlador

- `@CallMethod` — obligatorio en cada método público que llame una vista.
- `@Transactional` — obligatorio en métodos que escriben en base de datos; los de solo lectura, no.
- `ActionRequestHelper.getOriginalModel()` — estado original de la entidad antes de los cambios del usuario.
- `ActionRequestHelper.getModel(allowProperties)` — entidad con solo los campos permitidos. **Nunca** `getModel()` sin `AllowProperties` (ni con `createAllowAllProperties()`) en métodos que guardan.
- `miEntidadService.allowPropertiesMiAccion()` — fuente canónica de la whitelist de la acción, que vive en el servicio (→ `servicios.md` §"Estructura de la implementación"; elección en `[[k-secure-coding]]` §2-§3). **MUST NOT** construirla inline con `AllowProperties.createAllowProperties(Map.of(...))`: controlador y servicio divergirían.
  El `validate<Operacion>` usa la **misma** whitelist que la operación; si hiciera falta otra (caso raro), un `allowPropertiesXxx()` específico en el servicio.
- `actionResponseHelper.doResponseBusinessMessagesAsError(businessMessages)` — diálogo de error modal.
- `actionResponseHelper.doResponseBusinessMessages(businessMessages)` — mensajes inline en el formulario.
- `actionResponse.setSignal("force-back", null)` — cierra el form y vuelve al grid tras persistir. **MUST** ser `force-back`, **MUST NOT** `back`: tras una operación custom el form sigue *dirty* y `back` pregunta «Current changes will be lost» (mismo criterio que el `btnSave`, → `k-vistas/forms.md`).
  - Excepción `VAR-7.2` (`agent_docs/view-rules.md`, «Maestro abierto por código»): en un form abierto por código en popup sin `grid` cierra `close`, también tras guardar (`save` → `remote-refreshTab-action` → `close`); el popup se abre con `popup="true"` y el listado lo refresca `remote-refreshTab-action` (`refresh-tab`).
- Otras señales (`refresh-tab`…) con `actionResponse.setSignal("{señal}", null)`; `setValue` para campos, `setFlash` para mensajes.
- Errores no esperados se relanzan como `RuntimeException` (Axelor los muestra como error genérico).
- Ningún `@CallMethod` con el cuerpo vacío o totalmente comentado (acción muerta expuesta a la UI).
- Sin imports de `AllowProperties` ni de `java.util.Map` si el controlador ya no los usa; sin rutas legacy de los helpers.

### Retorno de valores

Para devolver un valor a la vista sin recargar la entidad, `actionResponse.setValue("nombreCampo", valor)`:

```java
@CallMethod
public void prepararAlgo(ActionRequest actionRequest, ActionResponse actionResponse) {
    final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);
    ActionRequestHelper<MiEntidad> actionRequestHelper = new ActionRequestHelper(actionRequest, MiEntidad.class);
    MiEntidad entidad = actionRequestHelper.getOriginalModel();

    actionResponse.setValue("campo", miEntidadService.calcularCampo(entidad));
}
```

## Checklist de controladores

Para desarrollar y revisar `*Controller`.

### Estructura básica

- [ ] Nombre `<NombreEntidad>Controller` y solo métodos de esa entidad.
- [ ] Cada método público lleva `@CallMethod`; los que escriben en BD, `@Transactional`.
- [ ] Inyecta `ModelServiceFactory` y resuelve el servicio en cada método, sin construir `Repository` para `resolve`.
- [ ] Imports de `com.educaflow.base.infrastructure.axelorhelper.*` y sin imports sobrantes (`AllowProperties`, `java.util.Map`).

### Orden de los métodos

- [ ] 3 bloques en este orden: (1) acciones (sin header), (2) `Acciones de Validaciones`, (3) `Métodos privados`; los dos headers **siempre**, aunque su bloque esté vacío.
- [ ] Las acciones en el orden de la interfaz `*Service`, y cada `validate<Operacion>` en el orden de su `<operacion>`.
- [ ] Headers de 3 líneas de la **misma longitud** dentro de cada bloque.

### Acciones expuestas y delegación al servicio

- [ ] Sin `@CallMethod` para `insert`/`update`/`remove` ni `validateSave`/`validateDelete`; sin llamadas manuales a `validateInsert/Update/Remove`.
- [ ] Sin lógica de negocio, I/O, `JpaRepository.of(X.class).find(id)` ni queries JPA.
- [ ] Sin validación inline (`throw new BusinessException`, `addError`, `setError(String)` de negocio).
- [ ] El `@CallMethod` de validación de cada operación custom se llama `validate<Operacion>`.
- [ ] Sin autorización por rol ni `if (entidad.getCampoServidor() != null) setError(...)`.
- [ ] Sin `catch (BusinessException)` para extraer mensajes; los errores inesperados se relanzan como `RuntimeException`.
- [ ] Ningún `@CallMethod` vacío o comentado.

### Parámetros, `AllowProperties` y respuesta

- [ ] Parámetros `actionRequest` y `actionResponse` exactamente.
- [ ] `getOriginalModel()` / `getModel(miEntidadService.allowPropertiesMiAccion())`: whitelist del servicio, nunca inline.
- [ ] Errores de negocio con `doResponseBusinessMessagesAsError(...)` o `doResponseBusinessMessages(...)`.
- [ ] Sin casts crudos a `actionRequest.getData().get("context")`.
- [ ] Sin `Beans.get(...)`; sin helpers privados que dupliquen `base.util`.
- [ ] Cierre tras persistir con `force-back` (nunca `back`); `setValue`/`setFlash`/otras señales según la respuesta.
- [ ] Probado con casos de éxito y de error.

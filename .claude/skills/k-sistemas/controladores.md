# Guia para desarrollar Controladores en Axelor

Un controlador es un fichero Java que expone métodos públicos con `@CallMethod` (de `com.axelor.meta.CallMethod`) para ser llamados desde las vistas Axelor desde un `<action-method>` en XML; recibe un `ActionRequest` y un `ActionResponse`, llama a los servicios y maneja cualquier error de negocio lanzado por los servicios para mostrarlo correctamente en la vista.
Los ejemplos son de sistemas, pero todo aplica igual a cualquier subsistema.

**El controlador no ejecuta lógica de negocio, solo es el punto de entrada desde las vistas y el encargado de llamar a los servicios. Toda la lógica de negocio (validaciones, cálculos, persistencia, etc.) debe estar en los servicios.**

Referencias: [ActionRequest](references/ActionRequest.md), [ActionResponse](references/ActionResponse.md), [ActionMethod](references/action-method.md) (llamar al controlador desde las vistas), [Controller](references/controller.md).

## Regla fundamental: un controlador por entidad

**Cada entidad tiene exactamente su propio controlador**, `<NombreEntidad>Controller` (p.ej. `CertificadoDigitalController`), que solo contiene métodos para esa única entidad.

- ❌ INCORRECTO: `CorreoController` con un `@CallMethod descargarAdjunto` que construye `new ActionRequestHelper<>(actionRequest, AdjuntoCorreo.class)` (método de otra entidad: va en `AdjuntoCorreoController`).

## Regla fundamental: NO exponer insert/update/remove desde el controlador

- **MUST NOT** crear `@CallMethod` para `insert`, `update` o `remove`: ya los expone el endpoint REST `/ws/rest/<FQN>`, que entra directamente en `DefaultModelService.insert/update/remove` aplicando `validate*` y `allowProperties*`; un `@CallMethod` propio sería un segundo camino paralelo y divergente.
- **MUST NOT** crear `@CallMethod` de validación `validateSave`/`validateDelete` (ni disfrazado como `validarAntesDeGuardar`/`validarAntesDeBorrar`): son las acciones globales `remote-validationSave-action`/`remote-validationDelete-action` de `DefaultModelController` (ver `k-validaciones/validaciones.md` §5).
- **MUST NOT** llamar manualmente a `validateInsert/Update/Remove` del servicio antes de `insert/update/remove`: lo hace Axelor automáticamente.
- El controlador propio **solo** expone `@CallMethod` para acciones de negocio **propias del subsistema** (las que tienen `validateXxx`/`allowPropertiesXxx` declarados en el interface del servicio).
- Desde las vistas, guardar y borrar se hacen siempre con las acciones predefinidas de Axelor: `save`/`delete` en el form principal y `save-modal`/`delete-modal` en el form modal de un `<panel-related>`; **MUST NOT** sustituirlas por un `<action-method>` (`Remote-…-action`) a un controlador propio.
  Por `save-modal` el detalle lo persiste el `save` del maestro bajo el `ModelService` y la whitelist del maestro: corren los `validate*` del detalle, no sus `insert`/`update` ni `fireActionRule_*` (detalle en `k-vistas/actions.md` §"Acciones predefinidas del framework de Axelor").

## Anti-patrones prohibidos en el controlador

Cada uno es un fallo de arquitectura o de seguridad: se arregla moviendo la lógica al lugar correcto.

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

Motivo: la autorización es lógica de negocio y el endpoint REST automático `/ws/rest/<FQN>` (o cualquier otro entry point al servicio) se la salta.
En su lugar: la comprobación va dentro del método del servicio (`reenviar`, `validateInsert`, etc.) usando `SecurityUtil.getUser()`. Ver `[[k-secure-coding]]` §4.

### MUST NOT — enforcement de inmutabilidad de campos `servidor` con `if` en el controlador

```java
// ❌ MAL
Correo correo = actionRequestHelper.getModel(correoService.allowPropertiesInsert());
if (correo.getHistorialEstadoExpediente() != null) {
    actionResponse.setError(I18n.get("La referencia al historial no puede asignarse desde la UI."));
    return;
}
```

Motivo: un `if` en el controlador no se aplica cuando el cliente entra por `/ws/rest/<FQN>` directamente.
En su lugar: **no** incluir el campo `servidor` en `allowPropertiesInsert()`/`allowPropertiesUpdate()` del servicio, y sobrescribir su valor de forma incondicional dentro de `*ServiceImpl.insert/update`. Ver `[[k-secure-coding]]` §3.

### MUST NOT — lógica de negocio, I/O o acceso a BD en el controlador

```java
// ❌ MAL — el controlador hace I/O, llama a JpaRepository, sanea nombres de fichero…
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

Motivo: cargar la entidad, decidir el nombre y escribir el fichero pertenecen al servicio, y leer entidades con `JpaRepository.of(X.class).find(id)` desde el controlador se salta el servicio y por tanto su autorización.
En su lugar: método en el servicio (p.ej. `AdjuntoCorreoService.prepararDescarga(Long id) → DescargaAdjunto(rutaFichero, nombre)`); el controlador solo invoca al servicio y monta la respuesta (`setExportFile`, `setValue`, `setSignal`, …).

### MUST NOT — helpers privados que duplican utilidades de `base.util`

```java
// ❌ MAL — métodos privados que ya existen en base.util
private String sanitizeFileName(String name) { return name.replaceAll("[^A-Za-z0-9._-]", "_"); }
private LocalDate toLocalDate(Object value) { /* parsing inline */ }
```

Motivo: duplica código, diverge de la versión canónica y suele ser menos seguro (`TextUtil.sanitizeFileName` quita acentos, caracteres peligrosos, reservados de Windows y trunca a 255; el inline no).
En su lugar: las utilidades del `src/main/java/com/educaflow/base/util/CLAUDE.md` §"Clases disponibles" — `TextUtil.sanitizeFileName`, `Convert.objectToLong`/`coerceToInt`, `JsonUtil`, `CryptoUtil`, `MetaFileUtil`, etc.

### MUST NOT — obtener servicios con `Beans.get(...)` cuando hay inyección

```java
// ❌ MAL
RegistroService registroService = com.axelor.inject.Beans.get(RegistroService.class);
```

Motivo: Service Locator oculta dependencias y dificulta los tests.
En su lugar: si el servicio hereda de `ModelService`, `modelServiceFactory.resolve(Entidad.class)` (§"Obtener el servicio con ModelServiceFactory"); si no, `@Inject` en el campo del controlador.

### MUST NOT — acceder a `actionRequest.getData().get("context")` con casts

```java
// ❌ MAL
Map<String, Object> context = (Map<String, Object>) actionRequest.getData().get("context");
if (context == null) return;
Object dniObj = context.get("dniDestinatario");
```

Motivo: cast inseguro y frágil habiendo API tipada.
En su lugar: `ActionRequestHelper` — `getModel(allowProperties)`, `getOriginalModel()`, `getId()`, accesores tipados al contexto.

### MUST NOT — usar `actionResponse.setError(String)` para errores de negocio

```java
// ❌ MAL — mensaje de validación de negocio como string crudo
actionResponse.setError(I18n.get("La fecha final no puede ser anterior a la fecha inicial."));
```

Motivo: se salta `BusinessMessages`/`BusinessException` (localización, agrupación) y el contrato `validateXxx → Optional<BusinessMessages>` del servicio (ver `servicios.md`).
En su lugar: el servicio devuelve `Optional<BusinessMessages>` (o lanza `BusinessException` solo cuando es excepcional); el controlador lo entrega con `actionResponseHelper.doResponseBusinessMessagesAsError(...)` o `doResponseBusinessMessages(...)`. `actionResponse.setError` solo para errores **técnicos** no recuperables.
Lo mismo vale para validar inline con `throw new BusinessException` o `actionResponse.addError(...)` reglas que pertenecen al servicio.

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

Motivo: es síntoma de que falta el `validateXxx` previo; `BusinessException` se reserva para errores realmente excepcionales.
En su lugar: exponer `validateReenviar(...)` en el servicio y llamarlo desde el controlador antes de `reenviar(...)`. Ver `servicios.md` §"Patrón validate + throw".

## Lista de tareas al desarrollar un controlador

1. Crear la clase Java del controlador con nombre `<NombreEntidad>Controller`.
2. Crear los métodos del controlador, eligiendo su tipo (§"Estructura del controlador") y los servicios a los que llaman.
3. Implementar las llamadas al controlador con `<action-method>` desde las vistas Axelor (XML).
4. Crear casos de prueba para el controlador, incluyendo casos de éxito y casos de error.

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
 * **type1**: `ActionRequest` y `ActionResponse`. El más común: para acceder al contexto del formulario o a los datos del cliente, o configurar una respuesta compleja (cerrar el formulario, mostrar mensajes, actualizar campos…).
 * **type2**: parámetros "normales" de Java y retorna un `Response`: sin contexto del formulario, pero con mensajes de error o éxito en la vista.
 * **type3**: parámetros "normales" de Java y retorna un valor concreto (`String`, `boolean`…): para actualizar un campo en la vista sin recargar toda la entidad.

> **REGLA DE NAMING — parámetros de los métodos type1:**
> Cuando un método del controlador recibe `ActionRequest` y/o `ActionResponse`, los parámetros se nombran **siempre** `actionRequest` y `actionResponse` (camelCase, completo, sin abreviar). Prohibido abreviar como `req`/`resp`/`request`/`response`.
> Razón: `request`/`response` colisionan con los nombres genéricos de HTTP/Servlet y el nombre completo casa con `actionRequestHelper`/`actionResponseHelper`.
> Aplica también a las firmas que aparezcan en diseños (`/sdd-designer`) y a los ejemplos de cualquier skill.

## Obtener el servicio con ModelServiceFactory

Los servicios que heredan de `ModelService` **no se inyectan** con `@Inject`; lo único que se inyecta es `ModelServiceFactory`:

```java
@Inject
private ModelServiceFactory modelServiceFactory;
```

Dentro de cada método, se resuelve el servicio justo antes de usarlo (el cast es necesario porque `resolve` devuelve `ModelService`):

```java
// Forma correcta — siempre usar esta
final MiEntidadService miEntidadService = (MiEntidadService) modelServiceFactory.resolve(MiEntidad.class);
```

**NUNCA** crear un `Repository` explícito para pasárselo a `resolve`: **el controlador no construye repositorios**; `DefaultModelService` ya recibe el suyo por inyección en su constructor.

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
> El `@CallMethod` que valida una operación custom `<operacion>` **MUST** llamarse `validate<Operacion>` (mismo nombre que el `validate<Operacion>` del servicio en el que delega), porque el nombre de la acción de la vista es `…-Remote-{nombreFuncionJava}-action` (ver `k-vistas/actions.md` §"Convenciones de nombres para las acciones") y la acción se llama `…-Remote-validate<Operacion>-action`.
> Lo invoca esa acción **antes** de la acción que llama a `<operacion>` (ver `k-validaciones/validaciones.md` §4-§5).
>
> - ✅ CORRECTO: acción `subsysCorreos.Main@Correo-Remote-validateReenviar-action` → `CorreoController.validateReenviar` → delega en `CorreoService.validateReenviar`.
> - ❌ INCORRECTO: acción `…-Remote-validateReenviar-action` → `CorreoController.validarAntesDeReenviar` (el nombre del método no coincide con el `{nombreFuncionJava}` embebido en el nombre de la acción).

### Orden de los métodos

> Este orden lo verifican los tests de `src/test/java/com/educaflow/ordenmetodos`: si cambias la regla aquí, **MUST** cambiar el test, y viceversa.

El controlador **MUST** ordenar sus métodos en estos tres bloques, en este orden:

1. **Acciones** (sin header) — los `@CallMethod` que ejecutan una operación o devuelven datos a la vista.
2. **Acciones de Validaciones** (con header) — los `@CallMethod` `validate<Operacion>`.
3. **Métodos privados** (con header) — los helpers `private` del controlador.

Reglas:

- Dentro del bloque 1, las acciones van **en el mismo orden que los métodos del servicio a los que llaman** (el orden en que los declara la interfaz `*Service`).
- Dentro del bloque 2, cada `validate<Operacion>` va en el mismo orden que su `<operacion>` en el bloque 1.
- Los headers son tres líneas `/************...************/` con **exactamente el mismo número de caracteres** (misma regla y mismo `awk` de comprobación que en `servicios.md`).
- Los dos headers se ponen **siempre**, aunque su bloque no tenga métodos: así el fichero ya sirve de plantilla.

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
- `ActionRequestHelper.getOriginalModel()` — obtiene el estado original de la entidad antes de las modificaciones del usuario.
- `ActionRequestHelper.getModel(allowProperties)` — obtiene la entidad con solo los campos permitidos copiados desde la request. **Nunca** usar `getModel()` sin `AllowProperties` (ni `createAllowAllProperties()` directamente) en métodos que guardan datos.
- `miEntidadService.allowPropertiesMiAccion()` — fuente canónica del `AllowProperties` de la acción: la whitelist pertenece a la acción y vive en el servicio (ver `servicios.md` §"Estructura de la implementación", bloque AllowProperties; reglas de elección en `[[k-secure-coding]]` §2-§3: ningún campo `servidor`). **MUST NOT** construirla inline en el controlador con `AllowProperties.createAllowProperties(Map.of(...))`: controlador y servicio divergirían sobre qué campos acepta cada acción.
  El `validate<Operacion>` usa la **misma** whitelist que la operación; si una acción puntual necesitara otra (caso raro, normalmente síntoma de mal diseño), exponer un `allowPropertiesXxx()` específico en el servicio y llamarlo desde el controlador.
- `actionResponseHelper.doResponseBusinessMessagesAsError(businessMessages)` — muestra los errores de negocio como diálogo de error modal en la vista.
- `actionResponseHelper.doResponseBusinessMessages(businessMessages)` — almacena los mensajes de negocio en la respuesta para mostrarlos inline en el formulario.
- `actionResponse.setSignal("force-back", null)` — cierra el formulario y vuelve al grid tras persistir con éxito. **MUST** ser `force-back` y **MUST NOT** ser `back`: `back` pregunta «Current changes will be lost» si el form está *dirty*, y tras una operación custom sigue *dirty* aunque el servidor ya haya guardado (mismo criterio que `save` → `force-back` del `btnSave`, ver `k-vistas/forms.md`).
  - Excepción, coherente con `VAR-7.2`: en un form abierto por código en popup sin `grid` (`agent_docs/view-rules.md` `VAR-7.2`, glosario «Maestro abierto por código») `force-back` no hace nada y lo que cierra es `close`, también tras guardar (`save` → `remote-refreshTab-action` → `close`); el popup se abre con `popup="true"`; el listado de debajo lo refresca `remote-refreshTab-action` (`refresh-tab`), no el cierre del popup.
- Otras señales (`refresh-tab` recarga la pestaña, etc.) con `actionResponse.setSignal("{señal}", null)`; para configurar la respuesta, los métodos adecuados de `actionResponse` (`setValue` para campos, `setFlash` para mensajes…).
- Errores no esperados se relanzán como `RuntimeException` — Axelor los mostrará como error genérico.
- Ningún `@CallMethod` con el cuerpo vacío o totalmente comentado (acción muerta expuesta a la UI).
- Sin imports de `AllowProperties` ni de `java.util.Map` si el controlador ya no los usa; sin rutas legacy de los helpers.

### Retorno de valores

Para devolver un valor a la vista (p.ej. actualizar un campo calculado sin recargar toda la entidad), `actionResponse.setValue("nombreCampo", valor)`:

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

Checklist única para desarrollar y revisar `*Controller`.

### Estructura básica

- [ ] Nombre `<NombreEntidad>Controller` y solo métodos de esa entidad.
- [ ] Cada método público lleva `@CallMethod`; los que escriben en BD, `@Transactional`.
- [ ] Inyecta `ModelServiceFactory` (no el `ModelService` con `@Inject`) y resuelve el servicio con `modelServiceFactory.resolve(MiEntidad.class)` en cada método que lo usa, sin construir `Repository` para pasarlo a `resolve`.
- [ ] Imports de `com.educaflow.base.infrastructure.axelorhelper.*` y sin imports sobrantes (`AllowProperties`, `java.util.Map`).

### Orden de los métodos

- [ ] 3 bloques en este orden: (1) acciones (sin header), (2) `Acciones de Validaciones`, (3) `Métodos privados`; los dos headers **siempre**, aunque su bloque esté vacío.
- [ ] Las acciones en el orden de la interfaz `*Service`, y cada `validate<Operacion>` en el orden de su `<operacion>`.
- [ ] Headers de 3 líneas de la **misma longitud** dentro de cada bloque.

### Acciones expuestas y delegación al servicio

- [ ] Sin `@CallMethod` para `insert`/`update`/`remove` ni `validateSave`/`validateDelete`; sin llamadas manuales a `validateInsert/Update/Remove`.
- [ ] Sin lógica de negocio, I/O, `JpaRepository.of(X.class).find(id)` ni queries JPA: el servicio prepara los datos y el controlador monta la respuesta.
- [ ] Sin validación inline (`throw new BusinessException`, `actionResponse.addError(...)`, `actionResponse.setError(String)` de negocio): se delega a `validate<Operacion>(...)` del servicio.
- [ ] El `@CallMethod` de validación de cada operación custom se llama `validate<Operacion>`.
- [ ] Sin autorización por rol ni `if (entidad.getCampoServidor() != null) setError(...)`: van al servicio / a `allowPropertiesXxx()` + asignación incondicional.
- [ ] Sin `catch (BusinessException)` para extraer mensajes; los errores inesperados se relanzan como `RuntimeException`.
- [ ] Ningún `@CallMethod` vacío o comentado.

### Parámetros, `AllowProperties` y respuesta

- [ ] Parámetros `actionRequest` y `actionResponse` exactamente.
- [ ] `ActionRequestHelper.getOriginalModel()` / `getModel(miEntidadService.allowPropertiesMiAccion())`: la whitelist la da el servicio, nunca inline.
- [ ] Errores de negocio con `actionResponseHelper.doResponseBusinessMessagesAsError(...)` o `doResponseBusinessMessages(...)`.
- [ ] Sin casts crudos a `actionRequest.getData().get("context")`.
- [ ] Sin `Beans.get(...)`; sin helpers privados que dupliquen `base.util`.
- [ ] Cierre tras persistir con `force-back` (nunca `back`); `setValue`/`setFlash`/otras señales según la respuesta.
- [ ] Probado con casos de éxito y de error.

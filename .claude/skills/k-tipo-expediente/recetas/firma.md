# Receta: firmar documentos en un tipo de expediente

Las tres formas de que un documento acabe firmado, cada una con sus piezas en orden (modelo, vista, validator, trigger).
Ejemplos con el trámite inventado `MiTramite` (`SKILL.md`); uno real: cualquier tipo bajo `src/main/java/com/educaflow/tramites/` con `pdfSolicitudFirmada`.

| Forma | Quién firma | Dónde | Sección |
|---|---|---|---|
| El usuario firma al presentar | El usuario autenticado, con su certificado custodiado (en servidor) o con AutoFirma | Modelo + vista + validator + trigger | §1 |
| El centro firma un documento que emite | El certificado del centro (director, secretario…) | Solo el trigger | §2 |
| Poner un documento a firmar a otro usuario | Otro usuario, desde su bandeja de firmas, cuando quiera | Máquina de estados + modelo + trigger + callback + eventos de sistema | §3 |

Dónde cae la firma dentro del PDF: §4, igual en las tres.

Dependencias: §1 y §2 firman con `subsystem/criptografia` (§1 a través de `tramites/shared/firma`).
**MUST NOT** depender de `subsystem/firmas` en §1 ni en §2: es la bandeja tipo portafirmas de §3 y podría desaparecer.

## 1. El usuario firma al presentar (en servidor o con AutoFirma)

### 1.1 Cómo funciona

- Quien firma es siempre el **usuario autenticado**: el DNI se lee con `SecurityUtil.getUser().getDni()` (nunca `AuthUtils`), nunca del bean ni del formulario.
- Servidor (certificado custodiado) o AutoFirma (firma en su equipo y sube el PDF) lo decide su `SituacionFirma` (`subsystem/criptografia`), **no el trámite**; el servidor la recalcula del DNI cada vez con `CertificadoDigitalService.getSituacionFirmaByDni(dni)`.
- `SituacionFirma.isFirmaEnServidor()` es **la** definición de «corresponde firmar en servidor».
  **MUST NOT** enumerar valores del enum en validator, vista ni trigger: una situación nueva se decide en el enum.
- Servidor: el usuario teclea la clave de su certificado (PIN o contraseña) en `claveCertificado` y el trigger firma con ella.
  AutoFirma: el usuario sube el PDF firmado y el validator comprueba la firma.
- Código común en `tramites/shared/firma/`: `FirmaServidorRules.kt` (reglas del validator) y `FirmaExpedienteHelper` (firma en servidor de la solicitud/resolución de un `ExpedienteResoluble` y fechado con la firma del PDF; por dentro `FirmaEnServidorService.firmar` de `criptografia`).
  Lo que la vista pregunta en el `onLoad` lo da `CertificadoDigitalController` (`criptografia`).
- La firma de **la solicitud** en la fase común `ENTRADA` (`recetas/presentacion.md` §5) ya está montada: panel `firma.firma-solicitud` (§1.3) y `FirmaExpedienteHelper.firmarSolicitudEnServidor` (§1.5).
  Esta sección dice qué escribe cada tipo.

### 1.2 Documento y modelo (`documentospdf/` y `domains.xml`)

- Hueco de la firma: `campoFirma="firmaSolicitante"` → `documentos.md` §2.10.
  Ese nombre lo usan la vista (§1.3) y el trigger (§1.5).
- Par de campos `MetaFile` original/firmado.
  El original lo genera el trigger anterior (`phaseeventmanager.md` §6.1); el firmado lo sube el usuario (AutoFirma) o lo genera el trigger que presenta (servidor).
  ```xml
  <many-to-one name="pdfSolicitud" title="PDF de la solicitud" ref="com.axelor.meta.db.MetaFile" />
  <many-to-one name="pdfSolicitudFirmada" title="PDF de la solicitud firmada" ref="com.axelor.meta.db.MetaFile" />
  ```
  Para la solicitud **MUST** llamarse exactamente así (campos comunes, `SKILL.md` §1.2).
- `claveCertificado` ya está heredado de `Expediente` (`modelo.md` §2: transient, `password="true"`, nunca se persiste ni se devuelve al cliente).
  **MUST NOT** redeclararlo.
- La situación de firma **MUST NOT** ser un campo de la entidad: es un campo de vista (§1.3).

### 1.3 Vista (`views.xml` de la fase)

Paneles comunes: el visor `expedienteresoluble.ver-pdfSolicitud` (`vistas.md` §9) y `firma.firma-solicitud` de `tramites/shared/firma/common-template-views.xml` (`vistas.md` §3.2).
Cada tipo escribe, en el `views.xml` de la fase, el form con sus botones y las acciones `exp-<Code>-…`: sus nombres son globales, y junto a su botón copiar la fase se lo lleva todo.

```xml
<form state="PENDIENTE_PRESENTACION" profile="CREADOR" onLoad="exp-MiTramiteV1-PENDIENTE_PRESENTACION-onLoad-action">
    <include-panels>
        -expedienteresoluble.ver-pdfSolicitud
        firma.firma-solicitud
    </include-panels>

    <footer>
        <buttons-left>
            <button name="BACK" colSpan="3" outline="true" title="Atrás" onClick="subsysTramitador-event-action"/>
        </buttons-left>
        <buttons-right>
            <button name="PRESENTAR" colSpan="3" title="Firmar con AutoFirma__!! y Presentar la solicitud"
                    showIf="situacionFirma=='SIN_CERTIFICADO'"
                    onClick="serial:exp-MiTramiteV1-firmarDocumentacionParaPresentar-action,subsysTramitador-event-action"
                    prompt="¿Esta seguro que desea presentar la documentación?&lt;br&gt;No podrá deshacer esta acción"/>
            <button name="PRESENTAR" colSpan="3" title="Firmar y Presentar la solicitud"
                    showIf="firmaEnServidor"
                    onClick="serial:subsysTramitador-event-action,exp-MiTramiteV1-set-claveCertificado-null-action"
                    prompt="¿Esta seguro que desea presentar la documentación?&lt;br&gt;No podrá deshacer esta acción"/>
        </buttons-right>
    </footer>
</form>

<action-group name="exp-MiTramiteV1-PENDIENTE_PRESENTACION-onLoad-action">
    <action name="exp-MiTramiteV1-set-situacionFirma-action"/>
</action-group>

<action-record name="exp-MiTramiteV1-set-situacionFirma-action" model="com.educaflow.subsystem.expedientes.db.MiTramiteV1">
    <field name="situacionFirma" expr="call:com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController:getSituacionFirma()"/>
    <field name="firmaEnServidor" expr="call:com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController:isFirmaEnServidor()"/>
</action-record>

<action-method name="exp-MiTramiteV1-firmarDocumentacionParaPresentar-action">
    <call class="com.educaflow.tramites.shared.firma.FirmaClienteController"
          method='firmarDocumentoEnCampo(id,"pdfSolicitud","pdfSolicitudFirmada","firmaSolicitante")'/>
</action-method>

<action-record name="exp-MiTramiteV1-set-claveCertificado-null-action" model="com.educaflow.subsystem.expedientes.db.MiTramiteV1">
    <field name="claveCertificado" expr="eval: null"/>
</action-record>
```

1. **Panel común `firma.firma-solicitud`**:
   - Campos de vista `situacionFirma` (string) y `firmaEnServidor` (boolean), con `type=` porque no existen en la entidad; solo viajan del servidor al cliente.
   - Un panel por situación con `showIf="situacionFirma=='X'"` (ahí sí se compara el valor: el texto de ayuda y si se pide PIN o contraseña dependen de cada uno).
     `<field name="claveCertificado" widget="password">` solo en `DISPOSITIVO_SIN_PIN` («PIN») y `FICHERO_SIN_CLAVE` («Contraseña»); `SIN_DNI` lleva un `<help variant="warning">`.
   - **MUST** incluirse **sin guion**: con `-firma.firma-solicitud`, `claveCertificado` queda de solo lectura y no se puede firmar en servidor.
2. `onLoad` del form → `action-group` → `action-record` que rellena los dos campos con `call:` a `CertificadoDigitalController` (`getSituacionFirma()` da el nombre del enum, `isFirmaEnServidor()` el boolean).
   Es del tipo porque una `action-record` lleva `model`.
3. **Dos botones `PRESENTAR`**, mismo `name` (mismo evento) y `showIf` excluyentes; con `SIN_DNI` no se muestra ninguno:
   - AutoFirma: `showIf="situacionFirma=='SIN_CERTIFICADO'"` y `serial:` con la `action-method` de `FirmaClienteController.firmarDocumentoEnCampo(...)` **antes** del evento.
   - Servidor: `showIf="firmaEnServidor"` y `serial:` con el evento **y después** la `action-record` que pone `claveCertificado` a `null`.
4. `firmarDocumentoEnCampo(id, campoOrigen, campoDestino, nombreCampoFirma)` lanza AutoFirma sobre el `MetaFile` origen, deja el firmado en destino y exige el DNI del usuario autenticado (`RuntimeException` sin DNI válido).
   El nombre del campo de firma **MUST** ser el mismo que use el trigger (§1.5): así la firma cae en el mismo sitio se firme donde se firme.
5. Para firmar así **otro** documento, el tipo declara en su form plantilla un panel propio con el mismo patrón que `firma.firma-solicitud` y su propio par de campos.

- ✅ CORRECTO: `firma.firma-solicitud` en el `<include-panels>` (sin guion) y `showIf="firmaEnServidor"` en el botón de servidor
- ❌ INCORRECTO: `-firma.firma-solicitud` (la clave queda de solo lectura)
- ❌ INCORRECTO: declarar inline en el form los paneles `firmaSolicitudSinCertificado`, `firmaSolicitudFicheroSinClave`… (ya están en el panel común)
- ❌ INCORRECTO: `showIf="situacionFirma=='DISPOSITIVO_CON_PIN' || situacionFirma=='DISPOSITIVO_SIN_PIN' || ..."` (enumera el enum; una situación nueva se queda sin botón)
- ❌ INCORRECTO: `showIf="!firmaEnServidor"` en el botón de AutoFirma (se lo muestra a quien no tiene DNI)
- ❌ INCORRECTO: `<string name="situacionFirma" .../>` en el `domains.xml` (campo de vista)
- ❌ INCORRECTO: botón de servidor con `onClick="subsysTramitador-event-action"` a secas (la clave se queda en el formulario)

### 1.4 Validator (`StateEventValidatorImpl.kt` de la fase)

El evento que presenta declara **siempre las dos ramas**, una por campo:

```kotlin
import com.educaflow.tramites.shared.firma.ClaveCertificadoValida
import com.educaflow.tramites.shared.firma.ifSituacionFirma
...
@BeanValidationRulesForStateAndEvent
fun getForStatePendientePresentacionInEventPresentar(): BeanValidationRules = rules {
    field(model::getClaveCertificado) {
        +ifSituacionFirma({ it.isFirmaEnServidor() }) {
            +ClaveCertificadoValida()
        }
    }
    field(model::getPdfSolicitudFirmada) {
        +ifSituacionFirma({ !it.isFirmaEnServidor() }) {
            +Required()
            +FirmaPdf(model::getPdfSolicitud)
        }
    }
}
```

- Los dos `field(...)` **MUST** estar siempre, aunque el trámite «solo vaya a usar» un camino: son la whitelist del evento (`validator.md` §1) y la rama la decide el usuario que presenta, no el trámite.
- Las dos ramas **MUST** ser complementarias (`it.isFirmaEnServidor()` / `!it.isFirmaEnServidor()`): toda situación cae en una; sin DNI cae en AutoFirma y `FirmaPdf` la rechaza.
- `ClaveCertificadoValida` **solo** en la rama de servidor: exige PIN/contraseña si la situación lo pide y comprueba que la clave abre el almacén; fuera de esa rama revienta con `IllegalStateException`.
- `FirmaPdf(original)` **solo** en la rama de AutoFirma, con `Required()`: exactamente una firma nueva, certificado confiable, no sello de tiempo, texto plano idéntico al original y DNI del certificado igual al del usuario; sin DNI válido **falla** aunque el campo venga vacío.
- **MUST NOT** escribir una regla de firma que «se calle» según la situación confiando en que otra tape el caso: decide la rama, no la regla.
- Fuente de verdad: `tramites/shared/firma/FirmaServidorRules.kt` y `FirmaPdf` en `base/.../validation/rules/PdfRules.kt`.

- ✅ CORRECTO: `+ifSituacionFirma({ it.isFirmaEnServidor() }) { +ClaveCertificadoValida() }`
- ❌ INCORRECTO: `+ifSituacionFirma({ it == SituacionFirma.SIN_CERTIFICADO }) { +Required(); +FirmaPdf(...) }` (deja sin rama a `SIN_DNI`)
- ❌ INCORRECTO: `field(model::getPdfSolicitudFirmada) { +Required(); +FirmaPdf(model::getPdfSolicitud) }` sin rama (obliga a subir el PDF a quien firma en servidor)
- ❌ INCORRECTO: `field(model::getClaveCertificado) { +ClaveCertificadoValida() }` sin rama (`IllegalStateException` para quien firma con AutoFirma)
- ❌ INCORRECTO: solo el `field` del PDF «porque este trámite es de AutoFirma» (la clave no entra en la whitelist y la firma en servidor falla)

### 1.5 Trigger (`PhaseEventManagerImpl.java` de la fase)

```java
/** El campoFirma del hueco de la firma en documentospdf/solicitud.xml: el mismo que la <action-method> de AutoFirma pasa a firmarDocumentoEnCampo (§1.3). */
private static final String CAMPO_FIRMA_SOLICITUD = "firmaSolicitante";

@Inject
RegistroEntradaSalidaHelper registroEntradaSalidaHelper;

@Inject
FirmaExpedienteHelper firmaExpedienteHelper;

@WhenEvent
public void triggerPresentar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    try {
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()) == false, "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        firmaExpedienteHelper.firmarSolicitudEnServidor(SecurityUtil.getUser().getDni(), exp, CAMPO_FIRMA_SOLICITUD);
        FirmaExpedienteHelper.actualizarFechaHoraPdfSolicitudFirmada(exp);

        registroEntradaSalidaHelper.registroEntradaSolicitud(exp, List.of(exp.getJustificante()), eventContext);
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    } finally {
        exp.setClaveCertificado(null);
    }
}

@WhenEvent
public void triggerBack(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    exp.setClaveCertificado(null);
    // ... volver al estado anterior (recetas/presentacion.md §5.3)
}
```

1. `FirmaExpedienteHelper.firmarSolicitudEnServidor(dniFirmante, expediente, nombreCampoFirma)` recalcula la situación del DNI recibido, si `isFirmaEnServidor()` firma con `FirmaEnServidorService.firmar(dni, clave, original, new CampoFirma(nombreCampoFirma))` y deja el `MetaFile` en `pdfSolicitudFirmada`, y con AutoFirma no hace nada (el campo ya llegó validado): **MUST NOT** repetirlo en el trámite.
   **MUST NOT** leer la situación del formulario: no existe como campo.
   Clave errónea → `CredentialsFailureException` propagada: el validator ya la comprobó, llegar aquí es error de programación.
2. `FirmaExpedienteHelper.actualizarFechaHoraPdfSolicitudFirmada(exp)` (estático) fecha con la última firma del propio PDF, en servidor o con AutoFirma → `modelo.md` §2 (`fechaHoraPdf*`).
3. Registro de entrada y transición: `recetas/presentacion.md` §5.3.
4. `claveCertificado` **MUST** ponerse a `null` en un `finally` (que no sobreviva en el objeto si algo falla después) y **MUST** hacerlo también `triggerBack`, porque el cliente puede haberla enviado.
5. `FirmaExpedienteHelper` se inyecta con `@Inject` de campo (`phaseeventmanager.md` §1) y recibe un `ExpedienteResoluble` (`recetas/presentacion.md` §1.1).
6. Resolución: `firmarResolucionEnServidor` (de `pdfResolucion` a `pdfResolucionFirmada`) y `actualizarFechaHoraPdfResolucionFirmada`.
   **Otro** documento: el trigger llama a `FirmaEnServidorService.firmar` (inyectado) dentro de un `if (situacionFirma.isFirmaEnServidor())`, con esos mismos pasos.

- ✅ CORRECTO: `firmaExpedienteHelper.firmarSolicitudEnServidor(SecurityUtil.getUser().getDni(), exp, CAMPO_FIRMA_SOLICITUD)`
- ❌ INCORRECTO: `if (situacionFirma.isFirmaEnServidor()) { exp.setPdfSolicitudFirmada(MetaFileHelper.createMetaFile(firmaEnServidorService.firmar(...))); }` a mano en el `triggerPresentar` de `ENTRADA` → `SKILL.md` §1.2 (CPD)

### 1.6 Checklist

- [ ] Documento: el hueco de la firma lleva `campoFirma`.
- [ ] Modelo: par `pdfSolicitud`/`pdfSolicitudFirmada`; sin redeclarar `claveCertificado`; sin `situacionFirma` en el `domains.xml`.
- [ ] Vista: `-expedienteresoluble.ver-pdfSolicitud` y `firma.firma-solicitud` (sin guion); `onLoad` con la `action-record` de `situacionFirma`/`firmaEnServidor`; dos botones `PRESENTAR` con `showIf` excluyentes; `action-record` que vacía la clave tras el evento de servidor.
- [ ] Validator: dos `field(...)`, dos ramas complementarias sobre `isFirmaEnServidor()`.
- [ ] Trigger: `firmarSolicitudEnServidor(...)` y `actualizarFechaHoraPdfSolicitudFirmada(...)`, mismo nombre de campo de firma que la `action-method`, `finally` que vacía la clave, `triggerBack` que también la vacía.

## 2. El centro firma un documento que emite (sello: director, secretario…)

Solo hay trigger: el servidor genera y firma con el certificado del centro, sin intervención del usuario.

```java
/** El campoFirma del hueco de la firma del director en documentospdf/resolucion.xml. */
private static final String CAMPO_FIRMA_RESOLUCION = "firmaDirector";

@Inject
AlmacenClaveResolver almacenClaveResolver;
...
DocumentoPdf resolucionFirmada = resolucion.firmar(almacenClaveResolver.getDirector(expediente.getCentro()), new CampoFirma(CAMPO_FIRMA_RESOLUCION));
```

- `AlmacenClaveResolver` (inyectado): `getDirector(centro)`, `getSecretario(centro)`, `getByDNI(dni)`, `getDummy()` (pruebas).
- `CampoFirma` dice dónde se firma (§4) y es un builder: `setMensaje/setMotivo/setFontSize/setNumeroPagina/setImage/setFechaFirma`.
- El resultado es un `DocumentoPdf`; guardarlo en la entidad o registrarlo de salida: `phaseeventmanager.md` §6.1 y §6.3.

## 3. Poner un documento a firmar a otro usuario (`TareaFirma`, subsistema Firmas)

Estilo portafirmas: un evento crea una `TareaFirma` para que otro usuario firme en su bandeja cuando quiera, y el expediente espera en un estado **sin botones** hasta que el subsistema de firmas avisa de que ha firmado o rechazado.
Es el único caso legítimo en que un trámite depende de `subsystem/firmas`.
Uno real: busca `implements TareaFirmaNotifier` bajo `src/main/java/com/educaflow/tramites/`.

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1 | Un evento de usuario (`RESOLVER`) genera el PDF, busca al firmante, crea la `TareaFirma` y pasa al estado de espera | `triggerResolver` (§3.3) |
| 2 | El firmante firma o rechaza en su bandeja; el subsistema de firmas llama al `notify` del notifier | `notify` (§3.4) |
| 3 | `notify` dispara el evento de sistema que toca, `FIRMAR` o `RECHAZAR_FIRMA`, con los datos de la tarea en el `requestData` | `notify` (§3.4) |
| 4 | `triggerFirmar` registra de salida el documento firmado y cierra; `triggerRechazarFirma` vuelve al estado de decisión | §3.4 |

### 3.1 Máquina de estados

```xml
<fase name="RESOLUCION" title="Resolución">
    <state name="PENDIENTE_RESOLUCION"     events="RESOLVER" profile="TRAMITADOR" title="Pendiente de resolución"/>
    <state name="PENDIENTE_FIRMA_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="" title="Pendiente de la firma del director"/>
    <state name="ACEPTADO"                 events="" profile="" title="Aceptado"  closed="true"/>
    <state name="RECHAZADO"                events="" profile="" title="Rechazado" closed="true"/>
</fase>
```

- `FIRMAR` y `RECHAZAR_FIRMA` son **eventos de sistema** (`trigger*` + validador, sin botón) → `SKILL.md` §2.1 y `phaseeventmanager.md` §5.1.
- El estado de espera y los terminales (`events=""`) llevan `profile=""` → `SKILL.md` §2.1.
  ❌ `profile="DIRECTOR"` (el firmante firma en su bandeja, no en el expediente).
- El estado de espera solo tiene el form genérico de `EXIT` con `avisoEstadoExpediente` (de quién está pendiente la firma) → `vistas.md` §6.1.

### 3.2 Documento y modelo

- Hueco de la firma: `campoFirma="firmaDirector"` → `documentos.md` §2.10.
- Documento sin firmar y firmado.
  **MUST NOT** añadir un campo para quién ha firmado: se lee de la firma del PDF.
  ```xml
  <many-to-one name="pdfResolucion"        title="Resolución sin firmar" ref="com.axelor.meta.db.MetaFile"/>
  <many-to-one name="pdfResolucionFirmada" title="Resolución"            ref="com.axelor.meta.db.MetaFile"/>
  ```
- **MUST NOT** declarar un `many-to-one` a la `TareaFirma` → `phaseeventmanager.md` §5.1.

### 3.3 El evento que pone a firmar

```java
public class PhaseEventManagerImpl extends PhaseEventManager<MiTramiteV1> implements TareaFirmaNotifier {

    /** El campoFirma del hueco de la firma del director en documentospdf/resolucion.xml. */
    private static final String CAMPO_FIRMA_RESOLUCION = "firmaDirector";

    @Inject
    ModelServiceFactory modelServiceFactory;
    @Inject
    TramitadorService tramitadorService;
    ...

    @WhenEvent
    public void triggerResolver(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
        // 1. Lo que lanza BusinessException, lo primero: antes de crear nada
        UserService userService = (UserService) modelServiceFactory.resolve(User.class);
        User director = userService.getByCentroAndCargo(expediente.getCentro(), CargoCodigo.DIRECTOR);

        // 2. El PDF que se va a firmar (documentos.md §2.10)
        DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);
        expediente.setPdfResolucion(MetaFileHelper.createMetaFile(resolucionPdf));

        // 3. La tarea de firma
        TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);
        tareaFirmaService.insert(new TareaFirmaInsertDTO(
                director,                              // User que debe firmar
                expediente.getCentro(),                // centro al que pertenece la tarea de firma
                List.of(expediente.getPdfResolucion()),// PDFs a firmar (MUST ser PDFs, lista no vacía)
                I18n.get("Resolución del expediente %s").formatted(expediente.getNumeroExpediente()),  // motivo
                CAMPO_FIRMA_RESOLUCION,                // campoFirma de los PDFs: el campo de firma vacío en el que se firma (§4)
                PhaseEventManagerImpl.class,           // clase TareaFirmaNotifier del callback
                ReferenciaEstadoExpediente.of(expediente)));  // callBackData: vuelve en notify

        // 4. Se pasa al estado sin botones
        eventContext.updateState(States.Resolucion.PENDIENTE_FIRMA_DIRECTOR);
    }
}
```

1. **El firmante**: `UserService.getByCentroAndCargo(centro, cargo)` (`modelServiceFactory.resolve(User.class)`) devuelve el único usuario con ese cargo (`CargoCodigo.DIRECTOR`, `SECRETARIO`…) en el centro y lanza `RuntimeException` si no hay ninguno o hay varios (centro mal configurado).
   Va al principio del trigger, antes de crear el PDF o la tarea → `SKILL.md` §1.6.
2. **El PDF** se genera sin firmar y se guarda en el expediente (`phaseeventmanager.md` §6.1); es el que el firmante verá en su bandeja.
3. **`TareaFirmaInsertDTO(firmante, centro, pdfs, motivo, nombreCampoFirma, notifier, callBackData)`**: todos los PDFs **MUST** tener ese campo de firma vacío (§4).
4. El notifier es `PhaseEventManagerImpl.class`, **no** `this.getClass()`: se guarda su FQCN (CRITICAL de §3.4) y tiene que ser exactamente el de la clase.
5. `callBackData` es una `ReferenciaEstadoExpediente` (`tramites/shared/callback`) con el **id del expediente** y su **`uidEstado`**: con el id `notify` recupera el expediente y el `uidEstado` va al `EventContext` para que el tramitador rechace una firma que llega cuando el expediente ya ha seguido adelante (§3.4, `phaseeventmanager.md` §5.1).
   El Tramitador genera el `uidEstado` al **empezar** el evento: el que se lee dentro del trigger es el que tendrá el expediente al acabar.

- ✅ CORRECTO: `PhaseEventManagerImpl.class` como notifier
- ❌ INCORRECTO: `this.getClass()` (se congela un FQCN: el de la clase, no el de la instancia en runtime)
- ❌ INCORRECTO: `userService.getByCentroAndCargo(...)` después de `tareaFirmaService.insert(...)` o de crear el `MetaFile`
- ❌ INCORRECTO: `expediente.setTareaFirmaResolucion(tareaFirma)` (`notify` lo encuentra por el `callBackData`)
- ❌ INCORRECTO: `expediente.getId()` como `callBackData` (sin `uidEstado`, una tarea vieja —tras rechazar la firma y volver a ponerla— movería el expediente)
- ❌ INCORRECTO: `expediente.getVersion()` en vez de `uidEstado` (la `version` sube a mitad del evento y en el commit)

### 3.4 El callback y los eventos de sistema

```java
/** Los dos eventos de sistema (systemEvents) del estado PENDIENTE_FIRMA_DIRECTOR. */
private static final String EVENTO_FIRMAR = "FIRMAR";
private static final String EVENTO_RECHAZAR_FIRMA = "RECHAZAR_FIRMA";

/** El director ha firmado o rechazado en su bandeja de firmas. Hace de controlador del tramitador. */
@Override
public void notify(TareaFirma tareaFirma, Object callBackData) {
    // 1. El expediente
    ReferenciaEstadoExpediente referenciaEstadoExpediente = (ReferenciaEstadoExpediente) callBackData;
    MiTramiteV1 expediente = repository.find(referenciaEstadoExpediente.getIdExpediente());
    if (expediente == null) {
        throw new IllegalStateException("No existe el expediente id=" + referenciaEstadoExpediente.getIdExpediente() + " de la tarea de firma id=" + tareaFirma.getId());
    }

    // 2. El evento
    String evento = switch (tareaFirma.getEstadoTareaFirma()) {
        case FIRMADO -> EVENTO_FIRMAR;
        case RECHAZADO -> EVENTO_RECHAZAR_FIRMA;
        case PENDIENTE, ERRONEA -> throw new IllegalStateException("La tarea de firma id=" + tareaFirma.getId() + " no está ni firmada ni rechazada: " + tareaFirma.getEstadoTareaFirma());
    };

    // 3. El requestData: lo que el evento necesita de la tarea
    Map<String, Object> requestData = new HashMap<>();
    if (tareaFirma.getEstadoTareaFirma() == EstadoTareaFirma.FIRMADO) {
        requestData.put("pdfResolucionFirmada", Map.of("id", tareaFirma.getDocumentosFirma().get(0).getDocumentoFirmado().getId()));
    }

    // 4. El contexto: el perfil del estado en que espera y el uidEstado de cuando se puso a firmar
    EventContext eventContext = new EventContext(expediente, getEstado(expediente).getProfile(), referenciaEstadoExpediente.getUidEstado(), modelServiceFactory);

    if (tareaFirma.getEstadoTareaFirma() == EstadoTareaFirma.RECHAZADO) {
        ExpedienteNotasUtil.addNote(expediente, I18n.get("Rechazo firmar la resolución: %s").formatted(tareaFirma.getMotivoRechazo()));
    }

    try {
        tramitadorService.triggerEvent(expediente, evento, requestData, eventContext);
    } catch (BusinessException ex) {
        throw new IllegalStateException("No se ha podido disparar el evento " + evento + " del expediente " + expediente.getNumeroExpediente() + ": " + ex.getBusinessMessages(), ex);
    }
}

private static State getEstado(MiTramiteV1 expediente) {
    return States.INSTANCE.getState(expediente.getCodePhase(), expediente.getCodeState())
            .orElseThrow(() -> new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " está en el estado '"
                    + expediente.getCodePhase() + "/" + expediente.getCodeState() + "', que no existe en este tipo de expediente."));
}

/** Evento de sistema: el director ha firmado. pdfResolucionFirmada ya está en el expediente. Se registra de salida el documento firmado y el expediente se cierra. */
@WhenEvent
public void triggerFirmar(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    MetaFile resolucionFirmada = MetaFileUtil.cloneMetaFile(expediente.getPdfResolucionFirmada());
    expediente.setPdfResolucionFirmada(resolucionFirmada);
    FirmaExpedienteHelper.actualizarFechaHoraPdfResolucionFirmada(expediente);
    registroEntradaSalidaHelper.registroSalidaResolucion(expediente, List.of(), eventContext);

    expediente.setPdfResolucion(null);
    expediente.setFechaHoraPdfResolucion(null);

    switch (expediente.getTipoResolucion()) {
        case ACEPTAR -> eventContext.updateState(States.Resolucion.ACEPTADO);
        case RECHAZAR -> eventContext.updateState(States.Resolucion.RECHAZADO);
        case null -> throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene tipo de resolución");
    }
}

/** Evento de sistema: el director ha rechazado firmar. El expediente vuelve a quien decide; el motivo ya está en las notas. */
@WhenEvent
public void triggerRechazarFirma(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    expediente.setPdfResolucion(null);
    eventContext.updateState(States.Resolucion.PENDIENTE_RESOLUCION);
}
```

```kotlin
@BeanValidationRulesForStateAndEvent
fun getForStatePendienteFirmaDirectorInEventFirmar(): BeanValidationRules = rules {
    field(model::getPdfResolucionFirmada) { +Required() }
}

@BeanValidationRulesForStateAndEvent
fun getForStatePendienteFirmaDirectorInEventRechazarFirma(): BeanValidationRules = rules { }
```

1. **`notify(tareaFirma, callBackData)`** lo llama el subsistema de firmas al firmar y al rechazar.
   Hace de controlador del tramitador (`phaseeventmanager.md` §5.1): de la tarea saca el expediente (id del `callBackData`), el evento de sistema según `EstadoTareaFirma` (`FIRMADO`, `RECHAZADO`) y el `requestData`.
   **MUST** pasar al `EventContext` el `uidEstado` del `callBackData` (constructor de cuatro parámetros) → `phaseeventmanager.md` §5.1.
   `notify` **MUST** lanzar la excepción y **MUST NOT** tragársela: un fallo deshace la transacción entera (también la resolución de la tarea) y el subsistema de firmas la marca `ERRONEA` en otra, con la traza en `stackTrace`; si la captura, la tarea queda firmada sin que el expediente se entere.
2. **El `requestData`** de `FIRMAR` lleva el documento firmado, `tareaFirma.getDocumentosFirma().get(0).getDocumentoFirmado()` (un `DocumentoFirma` por PDF; aquí uno).
   El de `RECHAZAR_FIRMA` va vacío.
3. **El disparo**: `tramitadorService.triggerEvent(expediente, evento, requestData, eventContext)`, con el perfil del estado desde el que se dispara (aquí vacío, §3.1) y el `uidEstado` del `callBackData`.
   `notify` no declara `BusinessException`: la envuelve en `IllegalStateException`.
4. **`triggerFirmar`** no conoce la `TareaFirma`: lee `pdfResolucionFirmada` del expediente, donde el motor ya lo ha copiado, y lo **clona** con `MetaFileUtil.cloneMetaFile` antes de registrarlo de salida (el que llega es de la tarea, no del expediente) → `phaseeventmanager.md` §6.3.
5. **El rechazo**: el motivo (`tareaFirma.getMotivoRechazo()`, puede venir vacío) lo deja `notify` como **nota** (`ExpedienteNotasUtil.addNote` → `vistas.md` §4) antes de disparar el evento.
   **MUST NOT** crear campos en el `domains.xml` para guardarlo.
   `triggerRechazarFirma` solo vuelve al estado de decisión, donde el siguiente `RESOLVER` creará **otra** tarea.
6. **El validador**: `…InEventFirmar` declara `Required` el campo del `requestData` (→ `validator.md` §3.1); `…InEventRechazarFirma` lleva `rules { }` vacío.

> **CRITICAL — la `TareaFirma` congela el FQCN del notifier.**
> El FQCN de `PhaseEventManagerImpl.class` se guarda tal cual en la columna `fqcnFirmaNotifier` de la fila (y el tipo del callback en `fqcnCallBackData`): apunta a una clase bajo `tramites/**`, el árbol que mueven las recetas de fase y de versionado.
> A diferencia del `PhaseEventManager` y del `StateEventValidator` (se encuentran por convención, `SKILL.md` §1.1), aquí **no hay autocuración**: mover o renombrar la carpeta de la versión, o mover el `PhaseEventManagerImpl` de fase, deja las `TareaFirma` **pendientes** apuntando a un FQCN que ya no existe y su callback revienta al completarse la firma.
> **MUST** comprobar, antes de mover una carpeta de versión o de fase con firmas en marcha (`recetas/versionado.md` §2.3), si hay filas de `TareaFirma` pendientes con ese `fqcnFirmaNotifier`, y actualizarlas a mano.

## 4. Dónde cae la firma dentro del PDF

Dos formas.
**MUST** usarse la primera siempre que el PDF tenga un campo de firma vacío para esa firma.

| Forma | Cuándo | En el servidor | Con AutoFirma (`<action-method>`) |
|---|---|---|---|
| Por el **nombre de un campo de firma vacío** del PDF | Documento generado de un XML con `campoFirma` (`documentos.md` §2.10), o PDF versionado que ya trae el campo | `new CampoFirma("firmaSolicitante")` · `firmarEnServidor(dni, situacion, clave, original, "firmaSolicitante")` | `firmarDocumentoEnCampo(id, origen, destino, "firmaSolicitante")` |
| En un **rectángulo** de una página | El PDF no tiene campo de firma para esa firma (un PDF versionado sin campos, un documento que sube el usuario) | `new CampoFirma(new Rectangulo(x, y, ancho, alto)).setNumeroPagina(n)` · `firmarEnServidor(dni, situacion, clave, original, rectangulo, pagina)` | `firmarDocumento(id, origen, destino, x, y, ancho, alto, pagina)` |

- Con el nombre del campo, página y recuadro son los del campo: la firma sigue a su hueco aunque el contenido lo mueva.
- Firmar en un campo que no existe, o ya firmado, lanza `RuntimeException` y aborta el evento.
- **MUST NOT** firmar en un rectángulo medido a mano un documento generado de un XML: su contenido se desplaza con los datos.
- El rectángulo va en puntos PDF desde la esquina inferior izquierda; sin `setNumeroPagina`, la última página.
- La `TareaFirma` de §3 admite las dos: `new TareaFirmaInsertDTO(firmante, centro, pdfs, motivo, "firmaDirector", notifier, datos)` o `new TareaFirmaInsertDTO(firmante, centro, pdfs, motivo, rectangulo, pagina, notifier, datos)`.
  Con el nombre, **todos** los PDFs de la tarea **MUST** tener ese campo de firma vacío: si a alguno le falta, crear la tarea lanza `IllegalArgumentException`.

- ✅ CORRECTO: `<espacio alto="88.56" campoFirma="firmaDirector"/>` en el documento + `resolucion.firmar(almacen, new CampoFirma("firmaDirector"))`.
- ❌ INCORRECTO: `new CampoFirma(new Rectangulo(150, 317, 300, 53))` sobre la resolución generada de `resolucion.xml` (coordenadas medidas con unos datos concretos).

# 3. Poner un documento a firmar a otro usuario (`TareaFirma`, subsistema Firmas)

Estilo portafirmas: un evento crea una `TareaFirma` para que otro usuario la firme en su bandeja, y el expediente espera en un estado **sin botones** hasta que el subsistema de firmas avisa de la firma o el rechazo.
Es el único caso legítimo en que un trámite depende de `subsystem/firmas`.
Uno real: busca `implements TareaFirmaNotifier` bajo `src/main/java/com/educaflow/tramites/`.

## Índice

§3.1 Máquina de estados · §3.2 Documento y modelo · §3.3 El evento que pone a firmar · §3.4 El callback y los eventos de sistema (con el CRITICAL del FQCN del notifier).

| Paso | Qué pasa | Dónde |
|---|---|---|
| 1 | Un evento de usuario (`RESOLVER`) genera el PDF, busca al firmante, crea la `TareaFirma` y pasa al estado de espera | `triggerResolver` (§3.3) |
| 2 | El firmante firma o rechaza en su bandeja; el subsistema de firmas llama al `notify` del notifier, que dispara `FIRMAR` o `RECHAZAR_FIRMA` con los datos de la tarea en el `requestData` | `notify` (§3.4) |
| 3 | `triggerFirmar` registra de salida el documento firmado y cierra; `triggerRechazarFirma` vuelve al estado de decisión | §3.4 |

## 3.1 Máquina de estados

```xml
<fase name="RESOLUCION" title="Resolución">
    <state name="PENDIENTE_RESOLUCION"     events="RESOLVER" profile="TRAMITADOR" title="Pendiente de resolución"/>
    <state name="PENDIENTE_FIRMA_DIRECTOR" events="" systemEvents="FIRMAR,RECHAZAR_FIRMA" profile="" title="Pendiente de la firma del director"/>
    <state name="ACEPTADO"                 events="" profile="" title="Aceptado"  closed="true"/>
    <state name="RECHAZADO"                events="" profile="" title="Rechazado" closed="true"/>
</fase>
```

- `FIRMAR` y `RECHAZAR_FIRMA` son **eventos de sistema** (`trigger*` + validador, sin botón) → `tipo-expediente-instance.md` §2.1 y `eventos-sistema.md`.
- El estado de espera y los terminales (`events=""`) llevan `profile=""` (❌ `profile="DIRECTOR"`, no tienen eventos de usuario) → `tipo-expediente-instance.md` §2.1.
- El estado de espera solo tiene el form genérico de `EXIT` con `avisoEstadoExpediente` → `vistas.md` §6.1.

## 3.2 Documento y modelo

- Hueco de la firma: `campoFirma="firmaDirector"` → `documentos-campo-firma.md`.
- Documento sin firmar y firmado: el par de la resolución (`pdfResolucion`/`pdfResolucionFirmada`) se hereda de `ExpedienteResoluble` y **MUST NOT** redeclararse → `modelo.md` §1; solo un documento que no sea uno de los seis PDF heredados declara su par propio (`modelo.md` §4).
  **MUST NOT** añadir un campo para quién ha firmado: se lee de la firma del PDF.
- **MUST NOT** declarar un `many-to-one` a la `TareaFirma` ni guardarla en el expediente (`notify` lo encuentra por el `callBackData`) → `eventos-sistema.md`.

## 3.3 El evento que pone a firmar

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

        // 2. El PDF que se va a firmar (documentos-campo-firma.md)
        DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);
        expediente.setPdfResolucion(MetaFileHelper.createMetaFile(resolucionPdf));
        expediente.setFechaHoraPdfResolucion(LocalDateTime.now(Convert.defaultZoneId));

        // 3. La tarea de firma
        TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);
        tareaFirmaService.insert(new TareaFirmaInsertDTO(director, expediente.getCentro(), List.of(expediente.getPdfResolucion()), I18n.get("Resolución del expediente %s").formatted(expediente.getNumeroExpediente()), CAMPO_FIRMA_RESOLUCION, PhaseEventManagerImpl.class, ReferenciaEstadoExpediente.of(expediente)));

        // 4. Se pasa al estado sin botones
        eventContext.updateState(States.Resolucion.PENDIENTE_FIRMA_DIRECTOR);
    }
}
```

1. **El firmante**: `UserService.getByCentroAndCargo(centro, cargo)` (fuente de verdad: `com/axelor/auth/service/UserService.java`, léelo en tiempo real) devuelve el único usuario con ese cargo (`CargoCodigo.DIRECTOR`, `SECRETARIO`…) en el centro y lanza `RuntimeException` si hay cero o varios.
   Va al principio del trigger, antes de crear el `MetaFile` o la tarea → `motor.md`.
2. **El PDF** se genera sin firmar y se guarda en el expediente (`acciones-evento.md` §6.1).
3. **`TareaFirmaInsertDTO`**: todos los PDFs **MUST** tener vacío el campo de firma `nombreCampoFirma` (`recetas/firma.md` §4).
   Sus argumentos, en orden (fuente de verdad: `subsystem/firmas/service/TareaFirmaInsertDTO.java`, léelo en tiempo real):
   - el `User` que debe firmar;
   - el centro al que pertenece la tarea de firma;
   - los PDFs a firmar (**MUST** ser PDFs; **LIMIT**: ≥1 PDF);
   - el motivo;
   - el `campoFirma` de los PDFs;
   - la clase `TareaFirmaNotifier` del callback (punto 4);
   - el `callBackData`, que vuelve en `notify` (punto 5).
4. El notifier es `PhaseEventManagerImpl.class` (❌ `this.getClass()`, se congela su FQCN —CRITICAL de §3.4— y tiene que ser el de la clase, no el de la instancia en runtime).
5. `callBackData` es una `ReferenciaEstadoExpediente` (`tramites/shared/callback`) con el **id del expediente** (para que `notify` lo recupere) y su **`uidEstado`** (va al `EventContext` → `eventos-sistema.md`).
   El Tramitador genera el `uidEstado` al **empezar** el evento: el que se lee dentro del trigger es el que tendrá el expediente al acabar.
   - ❌ INCORRECTO: `expediente.getId()` como `callBackData` (sin `uidEstado`, una tarea vieja —tras rechazar la firma y volver a ponerla— movería el expediente)
   - ❌ INCORRECTO: `expediente.getVersion()` en vez de `uidEstado` (la `version` sube a mitad del evento y en el commit)

## 3.4 El callback y los eventos de sistema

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
    return States.INSTANCE.getState(expediente.getCodePhase(), expediente.getCodeState()).orElseThrow(() -> new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " está en el estado '" + expediente.getCodePhase() + "/" + expediente.getCodeState() + "', que no existe en este tipo de expediente."));
}

/** Evento de sistema: el director ha firmado. pdfResolucionFirmada ya está en el expediente. Se registra de salida el documento firmado y el expediente se cierra. */
@WhenEvent
public void triggerFirmar(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    MetaFile resolucionFirmada = MetaFileUtil.cloneMetaFile(expediente.getPdfResolucionFirmada());
    expediente.setPdfResolucionFirmada(resolucionFirmada);
    firmaExpedienteHelper.actualizarFechaHoraPdfResolucionFirmada(expediente);
    registroEntradaSalidaExpedienteHelper.registroSalidaResolucionYNotificar(expediente, List.of(), eventContext);

    expediente.setPdfResolucion(null);
    expediente.setFechaHoraPdfResolucion(null);

    switch (expediente.getTipoResolucion()) {
        case ACEPTAR -> eventContext.updateState(States.Resolucion.ACEPTADO);
        case RECHAZAR -> eventContext.updateState(States.Resolucion.RECHAZADO);
        case DEVOLVER -> eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
        case null -> throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene tipo de resolución");
    }
}

/** Evento de sistema: el director ha rechazado firmar. El expediente vuelve a quien decide; el motivo ya está en las notas. */
@WhenEvent
public void triggerRechazarFirma(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    expediente.setPdfResolucion(null);
    expediente.setFechaHoraPdfResolucion(null);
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

1. **`notify(tareaFirma, callBackData)`** hace de controlador del tramitador (perfil, `uidEstado` y `BusinessException` → `eventos-sistema.md`).
   **MUST** lanzar la excepción y **MUST NOT** tragársela: si la captura, la tarea queda firmada sin que el expediente se entere (lanzada, se deshace todo y la tarea queda `ERRONEA` con la traza en `stackTrace`).
2. **El `requestData`** de `FIRMAR` lleva el documento firmado, `tareaFirma.getDocumentosFirma().get(0).getDocumentoFirmado()` (un `DocumentoFirma` por PDF; aquí uno); el de `RECHAZAR_FIRMA` va vacío.
3. **`triggerFirmar`** no conoce la `TareaFirma` (→ `eventos-sistema.md`): lee `pdfResolucionFirmada` del expediente y lo **clona** con `MetaFileUtil.cloneMetaFile` antes de registrarlo de salida (→ `acciones-evento.md` §6.3), porque el que llega es de la tarea.
4. **El rechazo**: el motivo (`tareaFirma.getMotivoRechazo()`, puede venir vacío) lo deja `notify` como **nota** (`ExpedienteNotasUtil.addNote` → `vistas.md` §4) antes de disparar el evento.
   **MUST NOT** crear campos en el `domains.xml` para guardarlo.
   `triggerRechazarFirma` solo vuelve al estado de decisión, donde el siguiente `RESOLVER` creará **otra** tarea.
5. **El validador**: `Required` en el campo del `requestData` → `validator.md` §1; `…InEventRechazarFirma` lleva `rules { }` vacío.

> **CRITICAL — la `TareaFirma` congela el FQCN del notifier.**
> El FQCN de `PhaseEventManagerImpl.class` se guarda tal cual en la columna `fqcnFirmaNotifier` (y el tipo del callback en `fqcnCallBackData`).
> **No hay autocuración** (a diferencia de lo que se encuentra por convención, `SKILL.md` §1.1): mover o renombrar la carpeta de la versión, o mover el `PhaseEventManagerImpl` de fase, deja las `TareaFirma` **pendientes** apuntando a un FQCN que ya no existe.
> **MUST** comprobar, antes de mover una carpeta de versión o de fase con firmas en marcha (`recetas/versionado.md` §2.3), si hay filas de `TareaFirma` pendientes con ese `fqcnFirmaNotifier`, y actualizarlas a mano.

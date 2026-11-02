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
- Documento sin firmar y firmado: el par de la resolución (`pdfResolucion`/`pdfResolucionFirmada`) se hereda de `ExpedienteResoluble` y **MUST NOT** redeclararse → `modelo.md` §1; solo un documento que no sea uno de los PDF heredados de `ExpedienteResoluble` declara su par propio (`modelo.md` §4).
  **MUST NOT** añadir un campo para quién ha firmado: se lee de la firma del PDF.
- **MUST NOT** declarar un `many-to-one` a la `TareaFirma` ni guardarla en el expediente (`notify` lo encuentra por el `callBackData`) → `eventos-sistema.md`.

## 3.3 El evento que pone a firmar

Los actos de `TareaFirmaActos` y `DocumentosActos` (`actos.md`) hacen la mecánica; el tipo solo pone el cargo, el campo de firma, el asunto y el estado.

```java
public class PhaseEventManagerImpl extends PhaseEventManager<MiTramiteV1> implements TareaFirmaNotifier {

    /** El campoFirma del hueco de la firma del director en documentospdf/resolucion.xml. */
    private static final String CAMPO_FIRMA_RESOLUCION = "firmaDirector";

    @Inject
    TareaFirmaActos tareaFirmaActos;
    @Inject
    DocumentosActos documentosActos;
    @Inject
    RegistroActos registroActos;
    ...

    @WhenEvent
    public void triggerResolver(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
        // 1. Lo que lanza excepción, lo primero: antes de crear nada
        tareaFirmaActos.exigeCargoCubierto(expediente, CargoCodigo.DIRECTOR);

        // 2. El PDF que se va a firmar (documentos-campo-firma.md)
        DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(MiTramiteV1.TipoDocumentoPdf.RESOLUCION);
        documentosActos.generarResolucion(expediente, resolucionPdf);

        // 3. La tarea de firma
        tareaFirmaActos.ponerResolucionAFirmar(expediente, CargoCodigo.DIRECTOR, CAMPO_FIRMA_RESOLUCION, I18n.get("Resolución del expediente %s").formatted(expediente.getNumeroExpediente()), PhaseEventManagerImpl.class);

        // 4. Se pasa al estado sin botones
        eventContext.updateState(States.Resolucion.PENDIENTE_FIRMA_DIRECTOR);
    }
}
```

1. **El firmante**: `ponerResolucionAFirmar` **LIMIT**: 1 usuario con ese cargo en el centro del expediente; con cero o varios lanza `RuntimeException` (es un error de configuración del centro, no del usuario).
   `exigeCargoCubierto` lo comprueba antes, al principio del trigger y antes de generar el PDF → `motor.md`.
   Un circuito con dos firmantes (secretario y después director) exige **los dos** cargos ya en el primer trigger: si faltara el segundo, fallaría al firmar el primero, con la resolución ya puesta a firmar.
2. **El PDF** se genera sin firmar y se guarda en el expediente con `generarResolucion` (`acciones-evento.md` §6.1); con la tarea de otro firmante, el documento firmado pasa a ser el de partida con `pasarResolucionFirmadaASiguienteFirmante`.
3. **La tarea**: `ponerResolucionAFirmar(expediente, cargo, campoFirma, asunto, notifier)` crea la `TareaFirma` con la resolución del expediente (`pdfResolucion`). El `campoFirma` **MUST** estar vacío en el PDF (`recetas/firma.md` §4).
4. El notifier es `PhaseEventManagerImpl.class` (❌ `this.getClass()`, se congela su FQCN —CRITICAL de §3.4— y tiene que ser el de la clase, no el de la instancia en runtime).
   Si el trigger que pone a firmar está en otra fase que el `notify`, el notifier se referencia desde una constante de la `<Code>Util` (busca `NOTIFIER_FIRMA_RESOLUCION` bajo `tramites/`).
5. El `callBackData` (una `ReferenciaEstadoExpediente`, con el **id del expediente** y su **`uidEstado`**) lo crea `ponerResolucionAFirmar` y lo lee `atenderResultadoDeLaTareaDeFirma`: el tipo no la toca (la clase vive en `tramites/operaciones`) → `eventos-sistema.md`.
   El Tramitador genera el `uidEstado` al **empezar** el evento: el que se lee dentro del trigger es el que tendrá el expediente al acabar.
   - ❌ INCORRECTO: importar `ReferenciaEstadoExpediente`, `TareaFirmaService` o `TareaFirmaInsertDTO` en el `PhaseEventManagerImpl` (E6: falta un acto, `actos.md`)

## 3.4 El callback y los eventos de sistema

```java
/** Los dos eventos de sistema (systemEvents) del estado PENDIENTE_FIRMA_DIRECTOR. */
private static final String EVENTO_FIRMAR = "FIRMAR";
private static final String EVENTO_RECHAZAR_FIRMA = "RECHAZAR_FIRMA";

/** El director ha firmado o rechazado en su bandeja de firmas. */
@Override
public void notify(TareaFirma tareaFirma, Object callBackData) {
    tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, EVENTO_FIRMAR, EVENTO_RECHAZAR_FIRMA);
}

/** Evento de sistema: el director ha firmado. */
@WhenEvent
public void triggerFirmar(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    tareaFirmaActos.recogerResolucionFirmada(expediente);
    registroActos.registrarSalidaResolucion(expediente, List.of(), eventContext);
    documentosActos.descartarResolucion(expediente);

    switch (expediente.getTipoResolucion()) {
        case ACEPTAR -> eventContext.updateState(States.Resolucion.ACEPTADO);
        case RECHAZAR -> eventContext.updateState(States.Resolucion.RECHAZADO);
        case DEVOLVER -> eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
        case null -> throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene tipo de resolución");
    }
}

/** Evento de sistema: el director ha rechazado firmar. */
@WhenEvent
public void triggerRechazarFirma(MiTramiteV1 expediente, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    documentosActos.descartarResolucion(expediente);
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

1. **`notify(tareaFirma, callBackData)`** delega entero en `atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, eventoFirmado, eventoRechazado)`: recupera el expediente, mapea `FIRMADO`/`RECHAZADO` al evento, arma el `requestData` y dispara con el perfil del estado y el `uidEstado` → `eventos-sistema.md`.
   La excepción se lanza y **MUST NOT** tragarse: si se captura, la tarea queda firmada sin que el expediente se entere (lanzada, se deshace todo y la tarea queda `ERRONEA` con la traza en `stackTrace`).
2. **El `requestData`** de `FIRMAR` lleva el documento firmado en `pdfResolucionFirmada`; el de `RECHAZAR_FIRMA` va vacío.
   Ese campo lo fija el acto y su regla en el validador → `validator.md` §1.
3. **`triggerFirmar`** no conoce la `TareaFirma` (→ `eventos-sistema.md`): `recogerResolucionFirmada` **clona** el `pdfResolucionFirmada` que llegó de la tarea y fija `fechaHoraPdfResolucionFirmada` con su última firma; después se registra de salida (`registrarSalidaResolucion`, `acciones-evento.md` §6.3).
4. **El rechazo**: el motivo (puede venir vacío) lo deja `atenderResultadoDeLaTareaDeFirma` como **nota** (`vistas.md` §4) antes de disparar el evento.
   **MUST NOT** crear campos en el `domains.xml` para guardarlo.
   `triggerRechazarFirma` solo vuelve al estado de decisión, donde el siguiente `RESOLVER` creará **otra** tarea.
5. **El validador**: `Required` en el campo del `requestData` → `validator.md` §1.
> **CRITICAL — la `TareaFirma` congela el FQCN del notifier.**
> El FQCN de `PhaseEventManagerImpl.class` se guarda tal cual en la columna `fqcnFirmaNotifier` (y el tipo del callback en `fqcnCallBackData`).
> **No hay autocuración** (a diferencia de lo que se encuentra por convención, `SKILL.md` §1.1): mover o renombrar la carpeta de la versión, o mover el `PhaseEventManagerImpl` de fase, deja las `TareaFirma` **pendientes** apuntando a un FQCN que ya no existe.
> **MUST** comprobar, antes de mover una carpeta de versión o de fase con firmas en marcha (`recetas/versionado.md` §2.3), si hay filas de `TareaFirma` pendientes con ese `fqcnFirmaNotifier`, y actualizarlas a mano.

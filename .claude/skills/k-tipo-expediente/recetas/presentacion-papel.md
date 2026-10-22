# 5.5 El camino en papel

El `TRAMITADOR` registra una solicitud entregada en papel (`perfiles.md`): el documento es la solicitud **firmada a mano y escaneada**, en el mismo campo `pdfSolicitudFirmada`.
Es parte de la fase común, no una variante opcional.

1. Nace en `PENDIENTE_DOCUMENTO_ESCANEADO` cuando `presentadoEnPapel` es `true` (`recetas/presentacion.md` §2).
2. Ahí el `TRAMITADOR` sube el escaneado con el panel común `presentadoenpapel.solicitud-escaneada-upload`; `CONTINUAR` exige PDF y pasa a `ENTRADA_DATOS`.
3. En `ENTRADA_DATOS` copia los datos con el form `profile="TRAMITADOR"`, incluidas las personas, que en papel nacen vacías (`modelo.md` §2.1); `BACK` vuelve al escaneado.
4. `GUARDAR_DATOS` registra directamente con `registroEntradaSolicitud(...)` (`recetas/presentacion.md` §4.3): sin `PENDIENTE_PRESENTACION` ni firma.
5. Eventos de un solo modo: `Preconditions.checkState(...)` en línea → `perfiles.md` §"3. Qué implica al escribir el tipo".

```xml
<!-- entrada/views.xml -->
<form state="PENDIENTE_DOCUMENTO_ESCANEADO" profile="TRAMITADOR">
    <include-panels>
        -expedienteresoluble.subsanacion
        presentadoenpapel.solicitud-escaneada-upload
    </include-panels>
    <footer>
        <buttons-left>
            <button name="DELETE" colSpan="3" css="btn-danger" outline="true" icon="trash" title="Borrar el expediente"
                    onClick="subsysTramitador-event-action" prompt="¿Está seguro que desea borrar el expediente?"/>
        </buttons-left>
        <buttons-right>
            <button name="CONTINUAR" colSpan="3" title="Siguiente" onClick="subsysTramitador-event-action"/>
        </buttons-right>
    </footer>
</form>

<form state="ENTRADA_DATOS" profile="TRAMITADOR" onLoad="subsysExpedientes-persona-interesada-onLoad-action">
    <include-panels>
        -expedienteresoluble.subsanacion
        datos-interesado-editable
        datos-solicitud
        justificante-upload
        -presentadoenpapel.solicitud-escaneada-readonly
    </include-panels>

    <panel name="avisoEntradaDatosTramitador" colSpan="12" showFrame="false">
        <help variant="info" colSpan="12" showIf="!presentadoEnPapel">La solicitud está pendiente de que el interesado complete o corrija los datos y la presente</help>
        <help variant="info" colSpan="12" showIf="presentadoEnPapel">Copie los datos de la solicitud entregada en papel que ha adjuntado escaneada. Al presentarla se registrará su entrada</help>
    </panel>

    <footer>
        <buttons-left>
            <button name="DELETE" colSpan="3" showIf="presentadoEnPapel" .../>
            <button name="BACK" showIf="presentadoEnPapel" colSpan="3" outline="true" title="Atrás" onClick="subsysTramitador-event-action"/>
        </buttons-left>
        <buttons-right>
            <button name="GUARDAR_DATOS" showIf="presentadoEnPapel" colSpan="3" title="Presentar la solicitud" onClick="subsysTramitador-event-action"
                    prompt="Va a presentar la solicitud entregada en papel. Una vez presentada no podrá modificarla"/>
        </buttons-right>
    </footer>
</form>
```

- `showIf` de botones y avisos → `perfiles.md` §"3. Qué implica al escribir el tipo".
  El `<field hidden="true"/>` de `presentadoEnPapel` ya lo declara el panel editable de la persona (`vistas.md` §6.2).
- Validator de `CONTINUAR` (`pdfSolicitudFirmada`: `Required` + `FileType` PDF + `FileMaxSize` 10 MB) → `validator-fases-comunes.md`.
  Es el **único** evento en que `pdfSolicitudFirmada` entra en la whitelist sin `FirmaPdf`.

```java
/** Solo en papel: adjuntada la solicitud escaneada, se pasa a copiar sus datos. */
@WhenEvent
public void triggerContinuar(MiTramiteV1 exp, MiTramiteV1 original, EventContext eventContext) throws BusinessException {
    Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
    exp.setFechaHoraPdfSolicitudFirmada(exp.getPdfSolicitudFirmada().getCreatedOn());

    eventContext.updateState(States.Entrada.ENTRADA_DATOS);
}
```

- `fechaHoraPdfSolicitudFirmada` = `getCreatedOn()` del escaneado (`actualizarFechaHoraPdfSolicitudFirmada` lanza `IllegalStateException` sin firmas) → `modelo.md` §"1. Estructura fija".
  Si se resube tras `BACK`, `CONTINUAR` la recalcula.
- `PENDIENTE_DOCUMENTO_ESCANEADO` lleva además su form genérico (solo `EXIT` y `avisoEstadoExpediente`).
- Título de `GUARDAR_DATOS`: «Siguiente» en el form `CREADOR`; «Presentar la solicitud» con `prompt` en el `TRAMITADOR`, que es quien presenta.

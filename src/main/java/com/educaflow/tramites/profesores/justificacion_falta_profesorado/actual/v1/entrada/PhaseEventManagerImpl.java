package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.entrada;

import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.*;
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.expedientes.db.repo.JustificacionFaltaProfesoradoV1Repository;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.JustificacionFaltaProfesoradoV1Util;
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.States;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;

import com.educaflow.tramites.actos.ControlAccesoActos;
import com.educaflow.tramites.actos.DocumentosExpediente;
import com.educaflow.tramites.actos.FirmaActos;
import com.educaflow.tramites.actos.RegistroActos;
import com.google.common.base.Preconditions;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.stream.Stream;


public class PhaseEventManagerImpl extends PhaseEventManager<JustificacionFaltaProfesoradoV1> {

    /**
     * El {@code campoFirma} del hueco de la firma en {@code documentospdf/solicitud.xml}. Es exactamente el que
     * la {@code <action-method>} de AutoFirma pasa a {@code firmarDocumentoEnCampo}, para que la firma caiga en
     * el mismo sitio se firme en el equipo del profesor o en el servidor.
     */
    private static final String CAMPO_FIRMA_SOLICITUD = "firmaSolicitante";

    private final JustificacionFaltaProfesoradoV1Repository repository;
    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Inject
    ControlAccesoActos controlAccesoActos;

    @Inject
    DocumentosExpediente documentosExpediente;

    @Inject
    FirmaActos firmaActos;

    @Inject
    RegistroActos registroActos;

    @Inject
    public PhaseEventManagerImpl(JustificacionFaltaProfesoradoV1Repository repository) {
        super(JustificacionFaltaProfesoradoV1.class);
        this.repository = repository;
    }



    @WhenEvent
    public void triggerDelete(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(justificacionFaltaProfesorado, "Solo puede borrar sus propias solicitudes");
    }

    @WhenEvent
    public void triggerContinuar(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        documentosExpediente.recibirSolicitudEscaneada(justificacionFaltaProfesorado);

        eventContext.updateState(States.Entrada.ENTRADA_DATOS);
    }

    @WhenEvent
    public void triggerGuardarDatos(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(justificacionFaltaProfesorado, "Solo puede modificar sus propias solicitudes");

        borrarPeriodoQueNoPideElTipoDeJornada(justificacionFaltaProfesorado);
        generarSolicitud(justificacionFaltaProfesorado);

        if (Boolean.TRUE.equals(original.getPresentadoEnPapel())) {
            registroActos.registrarEntradaSolicitud(justificacionFaltaProfesorado, Stream.ofNullable(justificacionFaltaProfesorado.getJustificante()).toList(), eventContext);
            eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
        } else {
            documentosExpediente.descartarSolicitudFirmada(justificacionFaltaProfesorado);
            eventContext.updateState(States.Entrada.PENDIENTE_PRESENTACION);
        }
    }

    private void borrarPeriodoQueNoPideElTipoDeJornada(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado) {
        if (JustificacionFaltaProfesoradoV1Util.necesitaFechaFin(justificacionFaltaProfesorado) == false) {
            justificacionFaltaProfesorado.setFechaFin(null);
        }
        if (JustificacionFaltaProfesoradoV1Util.necesitaHoraInicio(justificacionFaltaProfesorado) == false) {
            justificacionFaltaProfesorado.setHoraInicio(null);
        }
        if (JustificacionFaltaProfesoradoV1Util.necesitaHoraFin(justificacionFaltaProfesorado) == false) {
            justificacionFaltaProfesorado.setHoraFin(null);
        }
    }

    private void generarSolicitud(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado) {
        DocumentoPdf solicitudPdf = justificacionFaltaProfesorado.getDocumentoPdf(JustificacionFaltaProfesoradoV1.TipoDocumentoPdf.SOLICITUD);
        MetaFile justificante = justificacionFaltaProfesorado.getJustificante();
        if (justificante == null) {
            documentosExpediente.generarSolicitud(justificacionFaltaProfesorado, solicitudPdf);
        } else {
            documentosExpediente.generarSolicitudConJustificante(justificacionFaltaProfesorado, solicitudPdf, justificante);
        }
    }

    @WhenEvent
    public void triggerBack(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(justificacionFaltaProfesorado, "Solo puede volver atrás en sus propias solicitudes");

        if (ExpedienteUtil.getState(original) == States.Entrada.ENTRADA_DATOS) {
            Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
            eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
        } else {
            eventContext.updateState(States.Entrada.ENTRADA_DATOS);
        }
    }

    @WhenEvent
    public void triggerPresentar(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(justificacionFaltaProfesorado, "Solo puede presentar sus propias solicitudes");
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()) == false, "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        firmaActos.firmarSolicitud(justificacionFaltaProfesorado, CAMPO_FIRMA_SOLICITUD);
        registroActos.registrarEntradaSolicitud(justificacionFaltaProfesorado, Stream.ofNullable(justificacionFaltaProfesorado.getJustificante()).toList(), eventContext);
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    }

/***************************************************************************************/
/*************************************** Estados ***************************************/
/***************************************************************************************/

    @OnEnterState
    public void onEnterPendienteDocumentoEscaneado(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {

    }
    @OnEnterState
    public void onEnterEntradaDatos(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {

    }
    @OnEnterState
    public void onEnterPendientePresentacion(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {

    }

}

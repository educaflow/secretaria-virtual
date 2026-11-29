package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.entrada;

import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.expedientes.db.repo.AnulacionMatriculaCicloFormativoV1Repository;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;

import com.educaflow.tramites.actos.ControlAccesoActos;
import com.educaflow.tramites.actos.DocumentosExpediente;
import com.educaflow.tramites.actos.FirmaActos;
import com.educaflow.tramites.actos.RegistroActos;
import com.google.common.base.Preconditions;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;


public class PhaseEventManagerImpl extends PhaseEventManager<AnulacionMatriculaCicloFormativoV1> {

    // El campoFirma del hueco de la firma en documentospdf/solicitud.xml: el mismo nombre que la
    // <action-method> de AutoFirma de esta fase pasa a firmarDocumentoEnCampo.
    private static final String CAMPO_FIRMA_SOLICITUD = "firmaSolicitante";

    private final AnulacionMatriculaCicloFormativoV1Repository repository;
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
    public PhaseEventManagerImpl(AnulacionMatriculaCicloFormativoV1Repository repository) {
        super(AnulacionMatriculaCicloFormativoV1.class);
        this.repository = repository;
    }


    @WhenEvent
    public void triggerDelete(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(expediente, "Solo puede borrar sus propias solicitudes");
    }

    @WhenEvent
    public void triggerContinuar(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(expediente, "Solo puede modificar sus propias solicitudes");
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        documentosExpediente.recibirSolicitudEscaneada(expediente);

        eventContext.updateState(States.Entrada.ENTRADA_DATOS);
    }

    @WhenEvent
    public void triggerGuardarDatos(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(expediente, "Solo puede modificar sus propias solicitudes");

        DocumentoPdf solicitudPdf = expediente.getDocumentoPdf(AnulacionMatriculaCicloFormativoV1.TipoDocumentoPdf.SOLICITUD);
        documentosExpediente.generarSolicitud(expediente, solicitudPdf);

        if (Boolean.TRUE.equals(original.getPresentadoEnPapel())) {
            registroActos.registrarEntradaSolicitud(expediente, List.of(), eventContext);
            eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
        } else {
            documentosExpediente.descartarSolicitudFirmada(expediente);
            eventContext.updateState(States.Entrada.PENDIENTE_PRESENTACION);
        }
    }

    @WhenEvent
    public void triggerBack(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(expediente, "Solo puede volver atrás en sus propias solicitudes");

        if (ExpedienteUtil.getState(original) == States.Entrada.ENTRADA_DATOS) {
            Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()), "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
            eventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
        } else {
            eventContext.updateState(States.Entrada.ENTRADA_DATOS);
        }
    }

    @WhenEvent
    public void triggerPresentar(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigeSerElCreador(expediente, "Solo puede presentar sus propias solicitudes");
        Preconditions.checkState(Boolean.TRUE.equals(original.getPresentadoEnPapel()) == false, "El expediente %s (presentadoEnPapel=%s) no puede disparar este evento desde el estado '%s/%s'.", original.getNumeroExpediente(), original.getPresentadoEnPapel(), original.getCodePhase(), original.getCodeState());
        firmaActos.firmarSolicitud(expediente, CAMPO_FIRMA_SOLICITUD);
        registroActos.registrarEntradaSolicitud(expediente, List.of(), eventContext);
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    }


/***************************************************************************************/
/*************************************** Estados ***************************************/
/***************************************************************************************/

    @OnEnterState
    public void onEnterPendienteDocumentoEscaneado(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {

    }
    @OnEnterState
    public void onEnterEntradaDatos(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {

    }
    @OnEnterState
    public void onEnterPendientePresentacion(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {

    }

}

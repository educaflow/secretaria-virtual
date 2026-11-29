package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.resolucion;

import com.axelor.i18n.I18n;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.subsystem.expedientes.db.TipoResolucionJustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.expedientes.db.repo.JustificacionFaltaProfesoradoV1Repository;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.States;

import com.educaflow.tramites.actos.FirmaActos;
import com.educaflow.tramites.actos.RegistroActos;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;


public class PhaseEventManagerImpl extends PhaseEventManager<JustificacionFaltaProfesoradoV1> {

    /** El {@code campoFirma} del hueco de la firma del director en {@code documentospdf/resolucion.xml}. */
    private static final String CAMPO_FIRMA_RESOLUCION = "firmaDirector";

    private final JustificacionFaltaProfesoradoV1Repository repository;
    protected final Logger log = LoggerFactory.getLogger(getClass());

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
    public void triggerResolver(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        TipoResolucionJustificacionFaltaProfesoradoV1 tipoResolucion = justificacionFaltaProfesorado.getTipoResolucion();

        switch (tipoResolucion) {
            case ACEPTAR -> aceptar(justificacionFaltaProfesorado, eventContext);
            case RECHAZAR -> rechazar(justificacionFaltaProfesorado, eventContext);
            case DEVOLVER -> devolver(justificacionFaltaProfesorado, eventContext);
            case null -> throw new IllegalArgumentException("Tipo de resolución no reconocido: " + tipoResolucion);
        }
    }

    private void aceptar(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) throws BusinessException {
        emitirResolucion(justificacionFaltaProfesorado, eventContext);
        eventContext.updateState(States.Resolucion.ACEPTADO);

        justificacionFaltaProfesorado.setMotivoRechazo(null);
        justificacionFaltaProfesorado.setMotivoDevolucion(null);
    }

    private void rechazar(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) throws BusinessException {
        emitirResolucion(justificacionFaltaProfesorado, eventContext);
        eventContext.updateState(States.Resolucion.RECHAZADO);

        justificacionFaltaProfesorado.setMotivoDevolucion(null);
    }

    private void devolver(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {
        String motivoDevolucion = justificacionFaltaProfesorado.getMotivoDevolucion();

        ExpedienteNotasUtil.addNote(justificacionFaltaProfesorado, I18n.get("Devolución a jefatura por: %s").formatted(motivoDevolucion));
        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);

        justificacionFaltaProfesorado.setTipoResolucion(null);
        justificacionFaltaProfesorado.setMotivoRechazo(null);
        justificacionFaltaProfesorado.setMotivoDevolucion(null);
    }

    private void emitirResolucion(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) throws BusinessException {
        DocumentoPdf resolucion = justificacionFaltaProfesorado.getDocumentoPdf(JustificacionFaltaProfesoradoV1.TipoDocumentoPdf.RESOLUCION);
        firmaActos.firmarResolucionConCertificadoDelCargo(justificacionFaltaProfesorado, resolucion, CargoCodigo.DIRECTOR, CAMPO_FIRMA_RESOLUCION);
        registroActos.registrarSalidaResolucion(justificacionFaltaProfesorado, Optional.ofNullable(justificacionFaltaProfesorado.getJustificante()).stream().toList(), eventContext);
    }


/***************************************************************************************/
/*************************************** Estados ***************************************/
/***************************************************************************************/

    @OnEnterState
    public void onEnterPendienteResolucion(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {

    }
    @OnEnterState
    public void onEnterAceptado(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {

    }
    @OnEnterState
    public void onEnterRechazado(JustificacionFaltaProfesoradoV1 justificacionFaltaProfesorado, EventContext eventContext) {

    }

}

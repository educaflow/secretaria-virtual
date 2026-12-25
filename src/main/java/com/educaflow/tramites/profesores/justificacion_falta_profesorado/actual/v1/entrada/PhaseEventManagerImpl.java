package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.entrada;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<JustificacionFaltaProfesoradoV1> {

    public PhaseEventManagerImpl() {
        super(JustificacionFaltaProfesoradoV1.class);
    }

    @WhenEvent
    public void triggerDelete(JustificacionFaltaProfesoradoV1 expediente, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DELETE", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerContinuar(JustificacionFaltaProfesoradoV1 expediente, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "CONTINUAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerBack(JustificacionFaltaProfesoradoV1 expediente, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerGuardarDatos(JustificacionFaltaProfesoradoV1 expediente, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "GUARDAR_DATOS", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerPresentar(JustificacionFaltaProfesoradoV1 expediente, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "PRESENTAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteDocumentoEscaneado(JustificacionFaltaProfesoradoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterEntradaDatos(JustificacionFaltaProfesoradoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendientePresentacion(JustificacionFaltaProfesoradoV1 expediente, EventContext eventContext) {
    }

}

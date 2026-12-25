package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.resolucion;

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
    public void triggerResolver(JustificacionFaltaProfesoradoV1 expediente, JustificacionFaltaProfesoradoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "RESOLVER", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteResolucion(JustificacionFaltaProfesoradoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterAceptado(JustificacionFaltaProfesoradoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterRechazado(JustificacionFaltaProfesoradoV1 expediente, EventContext eventContext) {
    }

}

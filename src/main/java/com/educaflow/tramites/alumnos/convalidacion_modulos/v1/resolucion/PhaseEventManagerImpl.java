package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.resolucion;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ConvalidacionModulosV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.convalidacion_modulos.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<ConvalidacionModulosV1> {

    public PhaseEventManagerImpl() {
        super(ConvalidacionModulosV1.class);
    }

    @WhenEvent
    public void triggerResolver(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "RESOLVER", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDesistir(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "DESISTIR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteResolucion(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterEstimada(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterDesestimada(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterInadmitida(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterDesistida(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

}

package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.instruccion;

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
    public void triggerInformar(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INSTRUCCION", "INFORMAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerReasignar(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INSTRUCCION", "REASIGNAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDesistir(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INSTRUCCION", "DESISTIR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerIncorporarRespuesta(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INSTRUCCION", "INCORPORAR_RESPUESTA", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteInforme(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteOrganismo(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

}

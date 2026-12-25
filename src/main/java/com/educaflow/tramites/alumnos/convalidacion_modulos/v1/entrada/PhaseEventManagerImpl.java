package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.entrada;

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
    public void triggerDelete(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DELETE", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerContinuar(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "CONTINUAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDarPorDesistida(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DAR_POR_DESISTIDA", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerBack(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerGuardarDatos(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "GUARDAR_DATOS", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerPresentar(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "PRESENTAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteDocumentoEscaneado(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterEntradaDatos(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendientePresentacion(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

}

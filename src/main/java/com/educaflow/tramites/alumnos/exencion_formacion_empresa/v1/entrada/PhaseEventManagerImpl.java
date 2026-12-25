package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.entrada;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<ExencionFormacionEmpresaV1> {

    public PhaseEventManagerImpl() {
        super(ExencionFormacionEmpresaV1.class);
    }

    @WhenEvent
    public void triggerDelete(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DELETE", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerGuardarDatos(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "GUARDAR_DATOS", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDarPorDesistida(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DAR_POR_DESISTIDA", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerBack(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerPresentar(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "PRESENTAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterEntradaDatos(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendientePresentacion(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

}

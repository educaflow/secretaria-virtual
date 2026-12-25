package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.resolucion;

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
    public void triggerDevolverInforme(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "DEVOLVER_INFORME", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerResolver(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "RESOLVER", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteResolucion(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

}

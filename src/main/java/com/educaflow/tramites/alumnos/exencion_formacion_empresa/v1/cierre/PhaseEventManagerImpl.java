package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.cierre;

import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<ExencionFormacionEmpresaV1> {

    public PhaseEventManagerImpl() {
        super(ExencionFormacionEmpresaV1.class);
    }

    @OnEnterState
    public void onEnterExencionTotal(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterExencionParcial(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterDenegada(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterInadmitida(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterDesistida(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

}

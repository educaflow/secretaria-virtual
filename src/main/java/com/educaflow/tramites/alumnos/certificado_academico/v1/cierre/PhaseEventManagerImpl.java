package com.educaflow.tramites.alumnos.certificado_academico.v1.cierre;

import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<CertificadoAcademicoV1> {

    public PhaseEventManagerImpl() {
        super(CertificadoAcademicoV1.class);
    }

    @OnEnterState
    public void onEnterEmitido(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterSinPagar(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

}

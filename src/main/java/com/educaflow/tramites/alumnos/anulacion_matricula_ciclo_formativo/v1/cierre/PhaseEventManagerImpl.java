package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.cierre;

import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<AnulacionMatriculaCicloFormativoV1> {

    public PhaseEventManagerImpl() {
        super(AnulacionMatriculaCicloFormativoV1.class);
    }

    @OnEnterState
    public void onEnterAceptada(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterRechazada(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

}

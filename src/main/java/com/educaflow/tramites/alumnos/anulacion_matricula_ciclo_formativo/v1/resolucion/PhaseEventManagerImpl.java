package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.resolucion;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<AnulacionMatriculaCicloFormativoV1> {

    public PhaseEventManagerImpl() {
        super(AnulacionMatriculaCicloFormativoV1.class);
    }

    @WhenEvent
    public void triggerBack(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerResolver(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("RESOLUCION", "RESOLVER", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteResolucion(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

}

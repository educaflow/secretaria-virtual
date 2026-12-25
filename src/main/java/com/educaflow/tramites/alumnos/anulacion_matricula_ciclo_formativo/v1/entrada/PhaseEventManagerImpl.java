package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.entrada;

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
    public void triggerDelete(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DELETE", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerContinuar(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "CONTINUAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerBack(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerGuardarDatos(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "GUARDAR_DATOS", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerPresentar(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "PRESENTAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteDocumentoEscaneado(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterEntradaDatos(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendientePresentacion(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

}

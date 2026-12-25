package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.firma;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<AnulacionMatriculaCicloFormativoV1> implements TareaFirmaNotifier {

    public PhaseEventManagerImpl() {
        super(AnulacionMatriculaCicloFormativoV1.class);
    }

    @WhenEvent
    public void triggerFirmar(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("FIRMA", "FIRMAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerRechazarFirma(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("FIRMA", "RECHAZAR_FIRMA", expediente, original, eventContext);
    }

    @Override
    public void notify(TareaFirma tareaFirma, Object callBackData) {
        Tramite.INSTANCE.recibeLaFirma(tareaFirma, callBackData);
    }

    @OnEnterState
    public void onEnterPendienteFirmaSecretario(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteFirmaDirector(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {
    }

}

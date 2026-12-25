package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class InitialEventManagerImpl implements InitialEventManager<AnulacionMatriculaCicloFormativoV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext<AnulacionMatriculaCicloFormativoV1> initialEventContext) throws BusinessException {
        Tramite.INSTANCE.alta(initialEventContext);
    }

}

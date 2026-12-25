package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class InitialEventManagerImpl implements InitialEventManager<JustificacionFaltaProfesoradoV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext<JustificacionFaltaProfesoradoV1> initialEventContext) throws BusinessException {
        Tramite.INSTANCE.alta(initialEventContext);
    }

}

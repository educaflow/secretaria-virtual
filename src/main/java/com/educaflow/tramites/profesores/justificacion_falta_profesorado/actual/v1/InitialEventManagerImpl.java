package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1;

import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;


public class InitialEventManagerImpl implements InitialEventManager<JustificacionFaltaProfesoradoV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext<JustificacionFaltaProfesoradoV1> initialEventContext) throws BusinessException {
        // En papel se empieza adjuntando la solicitud escaneada y después se copian sus datos.
        if (Boolean.TRUE.equals(initialEventContext.getExpediente().getPresentadoEnPapel())) {
            initialEventContext.updateState(States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO);
        } else {
            initialEventContext.updateState(States.Entrada.ENTRADA_DATOS);
        }
    }

}

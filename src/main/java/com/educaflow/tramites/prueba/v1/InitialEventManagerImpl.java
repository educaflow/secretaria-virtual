package com.educaflow.tramites.prueba.v1;

import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;
import com.educaflow.subsystem.expedientes.db.PruebaV1;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;


public class InitialEventManagerImpl implements InitialEventManager<PruebaV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext initialEventContext) throws BusinessException {

        initialEventContext.updateState(States.Recepcion.ENTRADA_DATOS);
    }

}

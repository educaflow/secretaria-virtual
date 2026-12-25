package com.educaflow.tramites.alumnos.convalidacion_modulos.v1;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ConvalidacionModulosV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class InitialEventManagerImpl implements InitialEventManager<ConvalidacionModulosV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext<ConvalidacionModulosV1> initialEventContext) throws BusinessException {
        Tramite.INSTANCE.alta(initialEventContext);
    }

}

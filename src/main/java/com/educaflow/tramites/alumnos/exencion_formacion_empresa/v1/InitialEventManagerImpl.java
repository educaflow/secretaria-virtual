package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class InitialEventManagerImpl implements InitialEventManager<ExencionFormacionEmpresaV1> {

    @Override
    public void triggerInitialEvent(InitialEventContext<ExencionFormacionEmpresaV1> initialEventContext) throws BusinessException {
        Tramite.INSTANCE.alta(initialEventContext);
    }

}

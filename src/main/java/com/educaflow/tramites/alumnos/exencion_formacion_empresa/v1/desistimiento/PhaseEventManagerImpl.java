package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.desistimiento;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<ExencionFormacionEmpresaV1> {

    public PhaseEventManagerImpl() {
        super(ExencionFormacionEmpresaV1.class);
    }

    @WhenEvent
    public void triggerBack(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("DESISTIMIENTO", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerFirmarDesistimiento(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("DESISTIMIENTO", "FIRMAR_DESISTIMIENTO", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerRetomar(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("DESISTIMIENTO", "RETOMAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteFirmaDesistimiento(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

}

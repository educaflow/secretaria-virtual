package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.informe;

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
    public void triggerEmitirInforme(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INFORME", "EMITIR_INFORME", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerReasignar(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INFORME", "REASIGNAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDesistir(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INFORME", "DESISTIR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerBack(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INFORME", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerFirmarInforme(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INFORME", "FIRMAR_INFORME", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerRetomar(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("INFORME", "RETOMAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteInforme(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteFirmaInforme(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

}

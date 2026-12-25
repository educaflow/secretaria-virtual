package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.verificacion;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<ExencionFormacionEmpresaV1> implements TareaFirmaNotifier {

    public PhaseEventManagerImpl() {
        super(ExencionFormacionEmpresaV1.class);
    }

    @WhenEvent
    public void triggerVerificar(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "VERIFICAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDesistir(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "DESISTIR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerFirmar(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "FIRMAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerRechazarFirma(ExencionFormacionEmpresaV1 expediente, ExencionFormacionEmpresaV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "RECHAZAR_FIRMA", expediente, original, eventContext);
    }

    @Override
    public void notify(TareaFirma tareaFirma, Object callBackData) {
        Tramite.INSTANCE.recibeLaFirma(tareaFirma, callBackData);
    }

    @OnEnterState
    public void onEnterPendienteVerificacion(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteFirmaInadmision(ExencionFormacionEmpresaV1 expediente, EventContext eventContext) {
    }

}

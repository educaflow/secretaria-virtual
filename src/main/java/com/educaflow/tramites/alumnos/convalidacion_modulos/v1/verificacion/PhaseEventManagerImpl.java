package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.verificacion;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ConvalidacionModulosV1;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.convalidacion_modulos.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<ConvalidacionModulosV1> implements TareaFirmaNotifier {

    public PhaseEventManagerImpl() {
        super(ConvalidacionModulosV1.class);
    }

    @WhenEvent
    public void triggerVerificar(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "VERIFICAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerInadmitir(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "INADMITIR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerDesistir(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "DESISTIR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerFirmar(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "FIRMAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerRechazarFirma(ConvalidacionModulosV1 expediente, ConvalidacionModulosV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "RECHAZAR_FIRMA", expediente, original, eventContext);
    }

    @Override
    public void notify(TareaFirma tareaFirma, Object callBackData) {
        Tramite.INSTANCE.recibeLaFirma(tareaFirma, callBackData);
    }

    @OnEnterState
    public void onEnterPendienteVerificacion(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteFirmaInadmision(ConvalidacionModulosV1 expediente, EventContext eventContext) {
    }

}

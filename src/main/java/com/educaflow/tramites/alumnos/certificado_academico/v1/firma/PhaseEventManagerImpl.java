package com.educaflow.tramites.alumnos.certificado_academico.v1.firma;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<CertificadoAcademicoV1> implements TareaFirmaNotifier {

    public PhaseEventManagerImpl() {
        super(CertificadoAcademicoV1.class);
    }

    @WhenEvent
    public void triggerFirmar(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("FIRMA", "FIRMAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerRechazarFirma(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("FIRMA", "RECHAZAR_FIRMA", expediente, original, eventContext);
    }

    @Override
    public void notify(TareaFirma tareaFirma, Object callBackData) {
        Tramite.INSTANCE.recibeLaFirma(tareaFirma, callBackData);
    }

    @OnEnterState
    public void onEnterPendienteFirmaSecretario(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteVistoBuenoDirector(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

}

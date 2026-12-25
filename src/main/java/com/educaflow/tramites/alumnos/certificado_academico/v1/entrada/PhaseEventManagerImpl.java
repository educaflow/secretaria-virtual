package com.educaflow.tramites.alumnos.certificado_academico.v1.entrada;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite;

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
public class PhaseEventManagerImpl extends PhaseEventManager<CertificadoAcademicoV1> {

    public PhaseEventManagerImpl() {
        super(CertificadoAcademicoV1.class);
    }

    @WhenEvent
    public void triggerDelete(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "DELETE", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerContinuar(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "CONTINUAR", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerBack(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "BACK", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerGuardarDatos(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "GUARDAR_DATOS", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerPresentar(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("ENTRADA", "PRESENTAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendienteDocumentoEscaneado(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterEntradaDatos(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendientePresentacion(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

}

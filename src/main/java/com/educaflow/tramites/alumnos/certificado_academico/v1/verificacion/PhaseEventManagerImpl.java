package com.educaflow.tramites.alumnos.certificado_academico.v1.verificacion;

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
    public void triggerAportarPago(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "APORTAR_PAGO", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerCerrarSinPago(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "CERRAR_SIN_PAGO", expediente, original, eventContext);
    }

    @WhenEvent
    public void triggerVerificar(CertificadoAcademicoV1 expediente, CertificadoAcademicoV1 original, EventContext eventContext) throws BusinessException {
        Tramite.INSTANCE.atiende("VERIFICACION", "VERIFICAR", expediente, original, eventContext);
    }

    @OnEnterState
    public void onEnterPendientePago(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

    @OnEnterState
    public void onEnterPendienteVerificacion(CertificadoAcademicoV1 expediente, EventContext eventContext) {
    }

}

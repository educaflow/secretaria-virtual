package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.resolucion;

import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.expedientes.db.TipoResolucionAnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.expedientes.db.repo.AnulacionMatriculaCicloFormativoV1Repository;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.AnulacionMatriculaCicloFormativoV1Util;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States;

import com.educaflow.tramites.actos.ControlAccesoActos;
import com.educaflow.tramites.actos.DocumentosExpediente;
import com.educaflow.tramites.actos.TareaFirmaActos;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class PhaseEventManagerImpl extends PhaseEventManager<AnulacionMatriculaCicloFormativoV1> {

    private final AnulacionMatriculaCicloFormativoV1Repository repository;
    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Inject
    ControlAccesoActos controlAccesoActos;

    @Inject
    DocumentosExpediente documentosExpediente;

    @Inject
    TareaFirmaActos tareaFirmaActos;

    @Inject
    public PhaseEventManagerImpl(AnulacionMatriculaCicloFormativoV1Repository repository) {
        super(AnulacionMatriculaCicloFormativoV1.class);
        this.repository = repository;
    }


    @WhenEvent
    public void triggerBack(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigePertenecerAlCentroDelExpediente(expediente, "Solo puede resolver solicitudes de su propio centro");
        controlAccesoActos.exigeOstentarElPerfilDelEstado(expediente, "Solo la secretaría del centro puede resolver esta solicitud");

        eventContext.updateState(States.Verificacion.PENDIENTE_VERIFICACION);
    }

    @WhenEvent
    public void triggerResolver(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        controlAccesoActos.exigePertenecerAlCentroDelExpediente(expediente, "Solo puede resolver solicitudes de su propio centro");
        controlAccesoActos.exigeOstentarElPerfilDelEstado(expediente, "Solo la secretaría del centro puede resolver esta solicitud");
        tareaFirmaActos.exigeCargoCubierto(expediente, CargoCodigo.SECRETARIO);
        // El director no firma hasta que firme el secretario, pero se exige ya: si faltara, el evento fallaría
        // al firmar el secretario en su bandeja, con la resolución ya puesta a firmar.
        tareaFirmaActos.exigeCargoCubierto(expediente, CargoCodigo.DIRECTOR);

        if (expediente.getTipoResolucion() != TipoResolucionAnulacionMatriculaCicloFormativoV1.RECHAZAR) {
            expediente.setMotivoRechazo(null);
        }
        DocumentoPdf resolucionPdf = expediente.getDocumentoPdf(AnulacionMatriculaCicloFormativoV1.TipoDocumentoPdf.RESOLUCION);
        documentosExpediente.generarResolucion(expediente, resolucionPdf);

        tareaFirmaActos.ponerResolucionAFirmar(expediente, CargoCodigo.SECRETARIO, AnulacionMatriculaCicloFormativoV1Util.CAMPO_FIRMA_SECRETARIO, AnulacionMatriculaCicloFormativoV1Util.getAsuntoFirmaResolucion(expediente), AnulacionMatriculaCicloFormativoV1Util.NOTIFIER_FIRMA_RESOLUCION);

        eventContext.updateState(States.Firma.PENDIENTE_FIRMA_SECRETARIO);
    }


/***************************************************************************************/
/*************************************** Estados ***************************************/
/***************************************************************************************/

    @OnEnterState
    public void onEnterPendienteResolucion(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {

    }

}

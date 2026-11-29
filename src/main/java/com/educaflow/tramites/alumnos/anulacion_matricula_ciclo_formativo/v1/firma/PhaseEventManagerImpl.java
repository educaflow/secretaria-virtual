package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.firma;

import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.expedientes.db.TipoResolucionAnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.expedientes.db.repo.AnulacionMatriculaCicloFormativoV1Repository;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.OnEnterState;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.WhenEvent;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.AnulacionMatriculaCicloFormativoV1Util;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States;

import com.educaflow.tramites.actos.DocumentosExpediente;
import com.educaflow.tramites.actos.RegistroActos;
import com.educaflow.tramites.actos.TareaFirmaActos;
import com.google.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;


public class PhaseEventManagerImpl extends PhaseEventManager<AnulacionMatriculaCicloFormativoV1> implements TareaFirmaNotifier {

    // Los dos eventos de sistema (systemEvents) de PENDIENTE_FIRMA_SECRETARIO y PENDIENTE_FIRMA_DIRECTOR.
    private static final String EVENTO_FIRMAR = "FIRMAR";
    private static final String EVENTO_RECHAZAR_FIRMA = "RECHAZAR_FIRMA";

    private final AnulacionMatriculaCicloFormativoV1Repository repository;
    protected final Logger log = LoggerFactory.getLogger(getClass());

    @Inject
    DocumentosExpediente documentosExpediente;

    @Inject
    RegistroActos registroActos;

    @Inject
    TareaFirmaActos tareaFirmaActos;

    @Inject
    public PhaseEventManagerImpl(AnulacionMatriculaCicloFormativoV1Repository repository) {
        super(AnulacionMatriculaCicloFormativoV1.class);
        this.repository = repository;
    }


    @WhenEvent
    public void triggerFirmar(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        State estado = ExpedienteUtil.getState(original);

        switch (estado) {
            case States.Firma.PENDIENTE_FIRMA_SECRETARIO -> {
                tareaFirmaActos.exigeCargoCubierto(expediente, CargoCodigo.DIRECTOR);
                documentosExpediente.tomarResolucionFirmadaComoBorrador(expediente);
                tareaFirmaActos.ponerResolucionAFirmar(expediente, CargoCodigo.DIRECTOR, AnulacionMatriculaCicloFormativoV1Util.CAMPO_FIRMA_DIRECTOR, AnulacionMatriculaCicloFormativoV1Util.getAsuntoFirmaResolucion(expediente), PhaseEventManagerImpl.class);

                eventContext.updateState(States.Firma.PENDIENTE_FIRMA_DIRECTOR);
            }
            case States.Firma.PENDIENTE_FIRMA_DIRECTOR -> {
                documentosExpediente.recogerResolucionFirmada(expediente);
                registroActos.registrarSalidaResolucion(expediente, List.of(), eventContext);
                documentosExpediente.descartarResolucion(expediente);

                TipoResolucionAnulacionMatriculaCicloFormativoV1 tipoResolucion = expediente.getTipoResolucion();
                switch (tipoResolucion) {
                    case ACEPTAR -> eventContext.updateState(States.Cierre.ACEPTADA);
                    case RECHAZAR -> eventContext.updateState(States.Cierre.RECHAZADA);
                    case null -> throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene tipo de resolución");
                }
            }
            default -> throw new IllegalStateException("El evento " + EVENTO_FIRMAR + " no se espera en el estado '" + estado.getPhase().getCode() + "/" + estado.getCode() + "' del expediente " + expediente.getNumeroExpediente());
        }
    }

    @WhenEvent
    public void triggerRechazarFirma(AnulacionMatriculaCicloFormativoV1 expediente, AnulacionMatriculaCicloFormativoV1 original, EventContext eventContext) throws BusinessException {
        documentosExpediente.descartarResolucion(expediente);

        eventContext.updateState(States.Resolucion.PENDIENTE_RESOLUCION);
    }

    @Override
    public void notify(TareaFirma tareaFirma, Object callBackData) {
        tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, callBackData, repository, EVENTO_FIRMAR, EVENTO_RECHAZAR_FIRMA);
    }


/***************************************************************************************/
/*************************************** Estados ***************************************/
/***************************************************************************************/

    @OnEnterState
    public void onEnterPendienteFirmaSecretario(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {

    }

    @OnEnterState
    public void onEnterPendienteFirmaDirector(AnulacionMatriculaCicloFormativoV1 expediente, EventContext eventContext) {

    }

}

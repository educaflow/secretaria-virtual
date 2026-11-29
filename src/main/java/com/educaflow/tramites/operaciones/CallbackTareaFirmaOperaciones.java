package com.educaflow.tramites.operaciones;

import com.axelor.db.JpaRepository;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.tramitador.service.TramitadorService;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;
import com.google.inject.Inject;

import java.util.Map;

public class CallbackTareaFirmaOperaciones {

    @Inject
    private ModelServiceFactory modelServiceFactory;

    @Inject
    private TramitadorService tramitadorService;


    public <E extends Expediente> E getExpediente(TareaFirma tareaFirma, ReferenciaEstadoExpediente referenciaEstadoExpediente, JpaRepository<E> repository) {
        E expediente = repository.find(referenciaEstadoExpediente.getIdExpediente());
        if (expediente == null) {
            throw new IllegalStateException("No existe el expediente id=" + referenciaEstadoExpediente.getIdExpediente() + " de la tarea de firma id=" + tareaFirma.getId());
        }

        return expediente;
    }

    /**
     * Lo que el evento de sistema necesita de la tarea de firma, con la forma del {@code requestData} de una
     * petición: cada referencia es un mapa con su id. Solo entra en el expediente lo que declara el validador
     * de ese evento.
     */
    public Map<String, Object> getRequestData(TareaFirma tareaFirma, String nombreCampoDocumento) {
        return switch (tareaFirma.getEstadoTareaFirma()) {
            case FIRMADO -> Map.of(nombreCampoDocumento, Map.of("id", tareaFirma.getDocumentosFirma().getFirst().getDocumentoFirmado().getId()));
            case RECHAZADO -> Map.of();
            case PENDIENTE, ERRONEA -> throw new IllegalStateException("La tarea de firma id=" + tareaFirma.getId() + " no está ni firmada ni rechazada: " + tareaFirma.getEstadoTareaFirma());
        };
    }

    /** El EventContext lleva el uidEstado de cuando se puso a firmar, como la pantalla, para que el tramitador rechace la firma si el expediente ya ha seguido adelante. */
    public void dispararEvento(Expediente expediente, String uidEstado, String nombreEvento, Map<String, Object> requestData) {
        EventContext eventContext = new EventContext(expediente, ExpedienteUtil.getState(expediente).getProfile(), uidEstado, modelServiceFactory);

        try {
            tramitadorService.triggerEvent(expediente, nombreEvento, requestData, eventContext);
        } catch (BusinessException ex) {
            throw new IllegalStateException("No se ha podido disparar el evento " + nombreEvento + " del expediente " + expediente.getNumeroExpediente() + ": " + ex.getBusinessMessages(), ex);
        }
    }

}

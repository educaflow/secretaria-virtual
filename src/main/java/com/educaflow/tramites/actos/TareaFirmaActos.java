package com.educaflow.tramites.actos;

import com.axelor.auth.db.User;
import com.axelor.auth.service.UserService;
import com.axelor.db.JpaRepository;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.educaflow.base.util.TextUtil;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil;
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaInsertDTO;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.firmas.service.TareaFirmaService;
import com.educaflow.tramites.operaciones.CallbackTareaFirmaOperaciones;
import com.educaflow.tramites.operaciones.ReferenciaEstadoExpediente;
import com.google.inject.Inject;

import java.util.List;
import java.util.Map;

/** Es la única clase de {@code actos} que depende de {@code subsystem/firmas}. */
public class TareaFirmaActos {

    // El campo de ExpedienteResoluble en el que el evento de sistema recibe el documento firmado de la tarea.
    private static final String CAMPO_RESOLUCION_FIRMADA = "pdfResolucionFirmada";

    @Inject
    private ModelServiceFactory modelServiceFactory;

    @Inject
    private CallbackTareaFirmaOperaciones callbackTareaFirmaOperaciones;


    /** Es un error de configuración del centro, no del usuario: se exige antes de empezar el circuito, porque si no fallaría a mitad, con la resolución ya puesta a firmar. */
    public void exigeCargoCubierto(Expediente expediente, CargoCodigo cargo) {
        getUsuarioDelCargo(expediente, cargo);
    }

    /** Cuando firme o rechace, el subsistema de firmas llama al {@code notify} del {@code notifier}, que acaba en {@link #atenderResultadoDeLaTareaDeFirma}. */
    public void ponerResolucionAFirmar(ExpedienteResoluble expediente, CargoCodigo cargoFirmante, String nombreCampoFirma, String asunto, Class<? extends TareaFirmaNotifier> notifier) {
        User firmante = getUsuarioDelCargo(expediente, cargoFirmante);
        TareaFirmaService tareaFirmaService = (TareaFirmaService) modelServiceFactory.resolve(TareaFirma.class);

        tareaFirmaService.insert(new TareaFirmaInsertDTO(firmante, expediente.getCentro(), List.of(expediente.getPdfResolucion()), asunto, nombreCampoFirma, notifier, ReferenciaEstadoExpediente.of(expediente)));
    }

    /**
     * Adaptador del callback de {@code subsystem/firmas}, no un acto: es el cuerpo entero del {@code notify} del tipo, que recibe la tarea y el
     * {@code callBackData} del dispositivo y los convierte en el evento de sistema del expediente.
     */
    public <E extends Expediente> void atenderResultadoDeLaTareaDeFirma(TareaFirma tareaFirma, Object callBackData, JpaRepository<E> repository, String eventoFirmado, String eventoRechazado) {
        ReferenciaEstadoExpediente referenciaEstadoExpediente = (ReferenciaEstadoExpediente) callBackData;
        E expediente = callbackTareaFirmaOperaciones.getExpediente(tareaFirma, referenciaEstadoExpediente, repository);
        String evento = getEventoDeSistema(tareaFirma, eventoFirmado, eventoRechazado);
        Map<String, Object> requestData = callbackTareaFirmaOperaciones.getRequestData(tareaFirma, CAMPO_RESOLUCION_FIRMADA);

        if (tareaFirma.getEstadoTareaFirma() == EstadoTareaFirma.RECHAZADO) {
            ExpedienteNotasUtil.addNote(expediente, I18n.get("Rechazo firmar la resolución: %s").formatted(getMotivoRechazoFirma(tareaFirma)));
        }

        callbackTareaFirmaOperaciones.dispararEvento(expediente, referenciaEstadoExpediente.getUidEstado(), evento, requestData);
    }


    /****************************************************************************/
    /***************************** Métodos privados *****************************/
    /****************************************************************************/

    private User getUsuarioDelCargo(Expediente expediente, CargoCodigo cargo) {
        UserService userService = (UserService) modelServiceFactory.resolve(User.class);

        return userService.getByCentroAndCargo(expediente.getCentro(), cargo);
    }

    private String getEventoDeSistema(TareaFirma tareaFirma, String eventoFirmado, String eventoRechazado) {
        return switch (tareaFirma.getEstadoTareaFirma()) {
            case FIRMADO -> eventoFirmado;
            case RECHAZADO -> eventoRechazado;
            case PENDIENTE, ERRONEA -> throw new IllegalStateException("La tarea de firma id=" + tareaFirma.getId() + " no está ni firmada ni rechazada: " + tareaFirma.getEstadoTareaFirma());
        };
    }

    private String getMotivoRechazoFirma(TareaFirma tareaFirma) {
        String motivoRechazoFirma = tareaFirma.getMotivoRechazo();
        if (TextUtil.isNullOrBlank(motivoRechazoFirma)) {
            motivoRechazoFirma = I18n.get("Se ha rechazado firmar la resolución sin indicar el motivo");
        }

        return motivoRechazoFirma;
    }

}

package com.educaflow.tramites.shared.registro;

import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.subsystem.registroentradasalida.db.RegistroEntrada;
import com.educaflow.subsystem.registroentradasalida.db.RegistroSalida;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.tramites.shared.notificaciones.NotificacionesExpedienteHelper;
import com.google.inject.Inject;

import java.util.List;

public class RegistroEntradaSalidaExpedienteHelper {

    @Inject
    private NotificacionesExpedienteHelper notificacionesExpedienteHelper;


    public void registroEntradaSolicitudYNotificar(ExpedienteResoluble expediente, List<MetaFile> anexos, EventContext eventContext) throws BusinessException {
        RegistroEntrada registroEntrada = eventContext.createRegistroEntrada(expediente.getPdfSolicitudFirmada(), anexos);
        expediente.setPdfJustificanteRegistroEntrada(registroEntrada.getDocumentoResguardoPresentacion());
        expediente.setFechaHoraPdfJustificanteRegistroEntrada(registroEntrada.getFecha());
        notificacionesExpedienteHelper.notificarRegistroEntrada(expediente, registroEntrada);

        expediente.setResultadoVerificacion(null);
        expediente.setTextoSubsanacion(null);
    }


    public void registroSalidaResolucionYNotificar(ExpedienteResoluble expediente, List<MetaFile> anexos, EventContext eventContext) throws BusinessException {
        RegistroSalida registroSalida = eventContext.createRegistroSalida(expediente.getPdfResolucionFirmada(), anexos);
        expediente.setPdfResolucionFirmadaRegistroSalida(registroSalida.getDocumento());
        expediente.setFechaHoraPdfResolucionFirmadaRegistroSalida(registroSalida.getFecha());
        notificacionesExpedienteHelper.notificarRegistroSalida(expediente, registroSalida);
    }
}

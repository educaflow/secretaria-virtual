package com.educaflow.tramites.actos;

import com.axelor.meta.db.MetaFile;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.subsystem.registroentradasalida.db.RegistroEntrada;
import com.educaflow.subsystem.registroentradasalida.db.RegistroSalida;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.google.inject.Inject;

import java.util.List;

public class RegistroActos {

    @Inject
    private NotificacionActos notificacionActos;


    public void registrarEntradaSolicitud(ExpedienteResoluble expediente, List<MetaFile> anexos, EventContext eventContext) {
        RegistroEntrada registroEntrada = eventContext.createRegistroEntrada(expediente.getPdfSolicitudFirmada(), anexos);
        expediente.setPdfJustificanteRegistroEntrada(registroEntrada.getDocumentoResguardoPresentacion());
        expediente.setFechaHoraPdfJustificanteRegistroEntrada(registroEntrada.getFecha());
        notificacionActos.notificarRegistroEntrada(expediente, registroEntrada);

        expediente.setResultadoVerificacion(null);
        expediente.setTextoSubsanacion(null);
    }

    public void registrarSalidaResolucion(ExpedienteResoluble expediente, List<MetaFile> anexos, EventContext eventContext) {
        RegistroSalida registroSalida = eventContext.createRegistroSalida(expediente.getPdfResolucionFirmada(), anexos);
        expediente.setPdfResolucionFirmadaRegistroSalida(registroSalida.getDocumento());
        expediente.setFechaHoraPdfResolucionFirmadaRegistroSalida(registroSalida.getFecha());
        notificacionActos.notificarRegistroSalida(expediente, registroSalida);
    }

}

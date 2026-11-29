package com.educaflow.tramites.actos;

import com.educaflow.base.util.Convert;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.google.inject.Inject;

import java.time.LocalDate;

public class VerificacionActos {

    @Inject
    private NotificacionActos notificacionActos;


    public void darPorCorrecta(ExpedienteResoluble expediente) {
        expediente.setFechaVerificacion(LocalDate.now(Convert.defaultZoneId));
        expediente.setTextoSubsanacion(null);
    }

    public void pedirSubsanacion(ExpedienteResoluble expediente) {
        expediente.setFechaVerificacion(LocalDate.now(Convert.defaultZoneId));
        notificacionActos.notificarSubsanacion(expediente, expediente.getTextoSubsanacion());
    }

}

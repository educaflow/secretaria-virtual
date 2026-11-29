package com.educaflow.tramites.operaciones;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.util.TextUtil;
import com.educaflow.subsystem.common.db.Persona;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.notificaciones.db.Adjunto;
import com.educaflow.subsystem.notificaciones.db.Correo;
import com.educaflow.subsystem.notificaciones.db.Notificacion;
import com.educaflow.subsystem.notificaciones.db.Sms;
import com.educaflow.subsystem.notificaciones.service.CorreoService;
import com.educaflow.subsystem.notificaciones.service.SmsService;
import com.google.inject.Inject;

import java.util.Arrays;

/** Enlaza el último historial del expediente, que es el del estado desde el que se disparó el evento solo mientras el Tramitador no haya añadido el del estado nuevo: solo se puede llamar desde dentro de un {@code trigger*}. */
public class NotificacionOperaciones {

    @Inject
    private ModelServiceFactory modelServiceFactory;


    public void enviarCorreo(Expediente expediente, TextosNotificacion aviso, MetaFile... documentosAdjuntos) {
        CorreoService correoService = (CorreoService) modelServiceFactory.resolve(Correo.class);
        String para = expediente.getPersonaSolicitante().getEmail();

        if (TextUtil.isNullOrBlank(para)) {
            return;
        }

        Correo correo = correoService.create();
        rellenarDatosComunes(correo, expediente, aviso);
        correo.setPara(para);
        correo.setAsunto(aviso.asunto());
        correo.setCuerpo(aviso.cuerpo());
        Arrays.stream(documentosAdjuntos).map(documentoAdjunto -> {
            Adjunto adjunto = new Adjunto();
            adjunto.setNombreFichero(documentoAdjunto.getFileName());
            adjunto.setContenido(documentoAdjunto);
            return adjunto;
        }).forEach(correo::addAdjunto);

        correoService.insert(correo);
    }

    public void enviarSms(Expediente expediente, TextosNotificacion aviso) {
        SmsService smsService = (SmsService) modelServiceFactory.resolve(Sms.class);
        String telefono = expediente.getPersonaSolicitante().getTelefono();

        if (TextUtil.isNullOrBlank(telefono)) {
            return;
        }

        Sms sms = smsService.create();
        rellenarDatosComunes(sms, expediente, aviso);
        sms.setTelefono(telefono);
        sms.setMensaje(aviso.cuerpoCorto());

        smsService.insert(sms);
    }


    /****************************************************************************/
    /***************************** Métodos privados *****************************/
    /****************************************************************************/

    private void rellenarDatosComunes(Notificacion notificacion, Expediente expediente, TextosNotificacion aviso) {
        Persona solicitante = expediente.getPersonaSolicitante();

        notificacion.setName(aviso.motivo());
        notificacion.setHistorialEstado(expediente.getHistorialEstados().getLast());
        notificacion.setDniDestinatario(solicitante.getDni());
        notificacion.setNombre(solicitante.getNombre());
        notificacion.setApellidos(solicitante.getApellidos());
        notificacion.setCentro(expediente.getCentro());
    }

}

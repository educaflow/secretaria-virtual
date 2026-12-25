package com.educaflow.tramites.shared.notificaciones;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.util.TextUtil;
import com.educaflow.subsystem.common.db.Persona;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.notificaciones.db.*;
import com.educaflow.subsystem.notificaciones.service.CorreoService;
import com.educaflow.subsystem.notificaciones.service.SmsService;
import com.educaflow.subsystem.registroentradasalida.db.RegistroEntrada;
import com.educaflow.subsystem.registroentradasalida.db.RegistroSalida;
import com.google.inject.Inject;

import java.util.Arrays;

/** Los {@code notificar*} solo se pueden llamar desde un {@code trigger*}: enlazan el último historial del expediente, que es el del estado desde el que se disparó el evento solo mientras el Tramitador no haya añadido el del estado nuevo. */
public class NotificacionesExpedienteHelper {

    @Inject
    private ModelServiceFactory modelServiceFactory;

    public void notificarRegistroEntrada(Expediente expediente, RegistroEntrada registroEntrada)  {
        String numeroExpediente = expediente.getNumeroExpediente();
        String numeroRegistro = registroEntrada.getNumeroRegistro();
        TextosNotificacion aviso = new TextosNotificacion(I18n.get("Registro de entrada %s").formatted(numeroRegistro), I18n.get("Registro de entrada %s del expediente %s").formatted(numeroRegistro, numeroExpediente), I18n.get("Se ha registrado de entrada un documento de su expediente «%s» (expediente %s) con el número %s.\n\nSe adjunta el resguardo de presentación.").formatted(expediente.getName(), numeroExpediente, numeroRegistro), I18n.get("Expediente %s: registro de entrada num. %s").formatted(numeroExpediente, numeroRegistro));

        enviarCorreo(expediente, aviso, registroEntrada.getDocumentoResguardoPresentacion());
        enviarSms(expediente, aviso);
    }

    public void notificarRegistroSalida(Expediente expediente, RegistroSalida registroSalida)  {
        String numeroExpediente = expediente.getNumeroExpediente();
        String numeroRegistro = registroSalida.getNumeroRegistro();
        TextosNotificacion aviso = new TextosNotificacion(I18n.get("Registro de salida %s").formatted(numeroRegistro), I18n.get("Registro de salida %s del expediente %s").formatted(numeroRegistro, numeroExpediente), I18n.get("Se ha emitido un documento de su expediente «%s» (expediente %s) con el número de registro de salida %s.\n\nSe adjunta el documento.").formatted(expediente.getName(), numeroExpediente, numeroRegistro), I18n.get("Expediente %s: registro de salida num. %s").formatted(numeroExpediente, numeroRegistro));

        enviarCorreo(expediente, aviso, registroSalida.getDocumento());
        enviarSms(expediente, aviso);
    }

    public void notificarSubsanacion(Expediente expediente, String textoSubsanacion)  {
        String numeroExpediente = expediente.getNumeroExpediente();
        TextosNotificacion aviso = new TextosNotificacion(I18n.get("Subsanación del expediente %s").formatted(numeroExpediente), I18n.get("Tiene que subsanar su solicitud del expediente %s").formatted(numeroExpediente), I18n.get("Se ha revisado su solicitud «%s» (expediente %s) y hay que subsanarla antes de continuar con su tramitación:\n\n%s\n\nEntre en la secretaría virtual, corrija la solicitud en ese mismo expediente y vuelva a presentarla.").formatted(expediente.getName(), numeroExpediente, textoSubsanacion), I18n.get("Expediente %s: tiene que subsanar su solicitud").formatted(numeroExpediente));

        enviarCorreo(expediente, aviso);
        enviarSms(expediente, aviso);
    }

    /** Un aviso a cualquiera que intervenga en el expediente, sea o no quien presentó la solicitud. */
    public void notificar(Expediente expediente, Persona destinatario, String asunto, String texto) {
        TextosNotificacion aviso = new TextosNotificacion(asunto, asunto, texto, I18n.get("Expediente %s: %s").formatted(expediente.getNumeroExpediente(), asunto));

        enviarCorreo(expediente, destinatario, aviso);
        enviarSms(expediente, destinatario, aviso);
    }


    /****************************************************************************/
    /***************************** Métodos privados *****************************/
    /****************************************************************************/

    private void enviarCorreo(Expediente expediente, TextosNotificacion aviso, MetaFile... documentosAdjuntos) {
        enviarCorreo(expediente, expediente.getPersonaSolicitante(), aviso, documentosAdjuntos);
    }

    private void enviarCorreo(Expediente expediente, Persona destinatario, TextosNotificacion aviso, MetaFile... documentosAdjuntos) {
        CorreoService correoService = (CorreoService) modelServiceFactory.resolve(Correo.class);
        String para = destinatario.getEmail();

        if (TextUtil.isNullOrBlank(para)) {
            return;
        }

        Correo correo = correoService.create();
        rellenarDatosComunes(correo, expediente, destinatario, aviso);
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

    private void enviarSms(Expediente expediente, TextosNotificacion aviso) {
        enviarSms(expediente, expediente.getPersonaSolicitante(), aviso);
    }

    private void enviarSms(Expediente expediente, Persona destinatario, TextosNotificacion aviso) {
        SmsService smsService = (SmsService) modelServiceFactory.resolve(Sms.class);
        String telefono = destinatario.getTelefono();

        if (TextUtil.isNullOrBlank(telefono)) {
            return;
        }

        Sms sms = smsService.create();
        rellenarDatosComunes(sms, expediente, destinatario, aviso);
        sms.setTelefono(telefono);
        sms.setMensaje(aviso.cuerpoCorto());

        smsService.insert(sms);
    }

    private void rellenarDatosComunes(Notificacion notificacion, Expediente expediente, Persona destinatario, TextosNotificacion aviso) {
        notificacion.setName(aviso.motivo());
        notificacion.setHistorialEstado(expediente.getHistorialEstados().getLast());
        notificacion.setDniDestinatario(destinatario.getDni());
        notificacion.setNombre(destinatario.getNombre());
        notificacion.setApellidos(destinatario.getApellidos());
        notificacion.setCentro(expediente.getCentro());
    }


    private record TextosNotificacion(String motivo, String asunto, String cuerpo, String cuerpoCorto) {
    }
}

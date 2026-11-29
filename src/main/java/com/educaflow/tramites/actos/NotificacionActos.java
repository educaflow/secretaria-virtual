package com.educaflow.tramites.actos;

import com.axelor.i18n.I18n;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.registroentradasalida.db.RegistroEntrada;
import com.educaflow.subsystem.registroentradasalida.db.RegistroSalida;
import com.educaflow.tramites.operaciones.NotificacionOperaciones;
import com.educaflow.tramites.operaciones.TextosNotificacion;
import com.google.inject.Inject;

/** De paquete a propósito: el aviso es parte del acto que lo provoca ({@link RegistroActos}, {@link VerificacionActos}), un tipo no lo llama aparte. */
public class NotificacionActos {

    @Inject
    private NotificacionOperaciones notificacionOperaciones;


    void notificarRegistroEntrada(Expediente expediente, RegistroEntrada registroEntrada) {
        String numeroExpediente = expediente.getNumeroExpediente();
        String numeroRegistro = registroEntrada.getNumeroRegistro();
        TextosNotificacion aviso = new TextosNotificacion(I18n.get("Registro de entrada %s").formatted(numeroRegistro), I18n.get("Registro de entrada %s del expediente %s").formatted(numeroRegistro, numeroExpediente), I18n.get("Su solicitud «%s» (expediente %s) se ha registrado de entrada con el número %s.\n\nSe adjunta el resguardo de presentación.").formatted(expediente.getName(), numeroExpediente, numeroRegistro), I18n.get("Expediente %s: registro de entrada num. %s").formatted(numeroExpediente, numeroRegistro));

        notificacionOperaciones.enviarCorreo(expediente, aviso, registroEntrada.getDocumentoResguardoPresentacion());
        notificacionOperaciones.enviarSms(expediente, aviso);
    }

    void notificarRegistroSalida(Expediente expediente, RegistroSalida registroSalida) {
        String numeroExpediente = expediente.getNumeroExpediente();
        String numeroRegistro = registroSalida.getNumeroRegistro();
        TextosNotificacion aviso = new TextosNotificacion(I18n.get("Registro de salida %s").formatted(numeroRegistro), I18n.get("Registro de salida %s del expediente %s").formatted(numeroRegistro, numeroExpediente), I18n.get("Se ha emitido un documento de su expediente «%s» (expediente %s) con el número de registro de salida %s.\n\nSe adjunta el documento.").formatted(expediente.getName(), numeroExpediente, numeroRegistro), I18n.get("Expediente %s: registro de salida num. %s").formatted(numeroExpediente, numeroRegistro));

        notificacionOperaciones.enviarCorreo(expediente, aviso, registroSalida.getDocumento());
        notificacionOperaciones.enviarSms(expediente, aviso);
    }

    void notificarSubsanacion(Expediente expediente, String textoSubsanacion) {
        String numeroExpediente = expediente.getNumeroExpediente();
        TextosNotificacion aviso = new TextosNotificacion(I18n.get("Subsanación del expediente %s").formatted(numeroExpediente), I18n.get("Tiene que subsanar su solicitud del expediente %s").formatted(numeroExpediente), I18n.get("Se ha revisado su solicitud «%s» (expediente %s) y hay que subsanarla antes de continuar con su tramitación:\n\n%s\n\nEntre en la secretaría virtual, corrija la solicitud en ese mismo expediente y vuelva a presentarla.").formatted(expediente.getName(), numeroExpediente, textoSubsanacion), I18n.get("Expediente %s: tiene que subsanar su solicitud").formatted(numeroExpediente));

        notificacionOperaciones.enviarCorreo(expediente, aviso);
        notificacionOperaciones.enviarSms(expediente, aviso);
    }

}

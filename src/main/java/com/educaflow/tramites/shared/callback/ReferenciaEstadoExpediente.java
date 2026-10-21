package com.educaflow.tramites.shared.callback;

import com.educaflow.subsystem.expedientes.db.Expediente;

/**
 * Un expediente en un estado concreto, para el que más tarde, fuera de la pantalla, dispara un evento sobre él: el
 * {@code callBackData} de una tarea de firma, por ejemplo. Con el id se recupera el expediente, y el {@code uidEstado}
 * se mete en el {@code requestData} del evento para que {@code TramitadorService} lo rechace si el expediente ya ha
 * seguido adelante.
 * Se crea dentro del evento que deja el expediente en ese estado: el Tramitador genera el {@code uidEstado} al empezar
 * el evento, así que ya es el definitivo.
 * No es un record para que el constructor sea privado y solo se pueda crear con {@link #of}, a partir del expediente.
 */
public final class ReferenciaEstadoExpediente {

    private Long idExpediente;
    private String uidEstado;

    // Vacío y sin final en los campos para que se pueda reconstruir del callBackData guardado en la tarea de firma.
    private ReferenciaEstadoExpediente() {
    }

    public static ReferenciaEstadoExpediente of(Expediente expediente) {
        ReferenciaEstadoExpediente referenciaEstadoExpediente = new ReferenciaEstadoExpediente();
        referenciaEstadoExpediente.idExpediente = expediente.getId();
        referenciaEstadoExpediente.uidEstado = expediente.getUidEstado();

        return referenciaEstadoExpediente;
    }

    public Long getIdExpediente() {
        return idExpediente;
    }

    public String getUidEstado() {
        return uidEstado;
    }
}

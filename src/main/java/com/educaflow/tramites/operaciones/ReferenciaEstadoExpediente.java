package com.educaflow.tramites.operaciones;

import com.educaflow.subsystem.expedientes.db.Expediente;

/** Lo que viaja en el {@code callBackData} de una tarea de firma. No es un record para que el constructor sea privado y solo se pueda crear con {@link #of}, a partir del expediente. */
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

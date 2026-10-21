package com.educaflow.tramites.shared.callback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.educaflow.base.util.JsonUtil;
import com.educaflow.subsystem.expedientes.db.Expediente;
import org.junit.jupiter.api.Test;

class ReferenciaEstadoExpedienteTest {

    private static Expediente expediente(Long id, String uidEstado) {
        Expediente expediente = mock(Expediente.class);
        when(expediente.getId()).thenReturn(id);
        when(expediente.getUidEstado()).thenReturn(uidEstado);

        return expediente;
    }

    @Test
    void of_tomaElIdYElUidEstadoDelExpediente() {
        ReferenciaEstadoExpediente referencia = ReferenciaEstadoExpediente.of(expediente(42L, "uid-1"));

        assertEquals(42L, referencia.getIdExpediente());
        assertEquals("uid-1", referencia.getUidEstado());
    }

    /** La tarea de firma lo guarda en JSON y lo recupera con su clase al notificar: tiene que volver igual. */
    @Test
    void sobreviveAlJsonDeLaTareaDeFirma() {
        ReferenciaEstadoExpediente referencia = ReferenciaEstadoExpediente.of(expediente(42L, "uid-1"));

        ReferenciaEstadoExpediente recuperada = JsonUtil.fromJson(JsonUtil.toJson(referencia), ReferenciaEstadoExpediente.class);

        assertEquals(42L, recuperada.getIdExpediente());
        assertEquals("uid-1", recuperada.getUidEstado());
    }
}

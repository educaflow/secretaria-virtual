package com.educaflow.tramites.actos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VerificacionActosTest {

    private static final String TEXTO_SUBSANACION = "Falta el justificante";

    @Mock
    private NotificacionActos notificacionActos;

    @InjectMocks
    private VerificacionActos verificacionActos;

    private final ExpedienteResoluble expediente = new ExpedienteResoluble();

    @Test
    void darPorCorrecta_fechaLaVerificacionBorraElTextoDeSubsanacionYNoAvisa() {
        expediente.setTextoSubsanacion(TEXTO_SUBSANACION);

        verificacionActos.darPorCorrecta(expediente);

        assertAll(
                () -> assertNotNull(expediente.getFechaVerificacion()),
                () -> assertNull(expediente.getTextoSubsanacion()));
        verify(notificacionActos, never()).notificarSubsanacion(any(), anyString());
    }

    @Test
    void pedirSubsanacion_fechaLaVerificacionConservaElTextoYAvisaAlSolicitante() {
        expediente.setTextoSubsanacion(TEXTO_SUBSANACION);

        verificacionActos.pedirSubsanacion(expediente);

        assertAll(
                () -> assertNotNull(expediente.getFechaVerificacion()),
                () -> assertEquals(TEXTO_SUBSANACION, expediente.getTextoSubsanacion()));
        verify(notificacionActos).notificarSubsanacion(expediente, TEXTO_SUBSANACION);
    }
}

package com.educaflow.tramites.operaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.db.MetaFile;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.common.db.Persona;
import com.educaflow.subsystem.expedientes.db.HistorialEstado;
import com.educaflow.subsystem.expedientes.db.PruebaV1;
import com.educaflow.subsystem.notificaciones.db.Adjunto;
import com.educaflow.subsystem.notificaciones.db.Correo;
import com.educaflow.subsystem.notificaciones.db.Sms;
import com.educaflow.subsystem.notificaciones.service.CorreoService;
import com.educaflow.subsystem.notificaciones.service.SmsService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificacionOperacionesTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 10, 6, 12, 0);
    private static final String CORREO_SOLICITANTE = "ana@example.com";
    private static final String MOVIL_SOLICITANTE = "600111222";
    private static final String DNI_SOLICITANTE = "93882914L";
    private static final TextosNotificacion AVISO = new TextosNotificacion("motivo", "asunto", "cuerpo", "cuerpo corto");

    @Mock
    private ModelServiceFactory modelServiceFactory;

    @Mock
    private CorreoService correoService;

    @Mock
    private SmsService smsService;

    @InjectMocks
    private NotificacionOperaciones notificacionOperaciones;

    private final Centro centro = new Centro();
    private final PruebaV1 expediente = new PruebaV1();
    private final HistorialEstado historialActual = historialConFecha(T.minusHours(1));

    @BeforeEach
    void preparar() {
        Persona solicitante = new Persona();
        solicitante.setDni(DNI_SOLICITANTE);
        solicitante.setNombre("Ana");
        solicitante.setApellidos("García López");
        solicitante.setEmail(CORREO_SOLICITANTE);
        solicitante.setTelefono(MOVIL_SOLICITANTE);

        expediente.setPersonaSolicitante(solicitante);
        expediente.setCentro(centro);
        expediente.setHistorialEstados(new ArrayList<>(List.of(historialConFecha(T.minusHours(3)), historialConFecha(T.minusHours(2)), historialActual)));

        // lenient: el canal cuyo destinatario no tiene dato no llega a crear la notificación
        lenient().when(modelServiceFactory.resolve(Correo.class)).thenReturn(correoService);
        lenient().when(modelServiceFactory.resolve(Sms.class)).thenReturn(smsService);
        lenient().when(correoService.create()).thenAnswer(invocacion -> new Correo());
        lenient().when(smsService.create()).thenAnswer(invocacion -> new Sms());
    }

    @Test
    void enviarCorreo_elSolicitanteTieneCorreo_guardaElCorreoConSusDatosElUltimoHistorialYLosAdjuntos() {
        MetaFile documento = new MetaFile();
        documento.setFileName("resguardo.pdf");

        notificacionOperaciones.enviarCorreo(expediente, AVISO, documento);

        ArgumentCaptor<Correo> capturado = ArgumentCaptor.forClass(Correo.class);
        verify(correoService).insert(capturado.capture());
        Correo correo = capturado.getValue();
        Adjunto adjunto = correo.getAdjuntos().get(0);
        assertAll(
                () -> assertEquals(CORREO_SOLICITANTE, correo.getPara()),
                () -> assertEquals(DNI_SOLICITANTE, correo.getDniDestinatario()),
                () -> assertEquals("Ana", correo.getNombre()),
                () -> assertEquals("García López", correo.getApellidos()),
                () -> assertSame(centro, correo.getCentro()),
                () -> assertSame(historialActual, correo.getHistorialEstado()),
                () -> assertEquals(AVISO.motivo(), correo.getName()),
                () -> assertEquals(AVISO.asunto(), correo.getAsunto()),
                () -> assertEquals(AVISO.cuerpo(), correo.getCuerpo()),
                () -> assertEquals(1, correo.getAdjuntos().size()),
                () -> assertSame(documento, adjunto.getContenido()),
                () -> assertEquals("resguardo.pdf", adjunto.getNombreFichero()),
                () -> assertSame(correo, adjunto.getCorreo()));
    }

    @Test
    void enviarCorreo_sinAdjuntos_guardaElCorreoSinAdjuntos() {
        notificacionOperaciones.enviarCorreo(expediente, AVISO);

        ArgumentCaptor<Correo> capturado = ArgumentCaptor.forClass(Correo.class);
        verify(correoService).insert(capturado.capture());
        List<Adjunto> adjuntos = capturado.getValue().getAdjuntos();
        assertTrue(adjuntos == null || adjuntos.isEmpty());
    }

    @Test
    void enviarCorreo_elSolicitanteNoTieneCorreo_noEnviaNada() {
        expediente.getPersonaSolicitante().setEmail(" ");

        notificacionOperaciones.enviarCorreo(expediente, AVISO);

        verify(correoService, never()).insert(any(Correo.class));
    }

    @Test
    void enviarSms_elSolicitanteTieneMovil_guardaElSmsConElTextoCortoYSusDatos() {
        notificacionOperaciones.enviarSms(expediente, AVISO);

        ArgumentCaptor<Sms> capturado = ArgumentCaptor.forClass(Sms.class);
        verify(smsService).insert(capturado.capture());
        Sms sms = capturado.getValue();
        assertAll(
                () -> assertEquals(MOVIL_SOLICITANTE, sms.getTelefono()),
                () -> assertEquals(DNI_SOLICITANTE, sms.getDniDestinatario()),
                () -> assertSame(centro, sms.getCentro()),
                () -> assertSame(historialActual, sms.getHistorialEstado()),
                () -> assertEquals(AVISO.cuerpoCorto(), sms.getMensaje()));
    }

    @Test
    void enviarSms_elSolicitanteNoTieneMovil_noEnviaNada() {
        expediente.getPersonaSolicitante().setTelefono(null);

        notificacionOperaciones.enviarSms(expediente, AVISO);

        verify(smsService, never()).insert(any(Sms.class));
    }

    private static HistorialEstado historialConFecha(LocalDateTime fecha) {
        HistorialEstado historialEstado = new HistorialEstado();
        historialEstado.setFecha(fecha);
        return historialEstado;
    }
}

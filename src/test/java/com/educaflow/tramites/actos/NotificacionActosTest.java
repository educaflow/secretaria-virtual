package com.educaflow.tramites.actos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.axelor.i18n.I18n;
import com.axelor.meta.db.MetaFile;
import com.educaflow.subsystem.expedientes.db.PruebaV1;
import com.educaflow.subsystem.registroentradasalida.db.RegistroEntrada;
import com.educaflow.subsystem.registroentradasalida.db.RegistroSalida;
import com.educaflow.tramites.operaciones.NotificacionOperaciones;
import com.educaflow.tramites.operaciones.TextosNotificacion;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
class NotificacionActosTest {

    private static final String NUMERO_EXPEDIENTE = "00007/2026-46012345";
    private static final String NUMERO_REGISTRO = "00031/2026-46012345";
    private static final String NOMBRE_EXPEDIENTE = "Prueba V1";

    @Mock
    private NotificacionOperaciones notificacionOperaciones;

    @InjectMocks
    private NotificacionActos notificacionActos;

    private MockedStatic<I18n> i18nMock;

    private final PruebaV1 expediente = new PruebaV1();
    private final MetaFile documento = new MetaFile();

    @BeforeEach
    void preparar() {
        i18nMock = Mockito.mockStatic(I18n.class, Mockito.withSettings().strictness(Strictness.LENIENT));
        i18nMock.when(() -> I18n.get(anyString())).thenAnswer(invocacion -> invocacion.getArgument(0));

        expediente.setNumeroExpediente(NUMERO_EXPEDIENTE);
        expediente.setName(NOMBRE_EXPEDIENTE);
    }

    @AfterEach
    void cerrarEstaticos() {
        i18nMock.close();
    }

    @Test
    void notificarRegistroEntrada_avisaPorCorreoConElResguardoYPorSmsConElNumero() {
        RegistroEntrada registroEntrada = new RegistroEntrada();
        registroEntrada.setNumeroRegistro(NUMERO_REGISTRO);
        registroEntrada.setDocumentoResguardoPresentacion(documento);

        notificacionActos.notificarRegistroEntrada(expediente, registroEntrada);

        TextosNotificacion aviso = avisoConDocumento();
        assertAll(
                () -> assertTrue(aviso.motivo().contains(NUMERO_REGISTRO)),
                () -> assertTrue(aviso.asunto().contains(NUMERO_REGISTRO)),
                () -> assertTrue(aviso.asunto().contains(NUMERO_EXPEDIENTE)),
                () -> assertTrue(aviso.cuerpo().contains(NOMBRE_EXPEDIENTE)),
                () -> assertTrue(aviso.cuerpoCorto().contains(NUMERO_REGISTRO)),
                () -> assertTrue(aviso.cuerpoCorto().contains(NUMERO_EXPEDIENTE)));
        verify(notificacionOperaciones).enviarSms(expediente, aviso);
    }

    @Test
    void notificarRegistroSalida_avisaPorCorreoConElDocumentoYPorSmsConElNumero() {
        RegistroSalida registroSalida = new RegistroSalida();
        registroSalida.setNumeroRegistro(NUMERO_REGISTRO);
        registroSalida.setDocumento(documento);

        notificacionActos.notificarRegistroSalida(expediente, registroSalida);

        TextosNotificacion aviso = avisoConDocumento();
        assertAll(
                () -> assertTrue(aviso.asunto().contains(NUMERO_REGISTRO)),
                () -> assertTrue(aviso.cuerpoCorto().contains(NUMERO_REGISTRO)));
        verify(notificacionOperaciones).enviarSms(expediente, aviso);
    }

    @Test
    void notificarSubsanacion_avisaPorCorreoConLoQueHayQueSubsanarYPorSms() {
        String textoSubsanacion = "Falta adjuntar el justificante médico";

        notificacionActos.notificarSubsanacion(expediente, textoSubsanacion);

        ArgumentCaptor<TextosNotificacion> aviso = ArgumentCaptor.forClass(TextosNotificacion.class);
        verify(notificacionOperaciones).enviarCorreo(eq(expediente), aviso.capture());
        verify(notificacionOperaciones).enviarSms(expediente, aviso.getValue());
        assertAll(
                () -> assertTrue(aviso.getValue().asunto().contains(NUMERO_EXPEDIENTE)),
                () -> assertTrue(aviso.getValue().cuerpo().contains(textoSubsanacion)),
                () -> assertTrue(aviso.getValue().cuerpo().contains(NOMBRE_EXPEDIENTE)),
                () -> assertTrue(aviso.getValue().cuerpoCorto().contains(NUMERO_EXPEDIENTE)));
    }

    private TextosNotificacion avisoConDocumento() {
        ArgumentCaptor<TextosNotificacion> aviso = ArgumentCaptor.forClass(TextosNotificacion.class);
        verify(notificacionOperaciones).enviarCorreo(eq(expediente), aviso.capture(), eq(documento));

        return aviso.getValue();
    }
}

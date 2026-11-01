package com.educaflow.tramites.shared.controlacceso;

import com.axelor.auth.db.User;
import com.axelor.db.modelservice.BusinessMessages;
import com.axelor.i18n.I18n;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.base.util.SecurityUtil;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.common.db.CentroUsuario;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;

class ControlAccesoExpedienteTest {

    private static final String MENSAJE_PRESENTAR = "Solo puede presentar sus propias solicitudes";
    private static final String MENSAJE_BORRAR = "Solo puede borrar sus propias solicitudes";
    private static final String MENSAJE_REVISAR = "Solo puede revisar solicitudes de su propio centro";
    private static final String MENSAJE_FIRMAR = "Solo puede firmar resoluciones de su propio centro";
    private static final String MENSAJE_DEVOLVER = "Solo puede devolver resoluciones de su propio centro";

    private static final long ID_USUARIO_IRRELEVANTE = 1L;

    /* ------------------------------------------------------------------ */
    /* Helpers                                                            */
    /* ------------------------------------------------------------------ */

    private static User usuario(long id) {
        User usuario = new User();
        usuario.setId(id);
        return usuario;
    }

    private static Expediente registradoPor(User usuarioRegistrador) {
        Expediente expediente = new JustificacionFaltaProfesoradoV1();
        expediente.setUsuarioRegistrador(usuarioRegistrador);
        return expediente;
    }

    private static Centro centro(long id) {
        Centro centro = new Centro();
        centro.setId(id);
        return centro;
    }

    private static User usuarioDeLosCentros(long id, Centro... centros) {
        User usuario = usuario(id);
        List<CentroUsuario> centroUsuarios = new ArrayList<>();
        for (Centro centro : centros) {
            CentroUsuario centroUsuario = new CentroUsuario();
            centroUsuario.setCentro(centro);
            centroUsuario.setUsuario(usuario);
            centroUsuarios.add(centroUsuario);
        }
        usuario.setCentroUsuarios(centroUsuarios);
        return usuario;
    }

    private static Expediente expedienteEn(Centro centro) {
        Expediente expediente = new JustificacionFaltaProfesoradoV1();
        expediente.setCentro(centro);
        return expediente;
    }

    /** Ejecuta la comprobación con {@code autenticado} como usuario de la sesión y con I18n devolviendo la clave. */
    private static void conUsuarioAutenticado(User autenticado, Executable comprobacion) throws Throwable {
        try (MockedStatic<SecurityUtil> securityUtil = Mockito.mockStatic(SecurityUtil.class);
             MockedStatic<I18n> i18n = Mockito.mockStatic(I18n.class)) {
            securityUtil.when(SecurityUtil::getUser).thenReturn(autenticado);
            i18n.when(() -> I18n.get(any(String.class))).thenAnswer(invocation -> invocation.getArgument(0));
            comprobacion.execute();
        }
    }

    private static String mensajeDe(BusinessException excepcion) {
        BusinessMessages mensajes = excepcion.getBusinessMessages();
        assertEquals(1, mensajes.size());
        return mensajes.get(0).getMessage();
    }

    /* ------------------------------------------------------------------ */
    /* exigeSerElCreador                                                  */
    /* ------------------------------------------------------------------ */

    @Test
    void exigeSerElCreador_usuarioAutenticadoEsElRegistrador_noLanza() throws Throwable {
        // Instancias de User distintas con el mismo id: la guarda compara ids, no referencias.
        Expediente expediente = registradoPor(usuario(7L));

        conUsuarioAutenticado(usuario(7L), () ->
                assertDoesNotThrow(() -> ControlAccesoExpediente.exigeSerElCreador(expediente, MENSAJE_PRESENTAR)));
    }

    @Test
    void exigeSerElCreador_usuarioAutenticadoDistintoDelRegistrador_lanzaConElMensajeDeCadaLlamante() throws Throwable {
        Expediente expediente = registradoPor(usuario(7L));

        conUsuarioAutenticado(usuario(8L), () -> assertAll(
                () -> assertEquals(MENSAJE_PRESENTAR, mensajeDe(assertThrows(BusinessException.class,
                        () -> ControlAccesoExpediente.exigeSerElCreador(expediente, MENSAJE_PRESENTAR)))),
                () -> assertEquals(MENSAJE_BORRAR, mensajeDe(assertThrows(BusinessException.class,
                        () -> ControlAccesoExpediente.exigeSerElCreador(expediente, MENSAJE_BORRAR))))));
    }

    @Test
    void exigeSerElCreador_expedienteSinUsuarioRegistrador_lanzaIllegalState() throws Throwable {
        // Lo fija el Tramitador al dar de alta: que falte no es un error que el usuario pueda corregir.
        Expediente expediente = registradoPor(null);

        conUsuarioAutenticado(usuario(7L), () -> assertThrows(IllegalStateException.class,
                () -> ControlAccesoExpediente.exigeSerElCreador(expediente, MENSAJE_PRESENTAR)));
    }

    @Test
    void exigeSerElCreador_sinUsuarioAutenticado_lanzaNullPointer() throws Throwable {
        Expediente expediente = registradoPor(usuario(7L));

        conUsuarioAutenticado(null, () -> assertThrows(NullPointerException.class,
                () -> ControlAccesoExpediente.exigeSerElCreador(expediente, MENSAJE_PRESENTAR)));
    }

    /* ------------------------------------------------------------------ */
    /* exigePertenecerAlCentroDelExpediente                               */
    /* ------------------------------------------------------------------ */

    @Test
    void exigePertenecerAlCentro_usuarioDelCentroDelExpediente_noLanza() throws Throwable {
        Expediente expediente = expedienteEn(centro(3L));

        // Dos instancias de Centro distintas a propósito: la guarda mira el id, no la referencia al Centro.
        conUsuarioAutenticado(usuarioDeLosCentros(ID_USUARIO_IRRELEVANTE, centro(3L)), () ->
                assertDoesNotThrow(() -> ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, MENSAJE_REVISAR)));
    }

    @Test
    void exigePertenecerAlCentro_usuarioDeVariosCentrosEntreEllosElDelExpediente_noLanza() throws Throwable {
        Expediente expediente = expedienteEn(centro(3L));

        conUsuarioAutenticado(usuarioDeLosCentros(ID_USUARIO_IRRELEVANTE, centro(4L), centro(3L)), () ->
                assertDoesNotThrow(() -> ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, MENSAJE_FIRMAR)));
    }

    @Test
    void exigePertenecerAlCentro_usuarioDeOtroCentro_lanzaConElMensajeRecibido() throws Throwable {
        Expediente expediente = expedienteEn(centro(3L));

        conUsuarioAutenticado(usuarioDeLosCentros(ID_USUARIO_IRRELEVANTE, centro(4L)), () ->
                assertEquals(MENSAJE_REVISAR, mensajeDe(assertThrows(BusinessException.class,
                        () -> ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, MENSAJE_REVISAR)))));
    }

    @Test
    void exigePertenecerAlCentro_expedienteSinCentro_lanzaIllegalState() throws Throwable {
        // El centro lo fija el Tramitador al dar de alta: que falte no es un error del usuario.
        Expediente expediente = expedienteEn(null);

        conUsuarioAutenticado(usuarioDeLosCentros(ID_USUARIO_IRRELEVANTE), () -> assertThrows(IllegalStateException.class,
                () -> ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, MENSAJE_FIRMAR)));
    }

    @Test
    void exigePertenecerAlCentro_usuarioSinCentros_lanza() throws Throwable {
        Expediente expediente = expedienteEn(centro(3L));

        conUsuarioAutenticado(usuarioDeLosCentros(ID_USUARIO_IRRELEVANTE), () ->
                assertEquals(MENSAJE_DEVOLVER, mensajeDe(assertThrows(BusinessException.class,
                        () -> ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, MENSAJE_DEVOLVER)))));
    }

    @Test
    void exigePertenecerAlCentro_sinUsuarioAutenticado_lanzaNullPointer() throws Throwable {
        Expediente expediente = expedienteEn(centro(3L));

        conUsuarioAutenticado(null, () -> assertThrows(NullPointerException.class,
                () -> ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, MENSAJE_FIRMAR)));
    }

}

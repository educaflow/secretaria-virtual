package com.educaflow.subsystem.firmas.controller;

import com.axelor.auth.db.User;
import com.axelor.db.JpaRepository;
import com.axelor.db.modelservice.AllowProperties;
import com.axelor.db.modelservice.BusinessMessages;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.axelor.rpc.ActionRequest;
import com.axelor.rpc.ActionResponse;
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaService;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TareaFirmaControllerTest {

    private static final Long ID_TAREA = 1L;
    private static final String DNI = "93882914L";
    private static final String CLAVE = "nadanada";
    private static final String MENSAJE_CONTRASENA_OBLIGATORIA = "La contraseña es obligatoria";
    private static final String MENSAJE_SOLO_PENDIENTES_FIRMAR = "Solo se pueden firmar las tareas pendientes de firmar";
    private static final String MENSAJE_SOLO_PENDIENTES_RECHAZAR = "Solo se pueden rechazar las tareas pendientes de firmar";
    private static final String MENSAJE_NO_SE_HAN_PODIDO_FIRMAR =
            "No se han podido firmar los documentos: clave incorrecta";

    private TareaFirmaController controller;

    private ModelServiceFactory modelServiceFactory;
    private TareaFirmaService tareaFirmaService;
    private ActionRequest actionRequest;
    private ActionResponse actionResponse;
    private JpaRepository<TareaFirma> tareaFirmaJpaRepository;

    private MockedStatic<JpaRepository> jpaRepositoryMock;

    /** I18n lee las traducciones de base de datos: aquí devuelve la clave tal cual. */
    private MockedStatic<I18n> i18nMock;

    /** Mapa `context` del ActionRequest; cada test puede añadirle claves antes de actuar. */
    private Map<String, Object> context;

    /** La tarea tal y como está en base de datos: es lo que devuelve `find(1L)`. */
    private TareaFirma tareaFirmaEnBaseDeDatos;

    /** Firmante que la tarea tiene en base de datos, para comprobar que el cliente no lo pisa. */
    private User firmanteEnBaseDeDatos;

    @BeforeEach
    void setUp() throws Exception {
        controller = new TareaFirmaController();

        modelServiceFactory = Mockito.mock(ModelServiceFactory.class);
        setField(controller, "modelServiceFactory", modelServiceFactory);

        tareaFirmaService = Mockito.mock(TareaFirmaService.class);
        actionRequest = Mockito.mock(ActionRequest.class);
        actionResponse = Mockito.mock(ActionResponse.class);
        tareaFirmaJpaRepository = Mockito.mock(JpaRepository.class);

        // Firmante mínimo: el controlador no consulta nada de él, solo comprueba que el cliente no lo pisa.
        firmanteEnBaseDeDatos = new User();
        firmanteEnBaseDeDatos.setId(7L);
        firmanteEnBaseDeDatos.setCode("firmante");

        tareaFirmaEnBaseDeDatos = new TareaFirma();
        tareaFirmaEnBaseDeDatos.setId(ID_TAREA);
        tareaFirmaEnBaseDeDatos.setEstadoTareaFirma(EstadoTareaFirma.PENDIENTE);
        tareaFirmaEnBaseDeDatos.setFirmante(firmanteEnBaseDeDatos);

        context = new HashMap<>();
        context.put("_model", TareaFirma.class.getName());
        context.put("id", ID_TAREA);
        // claveCertificado es un campo de vista, no de la entidad: viaja en el contexto como cualquier otro campo del
        // formulario y el controlador lo lee de ahí.
        context.put("claveCertificado", CLAVE);

        // El fixture se monta entero para las acciones que reciben la tarea desde el request.
        Map<String, Object> data = new HashMap<>();
        data.put("context", context);
        Mockito.lenient().when(actionRequest.getData()).thenReturn(data);

        jpaRepositoryMock = Mockito.mockStatic(JpaRepository.class);
        jpaRepositoryMock.when(() -> JpaRepository.of(TareaFirma.class)).thenReturn(tareaFirmaJpaRepository);

        // Lenient: solo traduce el aviso de una tarea que queda ERRONEA.
        i18nMock = Mockito.mockStatic(I18n.class, Mockito.withSettings().strictness(Strictness.LENIENT));
        i18nMock.when(() -> I18n.get(anyString())).thenAnswer(invocation -> invocation.getArgument(0));

        Mockito.lenient().when(tareaFirmaJpaRepository.find(ID_TAREA)).thenReturn(tareaFirmaEnBaseDeDatos);

        Mockito.lenient().when(modelServiceFactory.resolve(TareaFirma.class)).thenReturn(tareaFirmaService);
        Mockito.lenient().when(tareaFirmaService.allowPropertiesFirmarEnServidor())
                .thenReturn(AllowProperties.createDenyAllProperties());
        Mockito.lenient().when(tareaFirmaService.allowPropertiesMarcarComoFirmada())
                .thenReturn(AllowProperties.createAllowProperties(Map.of("documentosFirma", Map.of("documentoFirmado", Map.of()))));
        Mockito.lenient().when(tareaFirmaService.allowPropertiesMarcarComoRechazada())
                .thenReturn(AllowProperties.createAllowProperties(Map.of("motivoRechazo", Map.of())));
    }

    @AfterEach
    void tearDown() {
        if (jpaRepositoryMock != null) {
            jpaRepositoryMock.close();
        }
        if (i18nMock != null) {
            i18nMock.close();
        }
    }

    /* ------------------------------------------------------------------ */
    /* Helpers                                                            */
    /* ------------------------------------------------------------------ */

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = TareaFirmaController.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    private ArgumentCaptor<TareaFirma> capturarLlamadaAFirmarEnServidor() {
        ArgumentCaptor<TareaFirma> captorEntidad = ArgumentCaptor.forClass(TareaFirma.class);
        ArgumentCaptor<TareaFirma> captorOriginal = ArgumentCaptor.forClass(TareaFirma.class);
        ArgumentCaptor<String> captorClave = ArgumentCaptor.forClass(String.class);
        verify(tareaFirmaService, times(1)).firmarEnServidor(captorEntidad.capture(), captorOriginal.capture(), captorClave.capture());
        return captorEntidad;
    }

    /* ------------------------------------------------------------------ */
    /* validateFirmarEnServidor                                           */
    /* ------------------------------------------------------------------ */

    @Test
    void validateFirmarEnServidor_servicioSinMensajes_noDevuelveNingunError() {
        when(tareaFirmaService.validateFirmarEnServidor(any(), any(), any())).thenReturn(Optional.empty());

        controller.validateFirmarEnServidor(actionRequest, actionResponse);

        verify(actionResponse, never()).setError(anyString());
        verify(actionResponse, never()).setError(anyString(), anyString());
    }

    @Test
    void validateFirmarEnServidor_servicioConMensajes_entregaLosMensajesComoError() {
        when(tareaFirmaService.validateFirmarEnServidor(any(), any(), any()))
                .thenReturn(Optional.of(BusinessMessages.single(MENSAJE_CONTRASENA_OBLIGATORIA)));

        controller.validateFirmarEnServidor(actionRequest, actionResponse);

        ArgumentCaptor<String> captorError = ArgumentCaptor.forClass(String.class);
        verify(actionResponse).setError(captorError.capture());
        assertTrue(captorError.getValue().contains(MENSAJE_CONTRASENA_OBLIGATORIA),
                "El error entregado al cliente debe contener el mensaje del validador: " + captorError.getValue());
    }

    @Test
    void validateFirmarEnServidor_siempre_usaLaWhitelistDeLaAccion() {
        when(tareaFirmaService.validateFirmarEnServidor(any(), any(), any())).thenReturn(Optional.empty());

        controller.validateFirmarEnServidor(actionRequest, actionResponse);

        verify(tareaFirmaService).allowPropertiesFirmarEnServidor();
        verify(tareaFirmaService, never()).allowPropertiesMarcarComoFirmada();
        verify(tareaFirmaService, never()).allowPropertiesMarcarComoRechazada();
    }

    @Test
    void validateFirmarEnServidor_peticionValida_pasaAlServicioLaClaveTecleadaEnElFormulario() {
        when(tareaFirmaService.validateFirmarEnServidor(any(), any(), any())).thenReturn(Optional.empty());

        controller.validateFirmarEnServidor(actionRequest, actionResponse);

        verify(tareaFirmaService).validateFirmarEnServidor(any(), any(), eq(CLAVE));
    }

    @Test
    void validateFirmarEnServidor_siempre_noEjecutaLaFirma() {
        when(tareaFirmaService.validateFirmarEnServidor(any(), any(), any())).thenReturn(Optional.empty());

        controller.validateFirmarEnServidor(actionRequest, actionResponse);

        verify(tareaFirmaService, never()).firmarEnServidor(any(), any(), any());
    }

    /* ------------------------------------------------------------------ */
    /* validateMarcarComoFirmada                                          */
    /* ------------------------------------------------------------------ */

    @Test
    void validateMarcarComoFirmada_servicioSinMensajes_noDevuelveNingunError() {
        when(tareaFirmaService.validateMarcarComoFirmada(any(), any())).thenReturn(Optional.empty());

        controller.validateMarcarComoFirmada(actionRequest, actionResponse);

        verify(actionResponse, never()).setError(anyString());
        verify(actionResponse, never()).setError(anyString(), anyString());
    }

    @Test
    void validateMarcarComoFirmada_servicioConMensajes_entregaLosMensajesComoError() {
        when(tareaFirmaService.validateMarcarComoFirmada(any(), any()))
                .thenReturn(Optional.of(BusinessMessages.single(MENSAJE_SOLO_PENDIENTES_FIRMAR)));

        controller.validateMarcarComoFirmada(actionRequest, actionResponse);

        ArgumentCaptor<String> captorError = ArgumentCaptor.forClass(String.class);
        verify(actionResponse).setError(captorError.capture());
        assertTrue(captorError.getValue().contains(MENSAJE_SOLO_PENDIENTES_FIRMAR),
                "El error entregado al cliente debe contener el mensaje del validador: " + captorError.getValue());
    }

    @Test
    void validateMarcarComoFirmada_elClienteMandaEstadoYFirmante_validaConLosDeBaseDeDatos() {
        context.put("estadoTareaFirma", "FIRMADO");
        context.put("firmante", Map.of("id", 99L));
        when(tareaFirmaService.validateMarcarComoFirmada(any(), any())).thenReturn(Optional.empty());

        controller.validateMarcarComoFirmada(actionRequest, actionResponse);

        verify(tareaFirmaService).allowPropertiesMarcarComoFirmada();

        ArgumentCaptor<TareaFirma> captorEntidad = ArgumentCaptor.forClass(TareaFirma.class);
        verify(tareaFirmaService).validateMarcarComoFirmada(captorEntidad.capture(), any());
        assertEquals(EstadoTareaFirma.PENDIENTE, captorEntidad.getValue().getEstadoTareaFirma(),
                "El estado lo dicta el servidor: el valor enviado por el cliente no puede entrar");
        assertSame(firmanteEnBaseDeDatos, captorEntidad.getValue().getFirmante(),
                "El firmante lo dicta el servidor: el valor enviado por el cliente no puede entrar");
    }

    @Test
    void validateMarcarComoFirmada_siempre_noMarcaLaTareaComoFirmada() {
        when(tareaFirmaService.validateMarcarComoFirmada(any(), any())).thenReturn(Optional.empty());

        controller.validateMarcarComoFirmada(actionRequest, actionResponse);

        verify(tareaFirmaService, never()).marcarComoFirmada(any(), any());
    }

    /* ------------------------------------------------------------------ */
    /* validateMarcarComoRechazada                                        */
    /* ------------------------------------------------------------------ */

    @Test
    void validateMarcarComoRechazada_servicioSinMensajes_noDevuelveNingunError() {
        when(tareaFirmaService.validateMarcarComoRechazada(any(), any())).thenReturn(Optional.empty());

        controller.validateMarcarComoRechazada(actionRequest, actionResponse);

        verify(actionResponse, never()).setError(anyString());
        verify(actionResponse, never()).setError(anyString(), anyString());
    }

    @Test
    void validateMarcarComoRechazada_servicioConMensajes_entregaLosMensajesComoError() {
        when(tareaFirmaService.validateMarcarComoRechazada(any(), any()))
                .thenReturn(Optional.of(BusinessMessages.single(MENSAJE_SOLO_PENDIENTES_RECHAZAR)));

        controller.validateMarcarComoRechazada(actionRequest, actionResponse);

        ArgumentCaptor<String> captorError = ArgumentCaptor.forClass(String.class);
        verify(actionResponse).setError(captorError.capture());
        assertTrue(captorError.getValue().contains(MENSAJE_SOLO_PENDIENTES_RECHAZAR),
                "El error entregado al cliente debe contener el mensaje del validador: " + captorError.getValue());
    }

    @Test
    void validateMarcarComoRechazada_elClienteMandaEstadoYFirmante_validaConLosDeBaseDeDatos() {
        context.put("estadoTareaFirma", "FIRMADO");
        context.put("firmante", Map.of("id", 99L));
        when(tareaFirmaService.validateMarcarComoRechazada(any(), any())).thenReturn(Optional.empty());

        controller.validateMarcarComoRechazada(actionRequest, actionResponse);

        verify(tareaFirmaService).allowPropertiesMarcarComoRechazada();

        ArgumentCaptor<TareaFirma> captorEntidad = ArgumentCaptor.forClass(TareaFirma.class);
        verify(tareaFirmaService).validateMarcarComoRechazada(captorEntidad.capture(), any());
        assertEquals(EstadoTareaFirma.PENDIENTE, captorEntidad.getValue().getEstadoTareaFirma(),
                "El estado lo dicta el servidor: el valor enviado por el cliente no puede entrar");
        assertSame(firmanteEnBaseDeDatos, captorEntidad.getValue().getFirmante(),
                "El firmante lo dicta el servidor: el valor enviado por el cliente no puede entrar");
    }

    @Test
    void validateMarcarComoRechazada_siempre_noEjecutaElRechazo() {
        when(tareaFirmaService.validateMarcarComoRechazada(any(), any())).thenReturn(Optional.empty());

        controller.validateMarcarComoRechazada(actionRequest, actionResponse);

        verify(tareaFirmaService, never()).marcarComoRechazada(any(), any());
    }

    /* ------------------------------------------------------------------ */
    /* firmarEnServidor                                                   */
    /* ------------------------------------------------------------------ */

    @Test
    void firmarEnServidor_peticionValida_delegaEnElServicioConLaEntidadElOriginalYLaClave() {
        when(tareaFirmaService.firmarEnServidor(any(), any(), any())).thenReturn(tareaFirmaEnBaseDeDatos);

        controller.firmarEnServidor(actionRequest, actionResponse);

        ArgumentCaptor<TareaFirma> captorEntidad = ArgumentCaptor.forClass(TareaFirma.class);
        ArgumentCaptor<TareaFirma> captorOriginal = ArgumentCaptor.forClass(TareaFirma.class);
        ArgumentCaptor<String> captorClave = ArgumentCaptor.forClass(String.class);
        verify(tareaFirmaService, times(1)).firmarEnServidor(captorEntidad.capture(), captorOriginal.capture(), captorClave.capture());

        assertEquals(CLAVE, captorClave.getValue(),
                "La clave tecleada tiene que llegar al servicio como argumento: se lee del contexto, no de la entidad");
        assertSame(tareaFirmaEnBaseDeDatos, captorEntidad.getValue(),
                "La entidad es la de base de datos: la whitelist está cerrada y la clave no es un campo suyo");

        TareaFirma original = captorOriginal.getValue();
        assertNotNull(original, "El original se obtiene de base de datos y no puede ser nulo");
        assertNotSame(captorEntidad.getValue(), original, "El original es una copia, no la propia entidad");
        assertEquals(ID_TAREA, original.getId());
    }

    @Test
    void firmarEnServidor_sinClaveEnElContexto_pasaNullAlServicio() {
        context.remove("claveCertificado");
        when(tareaFirmaService.firmarEnServidor(any(), any(), any())).thenReturn(tareaFirmaEnBaseDeDatos);

        controller.firmarEnServidor(actionRequest, actionResponse);

        ArgumentCaptor<String> captorClave = ArgumentCaptor.forClass(String.class);
        verify(tareaFirmaService).firmarEnServidor(any(), any(), captorClave.capture());
        assertNull(captorClave.getValue(),
                "Sin clave tecleada (certificado con clave custodiada) el servicio recibe null, no una cadena vacía");
    }

    @Test
    void firmarEnServidor_peticionValida_usaLaWhitelistAllowPropertiesFirmarEnServidor() {
        context.put("estadoTareaFirma", "FIRMADO");
        context.put("firmante", Map.of("id", 99L));
        when(tareaFirmaService.firmarEnServidor(any(), any(), any())).thenReturn(tareaFirmaEnBaseDeDatos);

        controller.firmarEnServidor(actionRequest, actionResponse);

        verify(tareaFirmaService).allowPropertiesFirmarEnServidor();

        TareaFirma entidad = capturarLlamadaAFirmarEnServidor().getValue();
        assertEquals(EstadoTareaFirma.PENDIENTE, entidad.getEstadoTareaFirma(),
                "El estado lo dicta el servidor: el valor enviado por el cliente no puede entrar");
        assertSame(firmanteEnBaseDeDatos, entidad.getFirmante(),
                "El firmante lo dicta el servidor: el valor enviado por el cliente no puede entrar");
    }

    @Test
    void firmarEnServidor_elServicioLanzaValidationException_laPropagaSinCapturarla() {
        when(tareaFirmaService.firmarEnServidor(any(), any(), any()))
                .thenThrow(new ValidationException(MENSAJE_NO_SE_HAN_PODIDO_FIRMAR));

        ValidationException excepcion = assertThrows(ValidationException.class,
                () -> controller.firmarEnServidor(actionRequest, actionResponse));

        assertEquals(MENSAJE_NO_SE_HAN_PODIDO_FIRMAR, excepcion.getMessage());
        verify(actionResponse, never()).setError(anyString());
    }

    @Test
    void firmarEnServidor_peticionValida_noMontaNingunaRespuestaEnElActionResponse() {
        when(tareaFirmaService.firmarEnServidor(any(), any(), any())).thenReturn(tareaFirmaEnBaseDeDatos);

        controller.firmarEnServidor(actionRequest, actionResponse);

        verifyNoInteractions(actionResponse);
    }

    /* ------------------------------------------------------------------ */
    /* La tarea queda ERRONEA porque falló el aviso                       */
    /* ------------------------------------------------------------------ */

    /** Lo que devuelve el servicio cuando falló el aviso: la tarea releída, ya ERRONEA. */
    private static TareaFirma tareaFirmaErronea() {
        TareaFirma tareaFirmaErronea = new TareaFirma();
        tareaFirmaErronea.setId(ID_TAREA);
        tareaFirmaErronea.setEstadoTareaFirma(EstadoTareaFirma.ERRONEA);
        return tareaFirmaErronea;
    }

    @Test
    void firmarEnServidor_laTareaQuedaErronea_avisaAlFirmanteConUnInfoParaQueElGrupoSigaConElForceBack() {
        when(tareaFirmaService.firmarEnServidor(any(), any(), any())).thenReturn(tareaFirmaErronea());

        controller.firmarEnServidor(actionRequest, actionResponse);

        verify(actionResponse).setInfo(anyString());
        verify(actionResponse, never()).setError(anyString());
    }

    @Test
    void marcarComoFirmada_laTareaQuedaErronea_avisaAlFirmanteConUnInfo() {
        when(tareaFirmaService.marcarComoFirmada(any(), any())).thenReturn(tareaFirmaErronea());

        controller.marcarComoFirmada(actionRequest, actionResponse);

        verify(actionResponse).setInfo(anyString());
        verify(actionResponse, never()).setError(anyString());
    }

    @Test
    void marcarComoRechazada_laTareaQuedaErronea_avisaAlFirmanteConUnInfo() {
        when(tareaFirmaService.marcarComoRechazada(any(), any())).thenReturn(tareaFirmaErronea());

        controller.marcarComoRechazada(actionRequest, actionResponse);

        verify(actionResponse).setInfo(anyString());
        verify(actionResponse, never()).setError(anyString());
    }

    @Test
    void marcarComoRechazada_laTareaQuedaRechazada_noAvisaDeNada() {
        tareaFirmaEnBaseDeDatos.setEstadoTareaFirma(EstadoTareaFirma.RECHAZADO);
        when(tareaFirmaService.marcarComoRechazada(any(), any())).thenReturn(tareaFirmaEnBaseDeDatos);

        controller.marcarComoRechazada(actionRequest, actionResponse);

        verifyNoInteractions(actionResponse);
    }
}

package com.educaflow.tramites.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.axelor.db.JpaRepository;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.validation.messages.BusinessException;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.Profile;
import com.educaflow.subsystem.expedientes.db.PruebaV1;
import com.educaflow.subsystem.firmas.db.DocumentoFirma;
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.tramitador.service.TramitadorService;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext;
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State;
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CallbackTareaFirmaOperacionesTest {

    private static final String CAMPO_DOCUMENTO = "pdfResolucionFirmada";
    private static final String EVENTO = "FIRMAR";
    private static final String UID_ESTADO = "uid-1";
    private static final long ID_EXPEDIENTE = 42L;

    @Mock
    private ModelServiceFactory modelServiceFactory;

    @Mock
    private TramitadorService tramitadorService;

    @InjectMocks
    private CallbackTareaFirmaOperaciones callbackTareaFirmaOperaciones;

    private final PruebaV1 expediente = new PruebaV1();

    @SuppressWarnings("unchecked")
    private final JpaRepository<PruebaV1> repository = mock(JpaRepository.class);

    private static ReferenciaEstadoExpediente referencia() {
        Expediente expediente = mock(Expediente.class);
        when(expediente.getId()).thenReturn(ID_EXPEDIENTE);
        when(expediente.getUidEstado()).thenReturn(UID_ESTADO);

        return ReferenciaEstadoExpediente.of(expediente);
    }

    private static TareaFirma firmadaCon(MetaFile documentoFirmado) {
        DocumentoFirma documentoFirma = new DocumentoFirma();
        documentoFirma.setDocumentoFirmado(documentoFirmado);
        TareaFirma tareaFirma = new TareaFirma();
        tareaFirma.setEstadoTareaFirma(EstadoTareaFirma.FIRMADO);
        tareaFirma.setDocumentosFirma(List.of(documentoFirma));

        return tareaFirma;
    }

    @Test
    void getExpediente_elExpedienteExiste_loDevuelve() {
        ReferenciaEstadoExpediente referencia = referencia();
        when(repository.find(ID_EXPEDIENTE)).thenReturn(expediente);

        assertSame(expediente, callbackTareaFirmaOperaciones.getExpediente(new TareaFirma(), referencia, repository));
    }

    @Test
    void getExpediente_elExpedienteNoExiste_lanzaIllegalState() {
        ReferenciaEstadoExpediente referencia = referencia();
        when(repository.find(ID_EXPEDIENTE)).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> callbackTareaFirmaOperaciones.getExpediente(new TareaFirma(), referencia, repository));
    }

    @Test
    void getRequestData_tareaFirmada_llevaElIdDelDocumentoFirmadoEnElCampoIndicado() {
        MetaFile documentoFirmado = new MetaFile();
        documentoFirmado.setId(7L);

        Map<String, Object> requestData = callbackTareaFirmaOperaciones.getRequestData(firmadaCon(documentoFirmado), CAMPO_DOCUMENTO);

        assertEquals(Map.of(CAMPO_DOCUMENTO, Map.of("id", 7L)), requestData);
    }

    @Test
    void getRequestData_tareaRechazada_vaVacio() {
        TareaFirma tareaFirma = new TareaFirma();
        tareaFirma.setEstadoTareaFirma(EstadoTareaFirma.RECHAZADO);

        assertTrue(callbackTareaFirmaOperaciones.getRequestData(tareaFirma, CAMPO_DOCUMENTO).isEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoTareaFirma.class, names = {"PENDIENTE", "ERRONEA"})
    void getRequestData_tareaSinResolver_lanzaIllegalState(EstadoTareaFirma estadoTareaFirma) {
        TareaFirma tareaFirma = new TareaFirma();
        tareaFirma.setEstadoTareaFirma(estadoTareaFirma);

        assertThrows(IllegalStateException.class, () -> callbackTareaFirmaOperaciones.getRequestData(tareaFirma, CAMPO_DOCUMENTO));
    }

    @Test
    void dispararEvento_llamaAlTramitadorConElUidEstadoDeLaReferenciaYElPerfilDelEstado() throws BusinessException {
        State estado = mock(State.class);
        when(estado.getProfile()).thenReturn(Profile.TRAMITADOR);
        Map<String, Object> requestData = Map.of(CAMPO_DOCUMENTO, Map.of("id", 7L));

        try (MockedStatic<ExpedienteUtil> expedienteUtil = Mockito.mockStatic(ExpedienteUtil.class)) {
            expedienteUtil.when(() -> ExpedienteUtil.getState(expediente)).thenReturn(estado);

            callbackTareaFirmaOperaciones.dispararEvento(expediente, UID_ESTADO, EVENTO, requestData);
        }

        ArgumentCaptor<EventContext> eventContext = ArgumentCaptor.forClass(EventContext.class);
        verify(tramitadorService).triggerEvent(eq(expediente), eq(EVENTO), eq(requestData), eventContext.capture());
        assertEquals(UID_ESTADO, eventContext.getValue().getUidEstado());
        assertEquals(Profile.TRAMITADOR, eventContext.getValue().getProfile());
    }

    /** Si se tragara la excepción, la tarea quedaría firmada sin que el expediente se enterase. */
    @Test
    void dispararEvento_elTramitadorRechazaElEvento_lanzaIllegalState() throws BusinessException {
        State estado = mock(State.class);
        doThrow(new BusinessException("rechazado")).when(tramitadorService).triggerEvent(eq(expediente), eq(EVENTO), any(), any());

        try (MockedStatic<ExpedienteUtil> expedienteUtil = Mockito.mockStatic(ExpedienteUtil.class)) {
            expedienteUtil.when(() -> ExpedienteUtil.getState(expediente)).thenReturn(estado);

            assertThrows(IllegalStateException.class, () -> callbackTareaFirmaOperaciones.dispararEvento(expediente, UID_ESTADO, EVENTO, Map.of()));
        }
    }
}

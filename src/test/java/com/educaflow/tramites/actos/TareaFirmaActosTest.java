package com.educaflow.tramites.actos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.axelor.auth.db.User;
import com.axelor.auth.service.UserService;
import com.axelor.db.JpaRepository;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.expedientes.db.Expediente;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil;
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaInsertDTO;
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier;
import com.educaflow.subsystem.firmas.service.TareaFirmaService;
import com.educaflow.tramites.operaciones.CallbackTareaFirmaOperaciones;
import com.educaflow.tramites.operaciones.ReferenciaEstadoExpediente;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TareaFirmaActosTest {

    private static final String CAMPO_FIRMA = "firmaDirector";
    private static final String ASUNTO = "Resolución del expediente";
    private static final String EVENTO_FIRMADO = "FIRMAR";
    private static final String EVENTO_RECHAZADO = "RECHAZAR_FIRMA";
    private static final String UID_ESTADO = "uid-1";

    @Mock
    private ModelServiceFactory modelServiceFactory;

    @Mock
    private CallbackTareaFirmaOperaciones callbackTareaFirmaOperaciones;

    @Mock
    private UserService userService;

    @Mock
    private TareaFirmaService tareaFirmaService;

    @InjectMocks
    private TareaFirmaActos tareaFirmaActos;

    private final Centro centro = new Centro();
    private final ExpedienteResoluble expediente = new ExpedienteResoluble();

    @SuppressWarnings("unchecked")
    private final JpaRepository<ExpedienteResoluble> repository = mock(JpaRepository.class);

    private static ReferenciaEstadoExpediente referencia() {
        Expediente expediente = mock(Expediente.class);
        when(expediente.getUidEstado()).thenReturn(UID_ESTADO);

        return ReferenciaEstadoExpediente.of(expediente);
    }

    private static TareaFirma tareaEn(EstadoTareaFirma estado) {
        TareaFirma tareaFirma = new TareaFirma();
        tareaFirma.setEstadoTareaFirma(estado);

        return tareaFirma;
    }

    @Test
    void exigeCargoCubierto_nadieOstentaElCargo_propagaElErrorDeConfiguracion() {
        expediente.setCentro(centro);
        when(modelServiceFactory.resolve(User.class)).thenReturn(userService);
        when(userService.getByCentroAndCargo(centro, CargoCodigo.DIRECTOR)).thenThrow(new RuntimeException("sin director"));

        assertThrows(RuntimeException.class, () -> tareaFirmaActos.exigeCargoCubierto(expediente, CargoCodigo.DIRECTOR));
    }

    @Test
    void ponerResolucionAFirmar_creaLaTareaDelUsuarioDelCargoConLaResolucionYLaReferenciaAlExpediente() {
        User director = new User();
        MetaFile resolucion = new MetaFile();
        resolucion.setFileType(MetaFileHelper.PDF_MIME_TYPE);
        expediente.setCentro(centro);
        expediente.setId(42L);
        expediente.setUidEstado(UID_ESTADO);
        expediente.setPdfResolucion(resolucion);
        when(modelServiceFactory.resolve(User.class)).thenReturn(userService);
        when(modelServiceFactory.resolve(TareaFirma.class)).thenReturn(tareaFirmaService);
        when(userService.getByCentroAndCargo(centro, CargoCodigo.DIRECTOR)).thenReturn(director);
        DocumentoPdf resolucionPdf = mock(DocumentoPdf.class);
        when(resolucionPdf.getNombreCamposFirmaVacios()).thenReturn(List.of(CAMPO_FIRMA));

        try (MockedStatic<MetaFileHelper> metaFileHelper = Mockito.mockStatic(MetaFileHelper.class)) {
            metaFileHelper.when(() -> MetaFileHelper.isPdf(resolucion)).thenReturn(true);
            metaFileHelper.when(() -> MetaFileHelper.getDocumentoPdf(resolucion)).thenReturn(resolucionPdf);

            tareaFirmaActos.ponerResolucionAFirmar(expediente, CargoCodigo.DIRECTOR, CAMPO_FIRMA, ASUNTO, Notifier.class);
        }

        ArgumentCaptor<TareaFirmaInsertDTO> tarea = ArgumentCaptor.forClass(TareaFirmaInsertDTO.class);
        verify(tareaFirmaService).insert(tarea.capture());
        ReferenciaEstadoExpediente referencia = (ReferenciaEstadoExpediente) tarea.getValue().callBackData();
        assertAll(
                () -> assertSame(director, tarea.getValue().firmante()),
                () -> assertSame(centro, tarea.getValue().centro()),
                () -> assertEquals(List.of(resolucion), tarea.getValue().documentos()),
                () -> assertEquals(ASUNTO, tarea.getValue().motivoFirma()),
                () -> assertEquals(CAMPO_FIRMA, tarea.getValue().nombreCampoFirma()),
                () -> assertEquals(Notifier.class, tarea.getValue().firmaNotifierClass()),
                () -> assertEquals(42L, referencia.getIdExpediente()),
                () -> assertEquals(UID_ESTADO, referencia.getUidEstado()));
    }

    @Test
    void atenderResultado_tareaFirmada_disparaElEventoFirmadoConElDocumentoSinAnotarNada() {
        TareaFirma tareaFirma = tareaEn(EstadoTareaFirma.FIRMADO);
        ReferenciaEstadoExpediente referencia = referencia();
        Map<String, Object> requestData = Map.of("pdfResolucionFirmada", Map.of("id", 7L));
        when(callbackTareaFirmaOperaciones.getExpediente(tareaFirma, referencia, repository)).thenReturn(expediente);
        when(callbackTareaFirmaOperaciones.getRequestData(tareaFirma, "pdfResolucionFirmada")).thenReturn(requestData);

        try (MockedStatic<ExpedienteNotasUtil> notas = Mockito.mockStatic(ExpedienteNotasUtil.class)) {
            tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, referencia, repository, EVENTO_FIRMADO, EVENTO_RECHAZADO);

            notas.verifyNoInteractions();
        }

        verify(callbackTareaFirmaOperaciones).dispararEvento(expediente, UID_ESTADO, EVENTO_FIRMADO, requestData);
    }

    @Test
    void atenderResultado_tareaRechazadaConMotivo_anotaElMotivoYDisparaElEventoRechazado() {
        TareaFirma tareaFirma = tareaEn(EstadoTareaFirma.RECHAZADO);
        tareaFirma.setMotivoRechazo("La fecha es incorrecta");

        assertTrue(notaAlRechazar(tareaFirma).contains("La fecha es incorrecta"));
    }

    @Test
    void atenderResultado_tareaRechazadaSinMotivo_anotaElTextoPorDefecto() {
        TareaFirma tareaFirma = tareaEn(EstadoTareaFirma.RECHAZADO);
        tareaFirma.setMotivoRechazo(" ");

        assertTrue(notaAlRechazar(tareaFirma).contains("Se ha rechazado firmar la resolución sin indicar el motivo"));
    }

    @Test
    void atenderResultado_tareaPendiente_lanzaIllegalStateSinDispararEvento() {
        TareaFirma tareaFirma = tareaEn(EstadoTareaFirma.PENDIENTE);
        ReferenciaEstadoExpediente referencia = referencia();
        when(callbackTareaFirmaOperaciones.getExpediente(tareaFirma, referencia, repository)).thenReturn(expediente);

        assertThrows(IllegalStateException.class, () -> tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, referencia, repository, EVENTO_FIRMADO, EVENTO_RECHAZADO));

        verify(callbackTareaFirmaOperaciones, never()).dispararEvento(any(), anyString(), anyString(), any());
    }

    /** Atiende el rechazo y devuelve la nota que ha dejado en el expediente, comprobando que dispara el evento rechazado. */
    private String notaAlRechazar(TareaFirma tareaFirma) {
        ReferenciaEstadoExpediente referencia = referencia();
        when(callbackTareaFirmaOperaciones.getExpediente(tareaFirma, referencia, repository)).thenReturn(expediente);
        when(callbackTareaFirmaOperaciones.getRequestData(tareaFirma, "pdfResolucionFirmada")).thenReturn(Map.of());
        ArgumentCaptor<String> nota = ArgumentCaptor.forClass(String.class);

        try (MockedStatic<ExpedienteNotasUtil> notas = Mockito.mockStatic(ExpedienteNotasUtil.class);
             MockedStatic<I18n> i18n = Mockito.mockStatic(I18n.class)) {
            i18n.when(() -> I18n.get(anyString())).thenAnswer(invocacion -> invocacion.getArgument(0));

            tareaFirmaActos.atenderResultadoDeLaTareaDeFirma(tareaFirma, referencia, repository, EVENTO_FIRMADO, EVENTO_RECHAZADO);

            notas.verify(() -> ExpedienteNotasUtil.addNote(eq(expediente), nota.capture()));
        }

        verify(callbackTareaFirmaOperaciones).dispararEvento(expediente, UID_ESTADO, EVENTO_RECHAZADO, Map.of());

        return nota.getValue();
    }

    private static final class Notifier implements TareaFirmaNotifier {
        @Override
        public void notify(TareaFirma tareaFirma, Object callBackData) {
        }
    }
}

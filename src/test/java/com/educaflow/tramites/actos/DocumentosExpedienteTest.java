package com.educaflow.tramites.actos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.util.MetaFileUtil;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.tramites.operaciones.PdfOperaciones;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DocumentosExpedienteTest {

    private static final LocalDateTime FECHA_ANTERIOR = LocalDateTime.of(2026, 9, 1, 10, 0);

    @Mock
    private PdfOperaciones pdfOperaciones;

    @InjectMocks
    private DocumentosExpediente documentosExpediente;

    private final ExpedienteResoluble expediente = new ExpedienteResoluble();
    private final DocumentoPdf documentoPdf = mock(DocumentoPdf.class);
    private final MetaFile metaFile = new MetaFile();

    @Test
    void generarSolicitud_guardaElPdfConLaFechaDeAhora() {
        try (MockedStatic<MetaFileHelper> metaFileHelper = Mockito.mockStatic(MetaFileHelper.class)) {
            metaFileHelper.when(() -> MetaFileHelper.createMetaFile(documentoPdf)).thenReturn(metaFile);

            documentosExpediente.generarSolicitud(expediente, documentoPdf);
        }

        assertAll(
                () -> assertSame(metaFile, expediente.getPdfSolicitud()),
                () -> assertNotNull(expediente.getFechaHoraPdfSolicitud()));
    }

    @Test
    void generarSolicitudConJustificante_guardaLaSolicitudConElJustificanteDetras() {
        MetaFile justificante = new MetaFile();
        DocumentoPdf justificantePdf = mock(DocumentoPdf.class);
        DocumentoPdf solicitudConJustificante = mock(DocumentoPdf.class);
        when(documentoPdf.anyadirDocumentoPdf(justificantePdf)).thenReturn(solicitudConJustificante);

        try (MockedStatic<MetaFileHelper> metaFileHelper = Mockito.mockStatic(MetaFileHelper.class)) {
            metaFileHelper.when(() -> MetaFileHelper.getDocumentoPdfFromImagenOrPdf(justificante)).thenReturn(justificantePdf);
            metaFileHelper.when(() -> MetaFileHelper.createMetaFile(solicitudConJustificante)).thenReturn(metaFile);

            documentosExpediente.generarSolicitudConJustificante(expediente, documentoPdf, justificante);
        }

        assertAll(
                () -> assertSame(metaFile, expediente.getPdfSolicitud()),
                () -> assertNotNull(expediente.getFechaHoraPdfSolicitud()));
    }

    @Test
    void recibirSolicitudEscaneada_laFechaEsLaDeSubidaDelFichero() {
        MetaFile escaneado = mock(MetaFile.class);
        when(escaneado.getCreatedOn()).thenReturn(FECHA_ANTERIOR);
        expediente.setPdfSolicitudFirmada(escaneado);

        documentosExpediente.recibirSolicitudEscaneada(expediente);

        assertSame(FECHA_ANTERIOR, expediente.getFechaHoraPdfSolicitudFirmada());
    }

    @Test
    void recibirSolicitudEscaneada_sinEscaneado_lanzaNullPointer() {
        assertThrows(NullPointerException.class, () -> documentosExpediente.recibirSolicitudEscaneada(expediente));
    }

    @Test
    void descartarSolicitudFirmada_anulaElPdfYSuFecha() {
        expediente.setPdfSolicitudFirmada(metaFile);
        expediente.setFechaHoraPdfSolicitudFirmada(FECHA_ANTERIOR);

        documentosExpediente.descartarSolicitudFirmada(expediente);

        assertAll(
                () -> assertNull(expediente.getPdfSolicitudFirmada()),
                () -> assertNull(expediente.getFechaHoraPdfSolicitudFirmada()));
    }

    @Test
    void generarResolucion_guardaElPdfConLaFechaDeAhora() {
        try (MockedStatic<MetaFileHelper> metaFileHelper = Mockito.mockStatic(MetaFileHelper.class)) {
            metaFileHelper.when(() -> MetaFileHelper.createMetaFile(documentoPdf)).thenReturn(metaFile);

            documentosExpediente.generarResolucion(expediente, documentoPdf);
        }

        assertAll(
                () -> assertSame(metaFile, expediente.getPdfResolucion()),
                () -> assertNotNull(expediente.getFechaHoraPdfResolucion()));
    }

    @Test
    void descartarResolucion_anulaElPdfYSuFecha() {
        expediente.setPdfResolucion(metaFile);
        expediente.setFechaHoraPdfResolucion(FECHA_ANTERIOR);

        documentosExpediente.descartarResolucion(expediente);

        assertAll(
                () -> assertNull(expediente.getPdfResolucion()),
                () -> assertNull(expediente.getFechaHoraPdfResolucion()));
    }

    @Test
    void recogerResolucionFirmada_elExpedienteSeQuedaUnaCopiaConLaFechaDeSuUltimaFirma() {
        MetaFile copia = new MetaFile();
        LocalDateTime fechaUltimaFirma = LocalDateTime.of(2026, 9, 2, 12, 30);
        expediente.setPdfResolucionFirmada(metaFile);
        when(pdfOperaciones.getFechaUltimaFirma(copia)).thenReturn(fechaUltimaFirma);

        try (MockedStatic<MetaFileUtil> metaFileUtil = Mockito.mockStatic(MetaFileUtil.class)) {
            metaFileUtil.when(() -> MetaFileUtil.cloneMetaFile(metaFile)).thenReturn(copia);

            documentosExpediente.recogerResolucionFirmada(expediente);
        }

        assertAll(
                () -> assertSame(copia, expediente.getPdfResolucionFirmada()),
                () -> assertSame(fechaUltimaFirma, expediente.getFechaHoraPdfResolucionFirmada()));
    }

    @Test
    void tomarResolucionFirmadaComoBorrador_laCopiaEsLaResolucionNuevaYLaFirmadaSeDescarta() {
        MetaFile copia = new MetaFile();
        expediente.setPdfResolucionFirmada(metaFile);
        expediente.setFechaHoraPdfResolucionFirmada(FECHA_ANTERIOR);

        try (MockedStatic<MetaFileUtil> metaFileUtil = Mockito.mockStatic(MetaFileUtil.class)) {
            metaFileUtil.when(() -> MetaFileUtil.cloneMetaFile(metaFile)).thenReturn(copia);

            documentosExpediente.tomarResolucionFirmadaComoBorrador(expediente);
        }

        assertAll(
                () -> assertSame(copia, expediente.getPdfResolucion()),
                () -> assertNotNull(expediente.getFechaHoraPdfResolucion()),
                () -> assertNull(expediente.getPdfResolucionFirmada()),
                () -> assertNull(expediente.getFechaHoraPdfResolucionFirmada()));
    }
}

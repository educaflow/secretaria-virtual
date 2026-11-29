package com.educaflow.tramites.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.infrastructure.pdf.ResultadoFirma;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

class PdfOperacionesTest {

    private final PdfOperaciones pdfOperaciones = new PdfOperaciones();

    private final MetaFile metaFile = new MetaFile();
    private final DocumentoPdf documentoPdf = mock(DocumentoPdf.class);

    @Test
    void getFechaUltimaFirma_variasFirmasEnCualquierOrden_devuelveLaMasReciente() {
        LocalDateTime fechaPrimeraFirma = LocalDateTime.of(2026, 9, 1, 10, 0);
        LocalDateTime fechaUltimaFirma = LocalDateTime.of(2026, 9, 2, 12, 30);
        List<ResultadoFirma> firmas = List.of(firmaConFecha(fechaUltimaFirma), firmaConFecha(fechaPrimeraFirma));
        when(documentoPdf.getFirmasPdf()).thenReturn(firmas);

        try (MockedStatic<MetaFileHelper> metaFileHelper = Mockito.mockStatic(MetaFileHelper.class)) {
            metaFileHelper.when(() -> MetaFileHelper.getDocumentoPdf(metaFile)).thenReturn(documentoPdf);

            assertEquals(fechaUltimaFirma, pdfOperaciones.getFechaUltimaFirma(metaFile));
        }
    }

    @Test
    void getFechaUltimaFirma_pdfSinFirmas_lanzaIllegalState() {
        when(documentoPdf.getFirmasPdf()).thenReturn(List.of());

        try (MockedStatic<MetaFileHelper> metaFileHelper = Mockito.mockStatic(MetaFileHelper.class)) {
            metaFileHelper.when(() -> MetaFileHelper.getDocumentoPdf(metaFile)).thenReturn(documentoPdf);

            assertThrows(IllegalStateException.class, () -> pdfOperaciones.getFechaUltimaFirma(metaFile));
        }
    }

    private static ResultadoFirma firmaConFecha(LocalDateTime fechaFirma) {
        ResultadoFirma resultadoFirma = mock(ResultadoFirma.class);
        when(resultadoFirma.getFechaFirma()).thenReturn(fechaFirma);
        return resultadoFirma;
    }
}

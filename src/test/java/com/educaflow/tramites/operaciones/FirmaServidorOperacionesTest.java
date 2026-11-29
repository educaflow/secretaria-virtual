package com.educaflow.tramites.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.criptografia.AlmacenClave;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.CampoFirma;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.criptografia.db.CertificadoDigital;
import com.educaflow.subsystem.criptografia.service.CertificadoDigitalService;
import com.educaflow.subsystem.criptografia.service.FirmaEnServidorService;
import com.educaflow.subsystem.criptografia.service.SituacionFirma;
import java.util.Optional;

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

@ExtendWith(MockitoExtension.class)
class FirmaServidorOperacionesTest {

    private static final String DNI = "93882914L";
    private static final String CLAVE = "clave";
    private static final String CAMPO_FIRMA = "firmaSolicitante";

    @Mock
    private FirmaEnServidorService firmaEnServidorService;

    @Mock
    private ModelServiceFactory modelServiceFactory;

    @Mock
    private CertificadoDigitalService certificadoDigitalService;

    @InjectMocks
    private FirmaServidorOperaciones firmaServidorOperaciones;

    private MockedStatic<MetaFileHelper> metaFileHelperMock;

    private final MetaFile pdfOriginalMetaFile = new MetaFile();
    private final MetaFile pdfFirmadoMetaFile = new MetaFile();
    private final DocumentoPdf pdfOriginal = mock(DocumentoPdf.class);
    private final DocumentoPdf pdfFirmado = mock(DocumentoPdf.class);

    @BeforeEach
    void preparar() {
        metaFileHelperMock = Mockito.mockStatic(MetaFileHelper.class);
        when(modelServiceFactory.resolve(CertificadoDigital.class)).thenReturn(certificadoDigitalService);
    }

    @AfterEach
    void cerrarEstaticos() {
        metaFileHelperMock.close();
    }

    @Test
    void firmarSiCorresponde_firmaEnServidor_devuelveElDocumentoFirmadoEnElCampoIndicado() {
        when(certificadoDigitalService.getSituacionFirmaByDni(DNI)).thenReturn(SituacionFirma.FICHERO_SIN_CLAVE);
        metaFileHelperMock.when(() -> MetaFileHelper.getDocumentoPdf(pdfOriginalMetaFile)).thenReturn(pdfOriginal);
        metaFileHelperMock.when(() -> MetaFileHelper.createMetaFile(pdfFirmado)).thenReturn(pdfFirmadoMetaFile);
        when(firmaEnServidorService.firmar(eq(DNI), eq(CLAVE), eq(pdfOriginal), any(CampoFirma.class))).thenReturn(pdfFirmado);

        Optional<MetaFile> firmado = firmaServidorOperaciones.firmarSiCorresponde(DNI, CLAVE, pdfOriginalMetaFile, CAMPO_FIRMA);

        assertSame(pdfFirmadoMetaFile, firmado.orElseThrow());
        verify(firmaEnServidorService).firmar(eq(DNI), eq(CLAVE), eq(pdfOriginal), Mockito.argThat(campoFirma -> CAMPO_FIRMA.equals(campoFirma.getNombreCampo())));
    }

    @Test
    void firmarSiCorresponde_firmaConAutoFirma_devuelveVacioSinFirmar() {
        when(certificadoDigitalService.getSituacionFirmaByDni(DNI)).thenReturn(SituacionFirma.SIN_CERTIFICADO);

        Optional<MetaFile> firmado = firmaServidorOperaciones.firmarSiCorresponde(DNI, CLAVE, pdfOriginalMetaFile, CAMPO_FIRMA);

        assertTrue(firmado.isEmpty());
        verifyNoInteractions(firmaEnServidorService);
    }

    @Test
    void firmarConCertificadoDelCargo_firmaConElAlmacenDelCargoEnElCentroYDevuelveElDocumentoFirmado() {
        Centro centro = new Centro();
        AlmacenClave almacenClave = mock(AlmacenClave.class);
        when(certificadoDigitalService.getAlmacenClaveByCentroCargo(centro, CargoCodigo.DIRECTOR)).thenReturn(almacenClave);
        when(pdfOriginal.firmar(eq(almacenClave), any(CampoFirma.class))).thenReturn(pdfFirmado);
        metaFileHelperMock.when(() -> MetaFileHelper.createMetaFile(pdfFirmado)).thenReturn(pdfFirmadoMetaFile);

        MetaFile firmado = firmaServidorOperaciones.firmarConCertificadoDelCargo(pdfOriginal, centro, CargoCodigo.DIRECTOR, CAMPO_FIRMA);

        assertSame(pdfFirmadoMetaFile, firmado);
        ArgumentCaptor<CampoFirma> campoFirma = ArgumentCaptor.forClass(CampoFirma.class);
        verify(pdfOriginal).firmar(eq(almacenClave), campoFirma.capture());
        assertEquals(CAMPO_FIRMA, campoFirma.getValue().getNombreCampo());
    }
}

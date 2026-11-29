package com.educaflow.tramites.actos;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.axelor.auth.db.User;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.util.SecurityUtil;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.tramites.operaciones.FirmaServidorOperaciones;
import com.educaflow.tramites.operaciones.PdfOperaciones;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
class FirmaActosTest {

    private static final String DNI = "93882914L";
    private static final String CLAVE = "clave";
    private static final String CAMPO_FIRMA = "firmaSolicitante";
    private static final LocalDateTime FECHA_ULTIMA_FIRMA = LocalDateTime.of(2026, 9, 2, 12, 30);

    @Mock
    private FirmaServidorOperaciones firmaServidorOperaciones;

    @Mock
    private PdfOperaciones pdfOperaciones;

    @InjectMocks
    private FirmaActos firmaActos;

    private MockedStatic<SecurityUtil> securityUtilMock;

    private final ExpedienteResoluble expediente = new ExpedienteResoluble();
    private final MetaFile solicitud = new MetaFile();
    private final MetaFile solicitudFirmada = new MetaFile();

    @BeforeEach
    void preparar() {
        User usuario = new User();
        usuario.setDni(DNI);
        securityUtilMock = Mockito.mockStatic(SecurityUtil.class, Mockito.withSettings().strictness(Strictness.LENIENT));
        securityUtilMock.when(SecurityUtil::getUser).thenReturn(usuario);

        expediente.setPdfSolicitud(solicitud);
        expediente.setClaveCertificado(CLAVE);
    }

    @AfterEach
    void cerrarEstaticos() {
        securityUtilMock.close();
    }

    @Test
    void firmarSolicitud_firmaEnServidor_dejaLaFirmadaConLaFechaDeSuUltimaFirmaSinTocarLaOriginalYBorraLaClave() {
        when(firmaServidorOperaciones.firmarSiCorresponde(DNI, CLAVE, solicitud, CAMPO_FIRMA)).thenReturn(Optional.of(solicitudFirmada));
        when(pdfOperaciones.getFechaUltimaFirma(solicitudFirmada)).thenReturn(FECHA_ULTIMA_FIRMA);

        firmaActos.firmarSolicitud(expediente, CAMPO_FIRMA);

        assertAll(
                () -> assertSame(solicitudFirmada, expediente.getPdfSolicitudFirmada()),
                () -> assertSame(FECHA_ULTIMA_FIRMA, expediente.getFechaHoraPdfSolicitudFirmada()),
                () -> assertSame(solicitud, expediente.getPdfSolicitud()),
                () -> assertNull(expediente.getClaveCertificado()));
    }

    @Test
    void firmarSolicitud_firmaConAutoFirma_conservaLaFirmadaQueLlegoYLaFecha() {
        expediente.setPdfSolicitudFirmada(solicitudFirmada);
        when(firmaServidorOperaciones.firmarSiCorresponde(DNI, CLAVE, solicitud, CAMPO_FIRMA)).thenReturn(Optional.empty());
        when(pdfOperaciones.getFechaUltimaFirma(solicitudFirmada)).thenReturn(FECHA_ULTIMA_FIRMA);

        firmaActos.firmarSolicitud(expediente, CAMPO_FIRMA);

        assertAll(
                () -> assertSame(solicitudFirmada, expediente.getPdfSolicitudFirmada()),
                () -> assertSame(FECHA_ULTIMA_FIRMA, expediente.getFechaHoraPdfSolicitudFirmada()),
                () -> assertNull(expediente.getClaveCertificado()));
    }

    @Test
    void firmarSolicitud_fallaLaFirma_borraLaClaveIgualmente() {
        when(firmaServidorOperaciones.firmarSiCorresponde(DNI, CLAVE, solicitud, CAMPO_FIRMA)).thenThrow(new IllegalStateException("clave incorrecta"));

        assertThrows(IllegalStateException.class, () -> firmaActos.firmarSolicitud(expediente, CAMPO_FIRMA));

        assertNull(expediente.getClaveCertificado());
    }

    @Test
    void firmarResolucionConCertificadoDelCargo_dejaLaFirmadaEnElExpedienteConLaFechaDeSuUltimaFirma() {
        Centro centro = new Centro();
        expediente.setCentro(centro);
        DocumentoPdf resolucionPdf = mock(DocumentoPdf.class);
        MetaFile resolucionFirmada = new MetaFile();
        when(firmaServidorOperaciones.firmarConCertificadoDelCargo(resolucionPdf, centro, CargoCodigo.DIRECTOR, CAMPO_FIRMA)).thenReturn(resolucionFirmada);
        when(pdfOperaciones.getFechaUltimaFirma(resolucionFirmada)).thenReturn(FECHA_ULTIMA_FIRMA);

        firmaActos.firmarResolucionConCertificadoDelCargo(expediente, resolucionPdf, CargoCodigo.DIRECTOR, CAMPO_FIRMA);

        assertAll(
                () -> assertSame(resolucionFirmada, expediente.getPdfResolucionFirmada()),
                () -> assertSame(FECHA_ULTIMA_FIRMA, expediente.getFechaHoraPdfResolucionFirmada()));
    }
}

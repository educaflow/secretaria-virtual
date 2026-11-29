package com.educaflow.tramites.actos;

import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.util.SecurityUtil;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.tramites.operaciones.FirmaServidorOperaciones;
import com.educaflow.tramites.operaciones.PdfOperaciones;
import com.google.inject.Inject;

public class FirmaActos {

    @Inject
    private FirmaServidorOperaciones firmaServidorOperaciones;

    @Inject
    private PdfOperaciones pdfOperaciones;


    /** La fecha es la de la última firma del PDF, se haya firmado en el servidor o en el equipo del usuario. */
    public void firmarSolicitud(ExpedienteResoluble expediente, String nombreCampoFirma) {
        try {
            firmaServidorOperaciones.firmarSiCorresponde(SecurityUtil.getUser().getDni(), expediente.getClaveCertificado(), expediente.getPdfSolicitud(), nombreCampoFirma).ifPresent(expediente::setPdfSolicitudFirmada);
            expediente.setFechaHoraPdfSolicitudFirmada(pdfOperaciones.getFechaUltimaFirma(expediente.getPdfSolicitudFirmada()));
        } finally {
            descartarClaveCertificado(expediente);
        }
    }

    public void firmarResolucionConCertificadoDelCargo(ExpedienteResoluble expediente, DocumentoPdf resolucionPdf, CargoCodigo cargo, String nombreCampoFirma) {
        expediente.setPdfResolucionFirmada(firmaServidorOperaciones.firmarConCertificadoDelCargo(resolucionPdf, expediente.getCentro(), cargo, nombreCampoFirma));
        expediente.setFechaHoraPdfResolucionFirmada(pdfOperaciones.getFechaUltimaFirma(expediente.getPdfResolucionFirmada()));
    }


    /****************************************************************************/
    /***************************** Métodos privados *****************************/
    /****************************************************************************/

    // Defensa en profundidad: el motor ya no deja entrar la clave en otro evento (la whitelist del validador) ni la devuelve al cliente (es transient y la pantalla relee el registro).
    private void descartarClaveCertificado(ExpedienteResoluble expediente) {
        expediente.setClaveCertificado(null);
    }

}

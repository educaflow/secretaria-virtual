package com.educaflow.tramites.actos;

import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.util.Convert;
import com.educaflow.base.util.MetaFileUtil;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import com.educaflow.tramites.operaciones.PdfOperaciones;
import com.google.inject.Inject;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Pasos del expediente sobre las parejas {@code pdf<X>} / {@code fechaHoraPdf<X>} de {@link ExpedienteResoluble}: no son actos de negocio,
 * son la única puerta para tocar esas parejas, de modo que ningún tipo pueda dejar un PDF sin su fecha. El orden en que un tipo los encadena es suyo.
 */
public class DocumentosExpediente {

    @Inject
    private PdfOperaciones pdfOperaciones;

    public void generarSolicitud(ExpedienteResoluble expediente, DocumentoPdf solicitudPdf) {
        expediente.setPdfSolicitud(MetaFileHelper.createMetaFile(solicitudPdf));
        expediente.setFechaHoraPdfSolicitud(LocalDateTime.now(Convert.defaultZoneId));
    }

    /** La solicitud lleva detrás el justificante, para que lo que se firma y se registra sea un único documento. */
    public void generarSolicitudConJustificante(ExpedienteResoluble expediente, DocumentoPdf solicitudPdf, MetaFile justificante) {
        generarSolicitud(expediente, solicitudPdf.anyadirDocumentoPdf(MetaFileHelper.getDocumentoPdfFromImagenOrPdf(justificante)));
    }

    /** El escaneado lo subió el usuario: la fecha de la solicitud firmada a mano es la de la subida. */
    public void recibirSolicitudEscaneada(ExpedienteResoluble expediente) {
        MetaFile escaneado = Objects.requireNonNull(expediente.getPdfSolicitudFirmada(), "El expediente no tiene la solicitud escaneada");

        expediente.setFechaHoraPdfSolicitudFirmada(escaneado.getCreatedOn());
    }

    public void descartarSolicitudFirmada(ExpedienteResoluble expediente) {
        expediente.setPdfSolicitudFirmada(null);
        expediente.setFechaHoraPdfSolicitudFirmada(null);
    }

    public void generarResolucion(ExpedienteResoluble expediente, DocumentoPdf resolucionPdf) {
        expediente.setPdfResolucion(MetaFileHelper.createMetaFile(resolucionPdf));
        expediente.setFechaHoraPdfResolucion(LocalDateTime.now(Convert.defaultZoneId));
    }

    public void descartarResolucion(ExpedienteResoluble expediente) {
        expediente.setPdfResolucion(null);
        expediente.setFechaHoraPdfResolucion(null);
    }

    /** El documento que llega es el de la tarea de firma, no del expediente: el expediente se queda una copia, que es la que se registra de salida. */
    public void recogerResolucionFirmada(ExpedienteResoluble expediente) {
        expediente.setPdfResolucionFirmada(MetaFileUtil.cloneMetaFile(expediente.getPdfResolucionFirmada()));
        expediente.setFechaHoraPdfResolucionFirmada(pdfOperaciones.getFechaUltimaFirma(expediente.getPdfResolucionFirmada()));
    }

    /** El documento que llega es el de la tarea de firma del firmante anterior, no del expediente: el siguiente firma una copia, que conserva vacío su hueco de firma. */
    public void tomarResolucionFirmadaComoBorrador(ExpedienteResoluble expediente) {
        expediente.setPdfResolucion(MetaFileUtil.cloneMetaFile(expediente.getPdfResolucionFirmada()));
        expediente.setFechaHoraPdfResolucion(LocalDateTime.now(Convert.defaultZoneId));
        expediente.setPdfResolucionFirmada(null);
        expediente.setFechaHoraPdfResolucionFirmada(null);
    }


    /****************************************************************************/
    /***************************** Métodos privados *****************************/
    /****************************************************************************/



}

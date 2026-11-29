package com.educaflow.tramites.operaciones;

import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.criptografia.AlmacenClave;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.CampoFirma;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.subsystem.common.db.Centro;
import com.educaflow.subsystem.common.db.CargoCodigo;
import com.educaflow.subsystem.criptografia.db.CertificadoDigital;
import com.educaflow.subsystem.criptografia.service.CertificadoDigitalService;
import com.educaflow.subsystem.criptografia.service.FirmaEnServidorService;
import com.educaflow.subsystem.criptografia.service.SituacionFirma;
import com.google.inject.Inject;

import java.util.Optional;

public class FirmaServidorOperaciones {

    @Inject
    private FirmaEnServidorService firmaEnServidorService;

    @Inject
    private ModelServiceFactory modelServiceFactory;


    /** Vacío si al DNI no le toca firmar en el servidor: con AutoFirma__!! el documento firmado ya llegó del equipo del usuario. */
    public Optional<MetaFile> firmarSiCorresponde(String dniFirmante, String claveCertificado, MetaFile documentoOriginal, String nombreCampoFirma) {
        CertificadoDigitalService certificadoDigitalService = (CertificadoDigitalService) modelServiceFactory.resolve(CertificadoDigital.class);
        SituacionFirma situacionFirma = certificadoDigitalService.getSituacionFirmaByDni(dniFirmante);
        if (situacionFirma.isFirmaEnServidor() == false) {
            return Optional.empty();
        }

        DocumentoPdf documentoPdfOriginal = MetaFileHelper.getDocumentoPdf(documentoOriginal);
        DocumentoPdf documentoPdfFirmado = firmaEnServidorService.firmar(dniFirmante, claveCertificado, documentoPdfOriginal, new CampoFirma(nombreCampoFirma));

        return Optional.of(MetaFileHelper.createMetaFile(documentoPdfFirmado));
    }

    public MetaFile firmarConCertificadoDelCargo(DocumentoPdf documentoPdf, Centro centro, CargoCodigo cargo, String nombreCampoFirma) {
        CertificadoDigitalService certificadoDigitalService = (CertificadoDigitalService) modelServiceFactory.resolve(CertificadoDigital.class);
        AlmacenClave almacenClaveCargo = certificadoDigitalService.getAlmacenClaveByCentroCargo(centro, cargo);
        DocumentoPdf documentoPdfFirmado = documentoPdf.firmar(almacenClaveCargo, new CampoFirma(nombreCampoFirma));

        return MetaFileHelper.createMetaFile(documentoPdfFirmado);
    }

}

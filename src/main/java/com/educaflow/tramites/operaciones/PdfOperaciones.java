package com.educaflow.tramites.operaciones;

import com.axelor.meta.db.MetaFile;
import com.educaflow.base.infrastructure.metafile.MetaFileHelper;
import com.educaflow.base.infrastructure.pdf.DocumentoPdf;
import com.educaflow.base.infrastructure.pdf.ResultadoFirma;

import java.time.LocalDateTime;
import java.util.Comparator;

public class PdfOperaciones {

    public LocalDateTime getFechaUltimaFirma(MetaFile pdf) {
        DocumentoPdf documentoPdf = MetaFileHelper.getDocumentoPdf(pdf);

        return documentoPdf.getFirmasPdf().stream()
                .map(ResultadoFirma::getFechaFirma)
                .max(Comparator.naturalOrder())
                .orElseThrow(() -> new IllegalStateException("El documento " + documentoPdf.getFileName() + " no tiene ninguna firma"));
    }

}

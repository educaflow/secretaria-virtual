package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1;

import com.educaflow.tramites.shared.callback.ReferenciaEstadoExpediente;
import com.axelor.auth.db.User;
import com.axelor.db.JpaRepository;
import com.axelor.db.modelservice.ModelServiceFactory;
import com.axelor.i18n.I18n;
import com.axelor.inject.Beans;
import com.educaflow.base.util.DniUtil;
import com.educaflow.base.util.TextUtil;
import com.educaflow.subsystem.common.db.Persona;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.subsystem.firmas.db.TareaFirma;
import com.educaflow.subsystem.firmas.service.TareaFirmaInsertDTO;
import com.educaflow.subsystem.firmas.service.TareaFirmaService;
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.firma.PhaseEventManagerImpl;

import java.util.List;

public final class AnulacionMatriculaCicloFormativoV1Util {

    private AnulacionMatriculaCicloFormativoV1Util() {
    }

    /* ------------------------------------------------------------------ */
    /* Validaciones                                                       */
    /* ------------------------------------------------------------------ */

    public static boolean esPresentadoEnPapelEnRepresentacion(AnulacionMatriculaCicloFormativoV1 expediente) {
        return Boolean.TRUE.equals(expediente.getPresentadoEnPapel()) && Boolean.TRUE.equals(expediente.getPresentadoEnRepresentacion());
    }

    public static boolean tieneIdentificadoAlSolicitante(AnulacionMatriculaCicloFormativoV1 expediente) {
        Persona solicitante = expediente.getPersonaSolicitante();
        if (solicitante == null) {
            throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene persona solicitante: la crea el Tramitador al dar de alta el expediente");
        }

        return (TextUtil.isNullOrBlank(solicitante.getApellidos()) == false)
                && (TextUtil.isNullOrBlank(solicitante.getNombre()) == false)
                && DniUtil.isValid(solicitante.getDni());
    }

    public static boolean esPresentadoEnRepresentacion(AnulacionMatriculaCicloFormativoV1 expediente) {
        return Boolean.TRUE.equals(expediente.getPresentadoEnRepresentacion());
    }

    /**
     * En representación quien presenta y el interesado son dos personas: si tienen el mismo DNI es que
     * el solicitante lo presenta para sí mismo, y para eso está el modo «para la persona que lo presenta».
     * Un DNI en blanco en cualquiera de los dos se da por válido: su obligatoriedad ya la exigen
     * {@code Required} y {@link #tieneIdentificadoAlSolicitante}.
     */
    public static boolean interesadoDistintoDelSolicitante(AnulacionMatriculaCicloFormativoV1 expediente) {
        Persona solicitante = expediente.getPersonaSolicitante();
        Persona interesada = expediente.getPersonaInteresada();
        if ((solicitante == null) || (interesada == null)) {
            throw new IllegalStateException("El expediente " + expediente.getNumeroExpediente() + " no tiene persona solicitante o interesada: las crea el Tramitador al dar de alta el expediente");
        }
        if (TextUtil.isNullOrBlank(solicitante.getDni()) || TextUtil.isNullOrBlank(interesada.getDni())) {
            return true;
        }

        return DniUtil.clean(solicitante.getDni()).equals(DniUtil.clean(interesada.getDni())) == false;
    }

    public static boolean sinOtraSolicitudEnCursoParaElMismoCiclo(AnulacionMatriculaCicloFormativoV1 expediente) {
        String cursoAcademico = expediente.getCursoAcademico();
        // Sin auto-flush: cuando la regla corre, el expediente gestionado ya lleva copiados los datos del cliente todavía sin validar,
        // y un flush de esta consulta sobre su misma tabla los persistiría aunque la validación acabe fallando.
        // Se filtra por el alumno y no por quien registra: quien registra solicitudes en papel lo hace para muchos alumnos.
        long otrasSolicitudesEnCurso = JpaRepository.of(AnulacionMatriculaCicloFormativoV1.class).all()
                .autoFlush(false)
                .filter("self.abierto = true AND self.personaInteresada.dni = :dni AND self.ciclo = :ciclo "
                        + "AND self.cursoAcademico = :curso AND self.id <> :id")
                .bind("dni", expediente.getPersonaInteresada().getDni())
                .bind("ciclo", expediente.getCiclo())
                .bind("curso", cursoAcademico)
                .bind("id", expediente.getId())
                .count();

        return otrasSolicitudesEnCurso == 0;
    }

    /* ------------------------------------------------------------------ */
    /* Firma de la resolución                                             */
    /* ------------------------------------------------------------------ */

    // El campoFirma del hueco que documentospdf/resolucion.xml deja bajo «El secretario / la secretaria».
    public static final String CAMPO_FIRMA_SECRETARIO = "firmaSecretario";

    // El campoFirma del hueco que documentospdf/resolucion.xml deja bajo «El director / la directora».
    public static final String CAMPO_FIRMA_DIRECTOR = "firmaDirector";

    /** Cuando firme o rechace, el subsistema de firmas llama al notify del PhaseEventManagerImpl de la fase FIRMA, que recupera el expediente del {@code callBackData} ({@link ReferenciaEstadoExpediente}). */
    public static void ponerResolucionAFirmar(AnulacionMatriculaCicloFormativoV1 expediente, User firmante, String campoFirma) {
        TareaFirmaService tareaFirmaService = (TareaFirmaService) Beans.get(ModelServiceFactory.class).resolve(TareaFirma.class);
        tareaFirmaService.insert(new TareaFirmaInsertDTO(
                firmante,
                expediente.getCentro(),
                List.of(expediente.getPdfResolucion()),
                I18n.get("Resolución de la solicitud de anulación de matrícula del expediente %s").formatted(expediente.getNumeroExpediente()),
                campoFirma,
                PhaseEventManagerImpl.class,
                ReferenciaEstadoExpediente.of(expediente)));
    }

}

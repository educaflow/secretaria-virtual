package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1;

import com.axelor.db.JpaRepository;
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1;
import com.educaflow.tramites.marco.vocabulario.ReglasDePersonas;

public final class AnulacionMatriculaCicloFormativoV1Util {

    private AnulacionMatriculaCicloFormativoV1Util() {
    }

    /* ------------------------------------------------------------------ */
    /* Validaciones                                                       */
    /* ------------------------------------------------------------------ */

    public static boolean esPresentadoEnRepresentacion(AnulacionMatriculaCicloFormativoV1 expediente) {
        return Boolean.TRUE.equals(expediente.getPresentadoEnRepresentacion());
    }

    public static boolean interesadoDistintoDelSolicitante(AnulacionMatriculaCicloFormativoV1 expediente) {
        return ReglasDePersonas.sonDosPersonas(expediente);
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

}

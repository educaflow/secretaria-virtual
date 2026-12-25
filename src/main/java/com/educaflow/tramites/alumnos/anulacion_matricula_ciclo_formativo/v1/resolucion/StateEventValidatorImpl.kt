package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.resolucion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.Tramite as AnulacionMatriculaCicloFormativoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventBack() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventResolver() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "RESOLVER")
}

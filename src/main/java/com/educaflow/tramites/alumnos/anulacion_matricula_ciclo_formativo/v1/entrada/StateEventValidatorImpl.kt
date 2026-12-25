package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.entrada

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.Tramite as AnulacionMatriculaCicloFormativoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventContinuar() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "CONTINUAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventBack() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "GUARDAR_DATOS")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventBack() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventPresentar() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "PRESENTAR")
}

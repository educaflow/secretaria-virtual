package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.entrada

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.Tramite as JustificacionFaltaProfesoradoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventContinuar() = JustificacionFaltaProfesoradoV1Tramite.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "CONTINUAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventBack() = JustificacionFaltaProfesoradoV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos() = JustificacionFaltaProfesoradoV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "GUARDAR_DATOS")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventBack() = JustificacionFaltaProfesoradoV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventPresentar() = JustificacionFaltaProfesoradoV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "PRESENTAR")
}

package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.entrada

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.convalidacion_modulos.v1.Tramite as ConvalidacionModulosV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventContinuar() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "CONTINUAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventDarPorDesistida() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "DAR_POR_DESISTIDA")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventBack() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "GUARDAR_DATOS")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventDarPorDesistida() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "DAR_POR_DESISTIDA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventBack() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventPresentar() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "PRESENTAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventDarPorDesistida() = ConvalidacionModulosV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "DAR_POR_DESISTIDA")
}

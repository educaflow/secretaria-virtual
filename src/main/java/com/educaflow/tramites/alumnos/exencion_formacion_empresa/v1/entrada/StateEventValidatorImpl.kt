package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.entrada

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite as ExencionFormacionEmpresaV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos() = ExencionFormacionEmpresaV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "GUARDAR_DATOS")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventDarPorDesistida() = ExencionFormacionEmpresaV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "DAR_POR_DESISTIDA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventBack() = ExencionFormacionEmpresaV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventPresentar() = ExencionFormacionEmpresaV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "PRESENTAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventDarPorDesistida() = ExencionFormacionEmpresaV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "DAR_POR_DESISTIDA")
}

package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.resolucion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.convalidacion_modulos.v1.Tramite as ConvalidacionModulosV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventResolver() = ConvalidacionModulosV1Tramite.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "RESOLVER")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventDesistir() = ConvalidacionModulosV1Tramite.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "DESISTIR")
}

package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.instruccion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.convalidacion_modulos.v1.Tramite as ConvalidacionModulosV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventInformar() = ConvalidacionModulosV1Tramite.reglas("INSTRUCCION", "PENDIENTE_INFORME", "INFORMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventReasignar() = ConvalidacionModulosV1Tramite.reglas("INSTRUCCION", "PENDIENTE_INFORME", "REASIGNAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventDesistir() = ConvalidacionModulosV1Tramite.reglas("INSTRUCCION", "PENDIENTE_INFORME", "DESISTIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteOrganismoInEventIncorporarRespuesta() = ConvalidacionModulosV1Tramite.reglas("INSTRUCCION", "PENDIENTE_ORGANISMO", "INCORPORAR_RESPUESTA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteOrganismoInEventDesistir() = ConvalidacionModulosV1Tramite.reglas("INSTRUCCION", "PENDIENTE_ORGANISMO", "DESISTIR")
}

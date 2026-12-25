package com.educaflow.tramites.alumnos.convalidacion_modulos.v1.verificacion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.convalidacion_modulos.v1.Tramite as ConvalidacionModulosV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventVerificar() = ConvalidacionModulosV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "VERIFICAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventInadmitir() = ConvalidacionModulosV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "INADMITIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventDesistir() = ConvalidacionModulosV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "DESISTIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInadmisionInEventFirmar() = ConvalidacionModulosV1Tramite.reglas("VERIFICACION", "PENDIENTE_FIRMA_INADMISION", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInadmisionInEventRechazarFirma() = ConvalidacionModulosV1Tramite.reglas("VERIFICACION", "PENDIENTE_FIRMA_INADMISION", "RECHAZAR_FIRMA")
}

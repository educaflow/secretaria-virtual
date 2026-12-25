package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.verificacion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite as ExencionFormacionEmpresaV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventVerificar() = ExencionFormacionEmpresaV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "VERIFICAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventDesistir() = ExencionFormacionEmpresaV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "DESISTIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInadmisionInEventFirmar() = ExencionFormacionEmpresaV1Tramite.reglas("VERIFICACION", "PENDIENTE_FIRMA_INADMISION", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInadmisionInEventRechazarFirma() = ExencionFormacionEmpresaV1Tramite.reglas("VERIFICACION", "PENDIENTE_FIRMA_INADMISION", "RECHAZAR_FIRMA")
}

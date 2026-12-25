package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.resolucion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite as ExencionFormacionEmpresaV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventDevolverInforme() = ExencionFormacionEmpresaV1Tramite.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "DEVOLVER_INFORME")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventResolver() = ExencionFormacionEmpresaV1Tramite.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "RESOLVER")
}

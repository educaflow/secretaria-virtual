package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.verificacion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.Tramite as JustificacionFaltaProfesoradoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventVerificar() = JustificacionFaltaProfesoradoV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "VERIFICAR")
}

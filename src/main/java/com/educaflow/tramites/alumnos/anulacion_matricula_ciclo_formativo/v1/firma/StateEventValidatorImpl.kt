package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.firma

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.Tramite as AnulacionMatriculaCicloFormativoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaSecretarioInEventFirmar() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("FIRMA", "PENDIENTE_FIRMA_SECRETARIO", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaSecretarioInEventRechazarFirma() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("FIRMA", "PENDIENTE_FIRMA_SECRETARIO", "RECHAZAR_FIRMA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDirectorInEventFirmar() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("FIRMA", "PENDIENTE_FIRMA_DIRECTOR", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDirectorInEventRechazarFirma() = AnulacionMatriculaCicloFormativoV1Tramite.reglas("FIRMA", "PENDIENTE_FIRMA_DIRECTOR", "RECHAZAR_FIRMA")
}

package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.desistimiento

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite as ExencionFormacionEmpresaV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDesistimientoInEventBack() = ExencionFormacionEmpresaV1Tramite.reglas("DESISTIMIENTO", "PENDIENTE_FIRMA_DESISTIMIENTO", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDesistimientoInEventFirmarDesistimiento() = ExencionFormacionEmpresaV1Tramite.reglas("DESISTIMIENTO", "PENDIENTE_FIRMA_DESISTIMIENTO", "FIRMAR_DESISTIMIENTO")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDesistimientoInEventRetomar() = ExencionFormacionEmpresaV1Tramite.reglas("DESISTIMIENTO", "PENDIENTE_FIRMA_DESISTIMIENTO", "RETOMAR")
}

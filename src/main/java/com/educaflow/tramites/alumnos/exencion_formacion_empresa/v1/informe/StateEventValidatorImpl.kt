package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.informe

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1.Tramite as ExencionFormacionEmpresaV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventEmitirInforme() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_INFORME", "EMITIR_INFORME")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventReasignar() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_INFORME", "REASIGNAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventDesistir() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_INFORME", "DESISTIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInformeInEventBack() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_FIRMA_INFORME", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInformeInEventFirmarInforme() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_FIRMA_INFORME", "FIRMAR_INFORME")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInformeInEventRetomar() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_FIRMA_INFORME", "RETOMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInformeInEventDesistir() = ExencionFormacionEmpresaV1Tramite.reglas("INFORME", "PENDIENTE_FIRMA_INFORME", "DESISTIR")
}

package com.educaflow.tramites.alumnos.certificado_academico.v1.entrada

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite as CertificadoAcademicoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventContinuar() = CertificadoAcademicoV1Tramite.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "CONTINUAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventBack() = CertificadoAcademicoV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos() = CertificadoAcademicoV1Tramite.reglas("ENTRADA", "ENTRADA_DATOS", "GUARDAR_DATOS")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventBack() = CertificadoAcademicoV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventPresentar() = CertificadoAcademicoV1Tramite.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "PRESENTAR")
}

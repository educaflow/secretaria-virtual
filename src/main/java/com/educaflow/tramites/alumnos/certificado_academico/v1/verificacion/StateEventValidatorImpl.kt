package com.educaflow.tramites.alumnos.certificado_academico.v1.verificacion

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite as CertificadoAcademicoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePagoInEventAportarPago() = CertificadoAcademicoV1Tramite.reglas("VERIFICACION", "PENDIENTE_PAGO", "APORTAR_PAGO")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePagoInEventCerrarSinPago() = CertificadoAcademicoV1Tramite.reglas("VERIFICACION", "PENDIENTE_PAGO", "CERRAR_SIN_PAGO")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventVerificar() = CertificadoAcademicoV1Tramite.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "VERIFICAR")
}

package com.educaflow.tramites.alumnos.certificado_academico.v1.firma

import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite as CertificadoAcademicoV1Tramite

/** Generado a partir de Tramite.kt: MUST NOT editarse a mano. */
class StateEventValidatorImpl : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaSecretarioInEventFirmar() = CertificadoAcademicoV1Tramite.reglas("FIRMA", "PENDIENTE_FIRMA_SECRETARIO", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaSecretarioInEventRechazarFirma() = CertificadoAcademicoV1Tramite.reglas("FIRMA", "PENDIENTE_FIRMA_SECRETARIO", "RECHAZAR_FIRMA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVistoBuenoDirectorInEventFirmar() = CertificadoAcademicoV1Tramite.reglas("FIRMA", "PENDIENTE_VISTO_BUENO_DIRECTOR", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVistoBuenoDirectorInEventRechazarFirma() = CertificadoAcademicoV1Tramite.reglas("FIRMA", "PENDIENTE_VISTO_BUENO_DIRECTOR", "RECHAZAR_FIRMA")
}

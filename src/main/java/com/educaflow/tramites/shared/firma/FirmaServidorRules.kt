package com.educaflow.tramites.shared.firma

import com.axelor.db.modelservice.BusinessMessages
import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.i18n.I18n
import com.axelor.inject.Beans
import com.educaflow.base.infrastructure.validation.dsl.BeanValidationDSL
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.criptografia.db.CertificadoDigital
import com.educaflow.subsystem.criptografia.service.CertificadoDigitalService
import com.educaflow.subsystem.criptografia.service.SituacionFirma
import com.educaflow.subsystem.criptografia.util.CertificadoDigitalHelper

// Cada regla solo es válida dentro de la rama de `ifSituacionFirma` que le corresponde: no devuelve «válido» confiando en que otra regla tape el caso.

private fun dniUsuarioAutenticado(): String? {
    return SecurityUtil.getUser()?.dni
}

private fun certificadoDigitalService(): CertificadoDigitalService {
    return Beans.get(ModelServiceFactory::class.java).resolve(CertificadoDigital::class.java) as CertificadoDigitalService
}

private fun situacionFirmaUsuarioAutenticado(): SituacionFirma {
    return certificadoDigitalService().getSituacionFirmaByDni(dniUsuarioAutenticado())
}

data class ClaveCertificadoValida(val mensaje: String = "No es posible firmar la solicitud: %s") : ValidationRule {

    override fun validate(value: Any?, bean: Any): BusinessMessages? {
        val situacionFirma = situacionFirmaUsuarioAutenticado()
        if (situacionFirma.isFirmaEnServidor == false) {
            throw IllegalStateException("ClaveCertificadoValida solo se puede usar cuando se firma en el servidor, y la situación de firma es " + situacionFirma)
        }

        val clave = value as? String
        if (situacionFirma.isNecesitaClaveOPin && clave.isNullOrBlank()) {
            return BusinessMessages.single(CertificadoDigitalHelper.mensajeClaveRequerida(situacionFirma))
        }

        if (certificadoDigitalService().isClaveCertificadoCorrecta(dniUsuarioAutenticado(), clave) == false) {
            return BusinessMessages.single(I18n.get(mensaje).format(CertificadoDigitalHelper.motivoClaveErronea(situacionFirma)))
        }

        return null
    }
}


data class IfSituacionFirma(
    val condicion: (SituacionFirma) -> Boolean,
    val validationRules: List<ValidationRule>
) : ValidationRule {

    override fun validate(value: Any?, bean: Any): BusinessMessages? {
        if (condicion(situacionFirmaUsuarioAutenticado()) == false) {
            return null
        }

        val messages = BusinessMessages()
        for (validationRule in validationRules) {
            val innerMessages = validationRule.validate(value, bean)
            if ((innerMessages != null) && (innerMessages.isNotEmpty())) {
                messages.addAll(innerMessages)
            }
        }
        return messages
    }
}

@BeanValidationDSL
class IfSituacionFirmaBuilder(private val condicion: (SituacionFirma) -> Boolean) {
    private val rules = mutableListOf<ValidationRule>()

    fun build(): IfSituacionFirma {
        return IfSituacionFirma(condicion, rules)
    }

    @BeanValidationDSL
    operator fun ValidationRule.unaryPlus() {
        rules += this
    }
}

@BeanValidationDSL
fun ifSituacionFirma(condicion: (SituacionFirma) -> Boolean, setup: IfSituacionFirmaBuilder.() -> Unit): IfSituacionFirma {
    val builder = IfSituacionFirmaBuilder(condicion)
    builder.setup()
    return builder.build()
}

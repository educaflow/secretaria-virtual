package com.educaflow.tramites.marco

import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.axelor.db.modelservice.BusinessMessages
import com.axelor.i18n.I18n
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.base.util.Convert
import com.educaflow.base.util.DniUtil
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.Expediente
import java.time.LocalDate

object ReglasDePersonas {

    /** Solo se exige en papel y en representación: es cuando se teclea. */
    fun tieneIdentificadoAlSolicitante(expediente: Expediente): Boolean = seTecleaElSolicitante(expediente) == false || estaIdentificado(exigida(expediente.personaSolicitante, expediente))

    /**
     * En representación quien presenta y el interesado son dos personas: si tienen el mismo DNI es que la presenta para sí mismo, y para eso está el otro modo.
     * Un DNI en blanco se da por válido: su obligatoriedad ya la exigen otras reglas.
     */
    @JvmStatic
    fun interesadoDistintoDelSolicitante(expediente: Expediente): Boolean = expediente.presentadoEnRepresentacion != true || sonDosPersonas(expediente)

    @JvmStatic
    fun sonDosPersonas(expediente: Expediente): Boolean {
        val dnis = listOf(expediente.personaSolicitante, expediente.personaInteresada).map { exigida(it, expediente).dni }

        return dnis.any { it.isNullOrBlank() } || DniUtil.clean(dnis[0]) != DniUtil.clean(dnis[1])
    }

    private fun exigida(persona: Persona?, expediente: Expediente) = checkNotNull(persona) { "El expediente ${expediente.numeroExpediente} no tiene persona solicitante o interesada: las crea el Tramitador al darlo de alta" }

    private fun seTecleaElSolicitante(expediente: Expediente) = expediente.presentadoEnPapel == true && expediente.presentadoEnRepresentacion == true

    private fun estaIdentificado(persona: Persona) = listOf(persona.apellidos, persona.nombre).none { it.isNullOrBlank() } && DniUtil.isValid(persona.dni)
}

/** El guion ha llegado a donde el generador avisó de que quizá no se podía: mejor decirlo que un error sin explicación. El motor lo deshace todo. */
internal fun noSePuedeSeguir(expediente: Expediente, porque: String, vararg que: String): Nothing =
    throw BusinessException(I18n.get("No se puede seguir con el expediente %s: %s. Avise a quien administra la secretaría virtual").format(expediente.numeroExpediente, I18n.get(porque).format(*que.map(I18n::get).toTypedArray())))

/** El día de hoy en la hora del centro. En lo que se comprueba de un campo no se puede usar, y el ensayo lo dice: se volvería a mirar al corregirlo, quizá con el plazo ya vencido. */
fun hoy(): LocalDate {
    check(comprobandoUnCampo.get() == false) { "en lo que se comprueba de un campo no vale hoy(): al corregir una solicitud devuelta se quedaría fuera de plazo. Use fechaDePresentacion(expediente), con .concuerda(\"mensaje\") { valor, expediente -> … }" }
    return LocalDate.now(Convert.defaultZoneId)
}

internal val comprobandoUnCampo: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }

/** Un plazo en días. Se cuenta cada vez, porque el guion se crea una sola vez y un «hoy» escrito en él se quedaría en el día en que arrancó la aplicación; y desde que se presentó por primera vez, para que lo que se presentó a tiempo se pueda corregir. */
sealed class Plazo(private val dias: Long) : ValidationRule {

    internal var cuandoSePresenta: (Any) -> LocalDate = { LocalDate.now(Convert.defaultZoneId) }

    override fun validate(value: Any?, bean: Any): BusinessMessages? = MinValue(cuandoSePresenta(bean).plusDays(dias)).validate(value, bean)
}

/** La fecha es de hace [dias] días como mucho. */
class NoHaceMasDe(internal val dias: Number) : Plazo(-dias.toLong())

/** Faltan al menos [dias] días para la fecha: con 0, hoy o después; con 1, después de hoy. */
class DentroDeAlMenos(internal val dias: Number) : Plazo(dias.toLong())

/** Como el `Required`, pero el 0 es una respuesta. */
internal class RequeridoAunqueSeaCero : ValidationRule {

    override fun validate(value: Any?, bean: Any): BusinessMessages? = if (value == null) BusinessMessages.single(I18n.get("Es requerido")) else null
}

/** La que escribe el trámite con `cumple` o `concuerda`. Con el campo vacío no se mira: de eso se ocupa el obligatorio. */
internal class Comprobacion(private val mensaje: String, private val vale: (Any, Any) -> Boolean) : ValidationRule {

    override fun validate(value: Any?, bean: Any): BusinessMessages? = if (value == null || value == "" || vale(value, bean)) null else BusinessMessages.single(I18n.get(mensaje))

    override fun toString() = "«$mensaje»"
}

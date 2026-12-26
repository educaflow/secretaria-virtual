package com.educaflow.tramites.marco.guion

import com.axelor.db.modelservice.BusinessMessages
import com.axelor.i18n.I18n
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.infrastructure.validation.rules.IfLambda
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.base.infrastructure.validation.rules.Required
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.esUnaCasilla
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import kotlin.reflect.KFunction

/** Un campo que pide un botón. De aquí salen la regla del servidor, qué puede escribir el cliente, qué se vacía y cómo se pinta. */
internal class CampoPedido<T : ExpedienteResoluble>(val campo: KFunction<*>, val sePideSi: Condicion<T>, val obligatorio: Condicion<T>, reglas: List<ValidationRule>, val persona: PersonaElegida<T>? = null) {

    /** Dónde está escrito en el Tramite.kt. */
    val linea = lineaDelTramite()

    val reglas = reglas.toMutableList()

    val nombre = campo.nombreDelCampo()

    /** Las de los datos de una persona van dentro de su campo y siempre se hacen. */
    val datosDeLaPersona = reglas.filterIsInstance<FieldValidationRules>()

    fun regla(): FieldValidationRules {
        val todas = exigencia() + reglas
        return FieldValidationRules(campo, if (sePideSi.esSiempre) todas else listOf(IfLambda(sePideSi.seCumple, todas)))
    }

    private fun exigencia(): List<ValidationRule> = when {
        nadaQueExigir() -> emptyList()
        obligatorio.esSiempre -> listOf(requerido())
        else -> listOf(IfLambda(obligatorio.seCumple, listOf(requerido())))
    }

    private fun requerido() = if (admiteElCero()) RequeridoAunqueSeaCero() else Required()

    /** El `Required` del proyecto rechaza el 0: se admite si se dice con `MinValue(0)`. */
    fun admiteElCero() = reglas.any { regla -> regla is MinValue<*> && (regla.min as? Number)?.let { it.toDouble() <= 0 } == true }

    /** No depende de lo que se haya contestado en otro campo. */
    fun esObligatorioSinCondiciones() = obligatorio.esSiempre && sePideSi.esSiempre && nadaQueExigir() == false

    /** Siempre que se pide, hay que contestar. */
    fun esObligatorioSiSePide() = obligatorio.esSiempre && esUnaCasilla() == false

    /** Una casilla sin marcar ya es una respuesta, y lo de una persona lo exige cada uno de sus datos. */
    private fun nadaQueExigir() = esUnaCasilla() || datosDeLaPersona.isNotEmpty() || obligatorio.esNunca

    fun esUnaCasilla() = campo.esUnaCasilla()
}

/** Como el `Required`, pero el 0 es una respuesta. */
internal class RequeridoAunqueSeaCero : ValidationRule {

    override fun validate(value: Any?, bean: Any): BusinessMessages? = if (value == null) BusinessMessages.single(I18n.get("Es requerido")) else null
}

/** La que escribe el trámite con `cumple`. Con el campo vacío no se mira: de eso se ocupa el obligatorio. */
internal class ReglaPropia(private val mensaje: String, private val vale: (Any, Any) -> Boolean) : ValidationRule {

    override fun validate(value: Any?, bean: Any): BusinessMessages? = if (value == null || value == "" || vale(value, bean)) null else BusinessMessages.single(I18n.get(mensaje))

    override fun toString() = "«$mensaje»"
}

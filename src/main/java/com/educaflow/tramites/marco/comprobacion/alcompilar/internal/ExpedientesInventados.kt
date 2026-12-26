package com.educaflow.tramites.marco.comprobacion.alcompilar.internal

import com.axelor.db.JpaModel
import com.axelor.db.Model
import com.axelor.db.mapper.Mapper
import com.axelor.db.mapper.Property
import com.axelor.meta.db.MetaFile
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.common.db.Centro
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.vacia
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import java.lang.reflect.Modifier
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Lo que le hace un cálculo a un campo que no se ha rellenado (o, si lo vacía, al que ya lo estaba). */
internal enum class Efecto { NADA, LO_CAMBIA, LO_RELLENA_SIEMPRE, LO_RELLENA_A_VECES, LO_VACIA }

/** Expedientes de mentira para ejecutar con ellos el código suelto de un guion. */
internal class ExpedientesInventados<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val mapper = Mapper.of(guion.modelo)
    private val camposPedidos = guion.camposPedidos.groupBy { it.nombre }

    /** Los campos del trámite que no escribe el marco: o los pide un botón, o los calcula él, o están vacíos. */
    val campos: Set<String> = run {
        val delMarco = guion.documentos.flatMap { documento -> documento.campos.todos + documento.campos.todos.map(documento.campos::fechaDe) }
        val propios = mapper.properties.map { it.name } - Mapper.of(ExpedienteResoluble::class.java).properties.map { it.name }.toSet() - delMarco.toSet()
        (propios + guion.camposPedidos.filter { it.datosDeLaPersona.isEmpty() }.map { it.nombre } + guion.documentos.mapNotNull { it.ficheroQueNecesita?.nombreDelCampo() }).toSet()
    }

    /** Recién creado no tiene más que las personas y el centro. */
    fun nuevo(): T = guion.modelo.getDeclaredConstructor().newInstance().also {
        it.centro = rellena(Centro(), 2, HOY)
        it.personaSolicitante = rellena(Persona(), 2, HOY)
        it.personaInteresada = rellena(Persona(), 2, HOY)
        it.idioma = "es"
        it.presentadoEnRepresentacion = false
    }

    /** Los que tienen un valor inicial en domains.xml. */
    val deSerie: Set<String> = nuevo().let { recienCreado -> campos.filter { mapper.get(recienCreado, it) !in SIN_RELLENAR }.toSet() }

    /** Con todo relleno menos lo que se diga. [enSuDia] es la fecha que se pone en todas. */
    fun relleno(decidido: Map<String, Any> = emptyMap(), conLoMinimo: Boolean = false, vacios: Set<String> = emptySet(), enSuDia: LocalDate = HOY): T = rellena(nuevo(), 3, enSuDia).also { expediente ->
        expediente.idioma = "es"
        vacios.forEach { expediente.vacia(it) }
        decidido.forEach { (campo, valor) -> mapper.set(expediente, campo, valor) }
        if (conLoMinimo) {
            dejaLoMinimo(expediente)
        }
    }

    /** Sin marcar las casillas ni rellenar lo que no es obligatorio, y sin lo que entonces no se pide. */
    private fun dejaLoMinimo(expediente: T) {
        camposPedidos.filterValues { veces -> veces.any { it.esUnaCasilla() } }.keys.forEach { mapper.set(expediente, it, false) }
        val sobran = camposPedidos.filterValues { veces -> veces.any { it.obligatorio.esSiempre == false } || veces.none { sePide(it, expediente) } }.keys
        sobran.forEach { expediente.vacia(it) }
    }

    /** Si la condición falla, ya lo dirá el ensayo del botón que la usa. */
    private fun sePide(campoPedido: CampoPedido<T>, expediente: T) = runCatching { campoPedido.sePideSi.seCumple(expediente) }.getOrDefault(true)

    /** Qué le hace un cálculo del trámite a cada campo, probándolo con expedientes distintos. Si no se puede ejecutar aquí, porque consulta algo, podría escribirlos todos. */
    fun efectosDe(calculo: (T) -> Unit): Map<String, Efecto> {
        val llenos = distintos.mapNotNull { trasEl(calculo, it(emptySet())) }
        return campos.associateWith { campo ->
            val vacios = distintos.mapNotNull { trasEl(calculo, it(setOf(campo))) }
            efecto(vacios.map { it.getValue(campo) }, llenos.map { it.getValue(campo) })
        }
    }

    /** Cómo estaba y cómo queda cada campo, o null si falla. */
    private fun trasEl(calculo: (T) -> Unit, expediente: T): Map<String, Pair<Any?, Any?>>? {
        val antes = campos.associateWith { mapper.get(expediente, it) }
        return runCatching { calculo(expediente) }.getOrNull()?.let { antes.mapValues { (campo, valor) -> valor to mapper.get(expediente, campo) } }
    }

    private fun efecto(siEstabaVacio: List<Pair<Any?, Any?>>, siEstabaLleno: List<Pair<Any?, Any?>>): Efecto {
        val loEscribe = siEstabaVacio.map { (antes, despues) -> antes != despues }
        return when {
            siEstabaLleno.any { (antes, despues) -> antes != null && despues == null } -> Efecto.LO_VACIA
            loEscribe.isEmpty() && siEstabaLleno.isEmpty() -> Efecto.LO_RELLENA_A_VECES
            loEscribe.isNotEmpty() && false !in loEscribe -> Efecto.LO_RELLENA_SIEMPRE
            true in loEscribe -> Efecto.LO_RELLENA_A_VECES
            else -> if (siEstabaLleno.any { (antes, despues) -> antes != despues }) Efecto.LO_CAMBIA else Efecto.NADA
        }
    }

    /** Expedientes distintos, por si el cálculo depende de las decisiones, de las casillas o de los plazos. */
    private val distintos: List<(Set<String>) -> T> = run {
        val elegidos = campos.flatMap { campo -> valoresDe(campo).map { mapOf(campo to it) } }
        val dias = listOf(HOY, HOY.minusYears(50), HOY.plusYears(50))
        elegidos.map { elegido -> { vacios: Set<String> -> relleno(elegido - vacios, vacios = vacios) } } + dias.map { dia -> { vacios: Set<String> -> relleno(conLoMinimo = true, vacios = vacios, enSuDia = dia) } }
    }

    fun esUnaDecision(campo: String) = valoresDe(campo).isNotEmpty()

    private fun valoresDe(campo: String): List<Any> {
        val tipo = mapper.getProperty(campo).javaType
        return if (tipo.isEnum) tipo.enumConstants.toList() else if (tipo == java.lang.Boolean::class.java) listOf(true, false) else emptyList()
    }

    private fun <B : Any> rellena(bean: B, niveles: Int, dia: LocalDate): B = bean.also {
        val suyo = Mapper.of(bean.javaClass)
        suyo.properties.filter { suyo.getSetter(it.name) != null && it.name !in DEL_FRAMEWORK && suyo.get(bean, it.name) in SIN_RELLENAR }.forEach { propiedad ->
            inventa(propiedad, niveles, dia)?.let { suyo.set(bean, propiedad.name, it) }
        }
        (bean as? JpaModel)?.id = 1
    }

    private fun inventa(propiedad: Property, niveles: Int, dia: LocalDate): Any? = when (val tipo = propiedad.javaType) {
        String::class.java -> "1"
        LocalDate::class.java -> dia
        LocalDateTime::class.java -> dia.atTime(LocalTime.now(Convert.defaultZoneId))
        LocalTime::class.java -> LocalTime.NOON
        BigDecimal::class.java -> BigDecimal("1.00")
        java.lang.Integer::class.java, Integer.TYPE -> 1
        java.lang.Long::class.java, java.lang.Long.TYPE -> 1L
        java.lang.Boolean::class.java, java.lang.Boolean.TYPE -> true
        else -> if (tipo.isEnum) tipo.enumConstants.first() else propiedad.target?.takeIf { propiedad.isReference && niveles > 0 }?.let { referencia(it, niveles - 1, dia) }
    }

    private fun referencia(clase: Class<*>, niveles: Int, dia: LocalDate): Any? {
        if (Model::class.java.isAssignableFrom(clase) == false || Modifier.isAbstract(clase.modifiers)) {
            return null
        }
        return rellena(clase.getDeclaredConstructor().newInstance(), if (clase == MetaFile::class.java) 0 else niveles, dia)
    }

    private companion object {
        val HOY: LocalDate get() = LocalDate.now(Convert.defaultZoneId)
        val DEL_FRAMEWORK = setOf("id", "version", "archived", "selected", "attrs", "createdOn", "createdBy", "updatedOn", "updatedBy")
        val SIN_RELLENAR = setOf(null, 0, false, BigDecimal.ZERO)
    }
}

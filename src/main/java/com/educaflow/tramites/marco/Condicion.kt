package com.educaflow.tramites.marco

import kotlin.reflect.KFunction
import kotlin.reflect.KFunction1

/**
 * Una condición sobre los datos del expediente, dicha a la vez para el servidor ([seCumple]), para la pantalla ([enPantalla]) y para las personas ([enFrase]).
 *
 * De [sobre] qué campo es, qué valores [admite] y cuáles son [todos] es lo que deja saber, sin ejecutarla, si dos condiciones se contradicen. De una escrita con palabras solo se sabe que se cumple o no.
 */
class Condicion<in T> internal constructor(
    internal val enFrase: String,
    internal val enPantalla: String?,
    internal val campos: Set<String> = emptySet(),
    internal val sobre: String = enFrase,
    internal val admite: Set<Any?> = setOf(true),
    internal val todos: Set<Any?> = setOf(true, false),
    private val unidas: List<Condicion<@UnsafeVariance T>>? = null,
    internal val seCumple: (T) -> Boolean,
) {

    /** Las que se han unido con [todas]; si no, ella misma. */
    internal val partes: List<Condicion<@UnsafeVariance T>> get() = unidas ?: listOf(this)

    override fun toString() = enFrase
}

val siempre = Condicion<Any?>("siempre", "true", admite = setOf(true, false)) { true }

val nunca = Condicion<Any?>("nunca", "false", admite = emptySet()) { false }

/** La casilla está marcada. */
fun <T> cuando(casilla: KFunction1<T, Boolean?>): Condicion<T> = casilla.nombreDelCampo().let { nombre -> Condicion("$nombre está marcado", nombre, setOf(nombre), nombre) { casilla(it) == true } }

/** El campo vale uno de los valores. */
fun <T, V> cuando(campo: KFunction1<T, V>, valor: V, vararg otros: V): Condicion<T> {
    val nombre = campo.nombreDelCampo()
    val valores = setOf<Any?>(valor, *otros)
    if (campo.esUnaCasilla()) {
        return casillaVale(campo, valores)
    }
    val enFrase = "$nombre es ${valores.joinToString(" o ")}"
    val delEnumerado = campo.tipoJava().enumConstants?.toSet<Any?>()
    if (delEnumerado == null) {
        return Condicion(enFrase, enPantalla(nombre, valores), setOf(nombre)) { campo(it) in valores }
    }
    return Condicion(enFrase, enPantalla(nombre, valores), setOf(nombre), nombre, valores, delEnumerado + null) { campo(it) in valores }
}

/** `cuando(casilla, true)` es lo mismo que `cuando(casilla)`: en la pantalla una casilla no se compara con un texto. */
@Suppress("UNCHECKED_CAST")
private fun <T, V> casillaVale(campo: KFunction1<T, V>, valores: Set<Any?>): Condicion<T> {
    val marcada = cuando(campo as KFunction1<T, Boolean?>)
    return if (valores == setOf<Any?>(true)) marcada else if (true in valores) siempre else marcada.alReves()
}

private fun enPantalla(nombre: String, valores: Set<Any?>) = valores.joinToString(" || ") { "$nombre=='$it'" }.entreParentesis()

fun <T> cuandoNo(casilla: KFunction1<T, Boolean?>): Condicion<T> = cuando(casilla).alReves()

fun <T, V> cuandoNo(campo: KFunction1<T, V>, valor: V, vararg otros: V): Condicion<T> = cuando(campo, valor, *otros).alReves()

internal fun <T> Condicion<T>.alReves(): Condicion<T> {
    val loContrario = enPantalla?.let { "!${it.entreParentesis()}" }
    return Condicion(enFrase.negada(), loContrario, campos, sobre, todos - admite, todos) { seCumple(it) == false }
}

private fun String.negada() = when {
    contains(" es ") -> replaceFirst(" es ", " no es ")
    contains(" está ") -> replaceFirst(" está ", " no está ")
    else -> "no $this"
}

/** Para lo que no se reduce al valor de un campo. La pantalla no sabe evaluarla: si oculta campos, póngalos en un panel propio con su `showIf`. */
fun <T> cuando(enFrase: String, seCumple: (T) -> Boolean): Condicion<T> = Condicion(enFrase, null, seCumple = seCumple)

internal fun <T> List<Condicion<T>>.todas(): Condicion<T> = filter { it !== siempre }.ifEmpty { return siempre }.reduce { una, otra -> una y otra }

private infix fun <T> Condicion<T>.y(otra: Condicion<T>): Condicion<T> {
    val lasDos = if (enPantalla == null || otra.enPantalla == null) null else "$enPantalla && ${otra.enPantalla}"
    return Condicion("$enFrase y ${otra.enFrase}", lasDos, campos + otra.campos, unidas = partes + otra.partes) { seCumple(it) && otra.seCumple(it) }
}

private fun String.entreParentesis() = if (startsWith("(") == false && contains("=")) "($this)" else this

/** Lo que se sabe de aquello sobre lo que hay condiciones: los valores que puede tener todavía. Lo que no está puede tener cualquiera. */
internal typealias Sabido = Map<String, Set<Any?>>

internal fun Sabido.posibles(condicion: Condicion<*>) = this[condicion.sobre] ?: condicion.todos

/** Se cumple con seguridad. */
internal fun Sabido.asegura(condicion: Condicion<*>) = condicion.partes.all { it.admite.containsAll(posibles(it)) }

/** No se puede cumplir. */
internal fun Sabido.descarta(condicion: Condicion<*>) = condicion.partes.any { parte -> posibles(parte).none { it in parte.admite } }

/** Se da siempre alguna de [maneras]; cada una es una lista de condiciones que se tienen que cumplir a la vez. Lo que no se sabe se mira de las dos formas, cumpliéndose y sin cumplirse. */
internal fun <T> Sabido.aseguraAlguna(maneras: List<List<Condicion<T>>>): Boolean {
    val quedan = maneras.filter { manera -> manera.none { descarta(it) } }
    if (quedan.any { manera -> manera.all { asegura(it) } }) {
        return true
    }
    val sinSaber = quedan.flatten().find { asegura(it) == false } ?: return false
    return listOf(sinSaber, sinSaber.alReves()).all { (this + (it.sobre to (posibles(it) intersect it.admite))).aseguraAlguna(quedan) }
}

/** De `getHoraFin` a `horaFin`, como hace el validador. */
internal fun KFunction<*>.nombreDelCampo(): String = com.educaflow.base.infrastructure.validation.engine.FieldValidationRules(this, emptyList()).getFieldName()

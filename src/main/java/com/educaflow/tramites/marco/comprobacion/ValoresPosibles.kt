package com.educaflow.tramites.marco.comprobacion

import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.alReves

/** Lo que se sabe de aquello sobre lo que hay condiciones: los valores que puede tener todavía. Lo que no está puede tener cualquiera. */
internal typealias Sabido = Map<String, Set<Any?>>

internal fun Sabido.posibles(condicion: Condicion<*>) = this[condicion.deQueHabla] ?: condicion.valoresPosibles

/** Se cumple con seguridad. */
internal fun Sabido.asegura(condicion: Condicion<*>) = condicion.condicionesUnidas.all { it.valoresQueLaCumplen.containsAll(posibles(it)) }

/** No se puede cumplir. */
internal fun Sabido.descarta(condicion: Condicion<*>) = condicion.condicionesUnidas.any { parte -> posibles(parte).none { it in parte.valoresQueLaCumplen } }

/** Se da siempre alguna de [maneras]; cada una es una lista de condiciones que se tienen que cumplir a la vez. Lo que no se sabe se mira de las dos formas, cumpliéndose y sin cumplirse. */
internal fun <T> Sabido.aseguraAlguna(maneras: List<List<Condicion<T>>>): Boolean {
    val quedan = maneras.filter { manera -> manera.none { descarta(it) } }
    if (quedan.any { manera -> manera.all { asegura(it) } }) {
        return true
    }
    val sinSaber = quedan.flatten().find { asegura(it) == false } ?: return false
    return listOf(sinSaber, sinSaber.alReves()).all { (this + (it.deQueHabla to (posibles(it) intersect it.valoresQueLaCumplen))).aseguraAlguna(quedan) }
}

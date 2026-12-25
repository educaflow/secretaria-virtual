package com.educaflow.tramites.marco

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State

/** El guion leído de principio a fin, sin ejecutar nada: de aquí salen el repaso, el diagrama y lo que cuenta [EnFrases]. */
internal class Recorrido<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val enLaSolicitud = guion.estados.values.filter { it.state in guion.sinPresentar }.flatMap { it.botones }.flatMap { it.preguntas }.rellenas()

    private val esperas = guion.esperas

    val pasos: List<Paso<T>>

    init {
        // Lo que se sabe cuando se empieza a esperar cada firma. Hasta que no se firma no cambia nada, así que al firmarse se sigue sabiendo.
        var alEsperar: Map<State, Sabido> = emptyMap()
        var leidos: List<Paso<T>>
        do {
            val antes = alEsperar
            leidos = guion.estados.values.flatMap { salidas(it, alEsperar) }
            alEsperar = leidos.filter { it.ultimo !is Destino.AlOrigen && it.hasta in esperas }.groupBy({ it.hasta!! }, { it.sabido }).mapValues { (_, llegadas) -> llegadas.reduce(::loQueDicenLasDos) }
        } while (alEsperar != antes)
        pasos = leidos.filter { it.ultimo !is Destino.NoPuedeSer } // De si se puede llegar a ellos se ocupa Caminos.
    }

    private fun salidas(estado: Estado<T>, alEsperar: Map<State, Sabido>): List<Paso<T>> {
        val deAntes = if (estado.state in esperas) alEsperar[estado.state] ?: return emptyList() else emptyMap()
        val yaPresentada = if (estado.state in guion.sinPresentar) emptyMap() else enLaSolicitud
        return estado.botones.flatMap { Pulsacion(guion, estado, it).pasos(yaPresentada + deAntes) }
    }

    private fun loQueDicenLasDos(una: Sabido, otra: Sabido): Sabido = una.keys.intersect(otra.keys).associateWith { una.getValue(it) + otra.getValue(it) }

    /** Algún botón devuelve la solicitud a quien la presentó: entonces la entrada ya no es solo de quien todavía la está preparando. */
    val seDevuelveLaSolicitud = pasos.any { it.ultimo is Destino.Devuelve && it.hasta in guion.sinPresentar }

    /** Los botones con los que la oficina puede sacar el expediente de un estado. Una tarea de firma de la bandeja no la puede retirar nadie, y la firma alguien del centro. */
    fun salidasDeLaOficina(estado: Estado<T>): List<Boton<T>> = estado.botones.filter { it.quien == null || (it.quien.estaFueraDeLaOficina == false && loSaca(it, estado)) }

    private fun loSaca(boton: Boton<T>, estado: Estado<T>) = estado.turno in boton.personasQueElige() || pasos.any { it.boton === boton && it.hasta != null && it.hasta !== estado.state }

    fun alcanzables(): Set<State> {
        val vistos = LinkedHashSet(guion.primeros())
        var nuevos = vistos.toSet()
        while (nuevos.isNotEmpty()) {
            nuevos = pasos.filter { it.desde.state in nuevos }.mapNotNull { it.hasta }.toSet() - vistos
            vistos += nuevos
        }
        return vistos
    }

    /** Los estados desde los que se llega a algún final, o se borra el expediente. */
    fun quePuedenAcabar(): Set<State> {
        val acaban = guion.states.states.filter { it.isFinal }.toMutableSet()
        do {
            val nuevos = pasos.filter { it.hasta in acaban || it.ultimo is Destino.Borra }.map { it.desde.state } - acaban
        } while (acaban.addAll(nuevos))
        return acaban
    }

    /****************************************************************************/
    /********************************* Diagrama *********************************/
    /****************************************************************************/

    fun diagrama(): String {
        val fases = guion.states.phases.joinToString("\n", transform = ::cajaDeLaFase)
        val inicio = guion.primeros().joinToString("") { "[*] --> ${alias(it)}\n" }
        val flechas = guion.states.states.map(::flechasDesde).filter { it.isNotEmpty() }.joinToString("\n")
        val finales = guion.states.states.filter { it.isFinal }.joinToString("") { "${alias(it)} : closed\n" }

        return "@startuml\n\n$fases\n$inicio\n$flechas\n$finales\n@enduml\n"
    }

    private fun cajaDeLaFase(fase: Phase): String {
        val estados = fase.states.joinToString("") { "    state \"${it.code}\" as ${alias(it)}\n" }
        return "state ${fase.code} {\n$estados}\n"
    }

    private fun flechasDesde(state: State) = pasos.filter { it.desde.state === state }.map(::flecha).distinct().joinToString("")

    private fun flecha(paso: Paso<T>): String {
        val hasta = paso.hasta?.let { "--> ${alias(it)}" } ?: "-> [*]"
        val casos = if (paso.enQueCasos.isEmpty()) "" else paso.enQueCasos.joinToString(", ", " [", "]")
        return "${alias(paso.desde.state)} $hasta : ${paso.boton.evento}$casos\n"
    }

    private fun alias(state: State) = "${state.phase.code}_${state.code}"
}

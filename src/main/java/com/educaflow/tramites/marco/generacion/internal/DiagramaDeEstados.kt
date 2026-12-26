package com.educaflow.tramites.marco.generacion.internal

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.comprobacion.MapaDelTramite
import com.educaflow.tramites.marco.comprobacion.Salida
import com.educaflow.tramites.marco.guion.Guion

/** El texto de `estados.puml`: los estados de cada fase y los botones que llevan de uno a otro. */
internal class DiagramaDeEstados<T : ExpedienteResoluble>(private val guion: Guion<T>, private val recorrido: MapaDelTramite<T>) {

    fun diagrama(): String {
        val fases = guion.states.phases.joinToString("\n", transform = ::cajaDeLaFase)
        val inicio = guion.estadosIniciales.joinToString("") { "[*] --> ${alias(it)}\n" }
        val flechas = guion.states.states.map(::flechasDesde).filter { it.isNotEmpty() }.joinToString("\n")
        val finales = guion.states.states.filter { it.isFinal }.joinToString("") { "${alias(it)} : closed\n" }

        return "@startuml\n\n$fases\n$inicio\n$flechas\n$finales\n@enduml\n"
    }

    private fun cajaDeLaFase(fase: Phase): String {
        val estados = fase.states.joinToString("") { "    state \"${it.code}\" as ${alias(it)}\n" }
        return "state ${fase.code} {\n$estados}\n"
    }

    private fun flechasDesde(state: State) = recorrido.salidas.filter { it.estadoDePartida.state === state }.map(::flecha).distinct().joinToString("")

    private fun flecha(salida: Salida<T>): String {
        val hasta = salida.estadoDeLlegada?.let { "--> ${alias(it)}" } ?: "-> [*]"
        val casos = if (salida.enQueCasos.isEmpty()) "" else salida.enQueCasos.joinToString(", ", " [", "]")
        return "${alias(salida.estadoDePartida.state)} $hasta : ${salida.boton.evento}$casos\n"
    }

    private fun alias(state: State) = "${state.phase.code}_${state.code}"
}

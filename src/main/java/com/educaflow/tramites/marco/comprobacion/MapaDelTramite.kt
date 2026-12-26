package com.educaflow.tramites.marco.comprobacion

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion

/** El guion leído de principio a fin, sin ejecutar nada: de aquí salen el repaso, el diagrama y lo que cuenta [RecorridoEnFrases]. */
internal class MapaDelTramite<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val enLaSolicitud = guion.estados.values.filter { it.state in guion.estadosSinPresentar }.flatMap { it.botones }.flatMap { it.camposPedidos }.rellenas()

    private val estadosDeEspera = guion.estadosDeEspera

    val salidas: List<Salida<T>>

    init {
        // Lo que se sabe cuando se empieza a esperar cada firma. Hasta que no se firma no cambia nada, así que al firmarse se sigue sabiendo.
        var alEsperar: Map<State, Sabido> = emptyMap()
        var leidos: List<Salida<T>>
        do {
            val antes = alEsperar
            leidos = guion.estados.values.flatMap { salidasDe(it, alEsperar) }
            alEsperar = leidos.filter { it.ultimoDestino !is Destino.VuelveAtras && it.estadoDeLlegada in estadosDeEspera }.groupBy({ it.estadoDeLlegada!! }, { it.sabido }).mapValues { (_, llegadas) -> llegadas.reduce(::loQueDicenLasDos) }
        } while (alEsperar != antes)
        salidas = leidos.filter { it.ultimoDestino !is Destino.AquiNoSeLlega } // De si se puede llegar a ellas se ocupa ComprobacionDeCamposVacios.
    }

    private fun salidasDe(estado: EstadoDelGuion<T>, alEsperar: Map<State, Sabido>): List<Salida<T>> {
        val deAntes = if (estado.state in estadosDeEspera) alEsperar[estado.state] ?: return emptyList() else emptyMap()
        val yaPresentada = if (estado.state in guion.estadosSinPresentar) emptyMap() else enLaSolicitud
        return estado.botones.flatMap { SalidasDelBoton(guion, estado, it).salidas(yaPresentada + deAntes) }
    }

    private fun loQueDicenLasDos(una: Sabido, otra: Sabido): Sabido = una.keys.intersect(otra.keys).associateWith { una.getValue(it) + otra.getValue(it) }

    /** Algún botón devuelve la solicitud a quien la presentó: entonces la entrada ya no es solo de quien todavía la está preparando. */
    val seDevuelveLaSolicitud = salidas.any { it.ultimoDestino is Destino.DevuelveA && it.estadoDeLlegada in guion.estadosSinPresentar }

    /** Los botones con los que la oficina puede sacar el expediente de un estado. Una tarea de firma de la bandeja no la puede retirar nadie, y la firma alguien del centro. */
    fun botonesConLosQueLaOficinaLoSaca(estado: EstadoDelGuion<T>): List<Boton<T>> = estado.botones.filter { it.loPulsa == null || (it.loPulsa.estaFueraDeLaOficina == false && loSaca(it, estado)) }

    private fun loSaca(boton: Boton<T>, estado: EstadoDelGuion<T>) = estado.turno in boton.personasQueElige() || salidas.any { it.boton === boton && it.estadoDeLlegada != null && it.estadoDeLlegada !== estado.state }

    fun estadosAlcanzables(): Set<State> {
        val vistos = LinkedHashSet(guion.estadosIniciales)
        var nuevos = vistos.toSet()
        while (nuevos.isNotEmpty()) {
            nuevos = salidas.filter { it.estadoDePartida.state in nuevos }.mapNotNull { it.estadoDeLlegada }.toSet() - vistos
            vistos += nuevos
        }
        return vistos
    }

    /** Los estados desde los que se llega a algún final, o se borra el expediente. */
    fun estadosQuePuedenAcabar(): Set<State> {
        val acaban = guion.states.states.filter { it.isFinal }.toMutableSet()
        do {
            val nuevos = salidas.filter { it.estadoDeLlegada in acaban || it.ultimoDestino is Destino.Borra }.map { it.estadoDePartida.state } - acaban
        } while (acaban.addAll(nuevos))
        return acaban
    }
}

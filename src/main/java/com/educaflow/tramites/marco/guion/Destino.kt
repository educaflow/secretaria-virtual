package com.educaflow.tramites.marco.guion

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import kotlin.reflect.KFunction1

/**
 * En qué acaba un botón o un documento. Es un dato, no una acción: el marco lo lee para comprobarlo y contarlo, y lo cumple cuando toca.
 *
 * Para añadir una manera de acabar, además de su clase aquí, se tocan seis sitios. Estos tres los señala el compilador, porque su `when` no tiene `else`:
 * - `EjecucionDelBoton.acabaEn`: hacerlo.
 * - `SalidasDelBoton.llegadas`: a dónde lleva.
 * - `EnsayoDelCodigo.sigue`: ensayarlo, o decir que no hay nada que ensayar.
 *
 * Estos otros tres, no:
 * - `BloqueDeDestino`: la palabra con la que se escribe.
 * - `RecorridoEnFrases.motivo`: contarlo en `recorrido.txt`.
 * - `ComprobacionDeEstados.esperaSinDocumento`: si puede ir a un estado que espera una firma.
 */
sealed class Destino<T : ExpedienteResoluble> {

    internal open val aviso: Aviso? = null

    /** Los destinos en los que puede acabar, quitando las condiciones. */
    internal open fun destinosPosibles(): List<Destino<T>> = listOf(this)

    internal class VaA<T : ExpedienteResoluble>(val estado: State, override val aviso: Aviso?) : Destino<T>()

    internal class Emite<T : ExpedienteResoluble>(val documento: Documento<T>) : Destino<T>()

    internal class DevuelveA<T : ExpedienteResoluble>(val estado: State, val motivo: KFunction1<T, String?>) : Destino<T>()

    internal class CierraSinDocumento<T : ExpedienteResoluble>(val estado: State, val porque: String, override val aviso: Aviso?) : Destino<T>()

    internal class Borra<T : ExpedienteResoluble> : Destino<T>()

    /** El documento que se estaba firmando se descarta y se vuelve al estado desde el que se emitió. No se escribe: lo pone el marco en «Atrás» y en el rechazo. */
    internal class VuelveAtras<T : ExpedienteResoluble>(val documento: Documento<T>) : Destino<T>()

    /** Llega una firma que se estaba esperando. Tampoco se escribe. */
    internal class FirmaRecibida<T : ExpedienteResoluble>(val documento: Documento<T>, val firma: Firma<T>) : Destino<T>()

    /** Una rama a la que nunca se llega. Si el repaso ve que sí se puede llegar, es un error. */
    internal class AquiNoSeLlega<T : ExpedienteResoluble> : Destino<T>() {
        override fun destinosPosibles() = emptyList<Destino<T>>()
    }

    internal class Segun<T : ExpedienteResoluble>(val campo: KFunction1<T, Enum<*>?>, val ramas: Map<Enum<*>, Destino<T>>) : Destino<T>() {
        val nombreCampo = campo.nombreDelCampo()

        /** Con el campo vacío no se va por ninguna rama. */
        fun vale(valor: Enum<*>) = Condicion<T>("$nombreCampo es $valor", null, setOf(nombreCampo), nombreCampo, valoresQueLaCumplen = setOf(valor), valoresPosibles = ramas.keys) { campo(it) === valor }

        override fun destinosPosibles() = ramas.values.flatMap { it.destinosPosibles() }
    }

    internal class Si<T : ExpedienteResoluble>(val condicion: Condicion<T>, val entonces: Destino<T>, val siNo: Destino<T>) : Destino<T>() {
        override fun destinosPosibles() = entonces.destinosPosibles() + siNo.destinosPosibles()
    }
}

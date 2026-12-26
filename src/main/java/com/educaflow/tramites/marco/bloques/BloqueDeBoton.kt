package com.educaflow.tramites.marco.bloques

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.CalculoDelBoton
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import com.educaflow.tramites.marco.vocabulario.todas
import kotlin.reflect.KFunction1

/** Lo que hace un botón: qué pide, qué calcula antes de nada y en qué acaba. */
class BloqueDeBoton<T : ExpedienteResoluble> internal constructor(guion: Guion<T>, donde: String) : BloqueDeDestino<T>(guion, donde) {

    internal val camposPedidos = mutableListOf<CampoPedido<T>>()
    internal val decisiones = mutableListOf<String>()
    internal val calculos = mutableListOf<CalculoDelBoton<T>>()
    private val rama = mutableListOf<Condicion<T>>()

    fun pide(pide: BloqueDeCampos<T>.() -> Unit) = BloqueDeCampos(guion, camposPedidos, rama.toList()).pide()

    /** Código propio del trámite: se ejecuta con lo pedido ya comprobado y ANTES de dibujar, firmar o registrar nada; dentro de una rama, solo si se va por ella. No hay otro sitio donde escribir en el expediente. */
    fun prepara(calculo: (T) -> Unit) {
        calculos += CalculoDelBoton(rama.toList().todas(), calculo)
    }

    /** Dentro de un botón, lo que se pide y lo que se prepara en una rama es solo de esa rama, igual que en [pideYDecide]. [rama] se ejecuta al leer el trámite, una vez por cada valor posible, no con el que se ha elegido. */
    override fun <V : Enum<V>> segun(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T> = porRamas(campo, rama)

    /** Pide el campo y dice en qué acaba cada uno de sus valores. Lo que se pide dentro de un valor solo se pide con él, y si no es él se vacía. [alElegir] se ejecuta al leer el trámite, una vez por cada valor posible, no con el que se ha elegido. */
    fun <V : Enum<V>> pideYDecide(campo: KFunction1<T, V?>, alElegir: (V) -> Destino<T>): Destino<T> {
        pide { campo(campo) }
        decisiones += campo.nombreDelCampo()
        return porRamas(campo, alElegir)
    }

    private fun <V : Enum<V>> porRamas(campo: KFunction1<T, V?>, alElegir: (V) -> Destino<T>) = ramifica(campo) { valor ->
        rama += cuando(campo, valor)
        alElegir(valor).also { rama.removeLast() }
    }
}

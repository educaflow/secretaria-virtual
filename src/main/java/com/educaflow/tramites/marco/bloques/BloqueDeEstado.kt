package com.educaflow.tramites.marco.bloques

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.siempre
import com.educaflow.tramites.marco.vocabulario.todas

/** Lo que se escribe dentro de un estado: sus botones. */
@Bloque
class BloqueDeEstado<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, private val estado: EstadoDelGuion<T>) {

    /**
     * [evento] es el del XML. Lo pulsa quien tiene el turno, salvo que se diga otro [loPulsa]. Con [confirma] se pregunta antes de hacerlo; con [soloSi] solo se ve y se admite si se cumple, y se mira con lo que ya está guardado, no con lo que se está tecleando.
     *
     * [tituloDelPanel] es el título del recuadro con lo que pide, cuando el del botón no sirve («Siguiente»).
     */
    fun boton(evento: String, titulo: String, confirma: String? = null, loPulsa: Quien<T>? = estado.turno, soloSi: Condicion<T> = siempre, tituloDelPanel: String = titulo, accion: BloqueDeBoton<T>.() -> Destino<T>) {
        val hecho = BloqueDeBoton(guion, "el botón $evento de ${estado.nombre}")
        val destino = guion.marcaUsado(hecho.accion())
        estado.botones += Boton(evento, loPulsa, titulo, confirma, listOf(estado.siempreQue, soloSi).todas(), hecho.camposPedidos.toList(), hecho.decisiones.toList(), hecho.calculos.toList(), destino, tituloDelPanel = tituloDelPanel)
    }

    /** Para cuando la persona elegida que tiene el turno no puede hacerlo: [loPulsa] elige a otra, que lo encuentra igual y recibe el aviso. */
    fun sePuedeReasignar(loPulsa: Quien<T> = Quien.UNIDAD_TRAMITADORA) {
        val persona = checkNotNull(estado.turno as? PersonaElegida<T>) { "En ${estado.nombre} no le toca a una persona elegida: no hay a quién cambiar" }
        val elMismo = estado.state
        boton("REASIGNAR", "Cambiar a otra persona", loPulsa = loPulsa) {
            pide { elige(persona) }
            vaA(elMismo)
        }
    }
}

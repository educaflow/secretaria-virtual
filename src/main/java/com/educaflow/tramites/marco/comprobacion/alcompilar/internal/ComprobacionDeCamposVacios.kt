package com.educaflow.tramites.marco.comprobacion.alcompilar.internal

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.comprobacion.CampoNecesario
import com.educaflow.tramites.marco.comprobacion.Sabido
import com.educaflow.tramites.marco.comprobacion.Salida
import com.educaflow.tramites.marco.comprobacion.SalidasDelBoton
import com.educaflow.tramites.marco.comprobacion.aseguraAlguna
import com.educaflow.tramites.marco.comprobacion.descarta
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.ReglaPropia
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.esUnaCasilla
import com.educaflow.tramites.marco.vocabulario.siempre

/** Las maneras de haberse rellenado un campo: con que se cumplan todas las condiciones de una, está relleno. */
private typealias Maneras<T> = List<List<Condicion<T>>>

/** Cómo puede estar un expediente al llegar a un estado: qué campos tiene rellenos, qué se sabe de lo decidido y dónde se emitió lo que espera firma. Con [quiza], a lo mejor no se puede llegar así. */
private data class Momento<T : ExpedienteResoluble>(val rellenos: Map<String, Maneras<T>>, val sabido: Sabido, val origenes: Map<Documento<T>, State>, val quiza: Boolean = false)

/**
 * Recorre el trámite por todos sus caminos sabiendo qué está relleno en cada punto, y dice dónde se usa algo que todavía puede estar vacío: la persona a la que le toca o que firma, el campo de un `segun`, el fichero de un documento, el motivo de una devolución.
 *
 * Es seguro que un campo está relleno si lo ha pedido, y como obligatorio, un botón por el que se ha pasado. Si lo pidió solo a veces, hace falta que por el camino se sepa que se cumplía esa misma condición.
 * Solo es un fallo cuando es seguro que puede estar vacío. Si depende de una condición escrita con palabras, de un `prepara` o de un campo optativo, que aquí no se entienden, es una duda: sale como `OJO` en el recorrido y la resuelve quien lo lee.
 *
 * Un ejemplo. En un estado se pide `campo(E::getUrgente)` y `soloSi(cuando(E::getUrgente)) { adjunto(E::getFactura) }`, y se pasa a otro, donde un botón emite un documento que es esa factura:
 * - Si el botón se puede pulsar siempre, es un fallo: sin marcar `urgente` se llega igual, y no hay factura.
 * - Si el botón lleva `soloSi = cuando(E::getUrgente)`, está bien: solo se puede pulsar cuando la factura se ha pedido.
 * - Si la factura se pide con `soloSi(cuando("hace falta") { … })` y el botón se puede pulsar siempre, es una duda: con esas palabras no se sabe si puede faltar.
 */
internal class ComprobacionDeCamposVacios<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val inventados = ExpedientesInventados(guion)
    private val fallos = LinkedHashSet<String>()
    private val dudas = LinkedHashSet<String>()
    private val momentos = LinkedHashMap<State, MutableSet<Momento<T>>>()
    private val porAndar = ArrayDeque<Pair<State, Momento<T>>>()
    private val seHanPodidoPulsar = mutableSetOf<Boton<T>>()

    private val yaImpresos = mutableSetOf<Pair<String, String>>()

    /** Lo que ya se ha dicho que falta al pulsar este botón: a partir de aquí se da por relleno, para no repetirlo en todos los pasos siguientes. */
    private val yaDichos = mutableSetOf<String>()

    /** De los que puede decir algo una condición sobre un campo. */
    private val decisiones = inventados.campos.filter(inventados::esUnaDecision)
    private val alCrearlo = if (guion.calculaAlCrear) inventados.efectosDe(guion::ponLosValoresIniciales) else emptyMap()
    private val calculos = guion.botones.flatMap { it.calculos }.filter { it.esDelTramite }.associateWith { inventados.efectosDe(it.calculo) }

    /** Las decisiones que alguien toma eligiendo entre todos los valores: cualquiera de ellos se puede dar. */
    private val decididos = run {
        val conPegas = guion.camposPedidos.filter { campoPedido -> campoPedido.reglas.any { it is ReglaPropia } }.map { it.nombre }
        val calculados = (calculos.values + alCrearlo).flatMap(::loQueToca)
        guion.camposPedidos.map { it.nombre }.filter { it in decisiones }.toSet() - conPegas.toSet() - calculados.toSet() + "presentadoEnPapel"
    }

    init {
        val deSerie: Map<String, Maneras<T>> = inventados.deSerie.associateWith { SIEMPRE }
        guion.estadosIniciales.forEach { llega(it, Momento(trasCalcular(deSerie, alCrearlo, siempre), emptyMap(), emptyMap())) }
        while (porAndar.isNotEmpty()) {
            val (state, momento) = porAndar.removeFirst()
            guion.estados[state]?.let { estado -> estado.botones.forEach { pulsa(it, estado, momento) } }
        }
    }

    fun fallos(): List<String> = fallos.toList() + nuncaSePulsan()

    fun dudas(): List<String> = dudas.toList()

    /** Lo que puede no haberse rellenado al llegar a un estado, según por dónde se haya llegado. */
    fun camposQuePuedenFaltar(estado: EstadoDelGuion<T>): Set<Set<String>> = losQueNoEstan(estado) { maneras -> maneras.all { OPTATIVO in it } }

    /** Lo que es seguro que no se ha rellenado. */
    fun camposQueFaltan(estado: EstadoDelGuion<T>): Set<Set<String>> = losQueNoEstan(estado) { it.isEmpty() }

    private fun losQueNoEstan(estado: EstadoDelGuion<T>, falta: (Maneras<T>) -> Boolean) = momentos[estado.state].orEmpty().map { momento -> inventados.campos.filter { falta(momento.rellenos[it].orEmpty()) }.toSet() }.toSet()

    private fun nuncaSePulsan(): List<String> {
        val alcanzados = guion.estados.values.filter { it.state in momentos }
        return alcanzados.flatMap { estado -> (estado.botonesQuePulsaAlguien() - seHanPodidoPulsar).filter { it.soloSi.esSiempre == false }.map { "En ${estado.nombre} no se podría pulsar nunca ${it.evento}: solo se puede si ${it.soloSi}, y ahí no se da el caso" } }
    }

    private fun llega(state: State, momento: Momento<T>) {
        val vistos = momentos.getOrPut(state) { LinkedHashSet() }
        if (momento.copy(quiza = false) !in vistos && vistos.add(momento)) {
            porAndar += state to momento
        }
    }

    /****************************************************************************/
    /****************************** Pulsar un botón *****************************/
    /****************************************************************************/

    private fun pulsa(boton: Boton<T>, estado: EstadoDelGuion<T>, antes: Momento<T>) {
        val rellenos = alPulsar(boton, antes)
        yaDichos.clear()
        val cambiados = boton.calculos.flatMap { loQueToca(calculos[it].orEmpty()) }.toSet()
        val salidas = SalidasDelBoton(guion, estado, boton, decisiones.toSet() - cambiados) { falta, salida -> exige(falta, salida, rellenos, antes) }.salidas(antes.sabido + loQueSeSabeDe(antes))
        if (salidas.isNotEmpty()) {
            seHanPodidoPulsar += boton
        }
        salidas.filter { it.ultimoDestino is Destino.AquiNoSeLlega }.forEach { dice(aquiNoSeLlega(it), esSeguro(it, antes)) }
        salidas.filter { it.estadoDeLlegada != null && esElOrigen(it, antes) }.forEach { sigue(it, it.estadoDeLlegada!!, rellenos, antes) }
    }

    /** Lo que no se ha rellenado nunca también dice algo: una casilla está sin marcar y una decisión, sin tomar. */
    private fun loQueSeSabeDe(momento: Momento<T>): Sabido = decisiones.filter { it !in momento.rellenos }.associateWith { setOf(false, null) }

    /** Lo que se pide sustituye a lo que hubiera, y al elegir a otra persona se vacía lo que escribió la anterior. */
    private fun alPulsar(boton: Boton<T>, antes: Momento<T>): Map<String, Maneras<T>> {
        val pedidos = boton.camposPedidos.groupBy({ it.nombre }, ::cuandoSeRellena)
        val deLasAnteriores = boton.personasQueElige().filter { it.nombreCampo in antes.rellenos }.flatMap { guion.camposQueSoloRellena(it) }
        return boton.calculos.fold(antes.rellenos - deLasAnteriores.toSet() + pedidos) { hasta, calculo -> trasCalcular(hasta, calculos[calculo].orEmpty(), calculo.seHace) }
    }

    private fun cuandoSeRellena(campoPedido: CampoPedido<T>): List<Condicion<T>> = when {
        campoPedido.esUnaCasilla() -> campoPedido.sePideSi.condicionesUnidas
        campoPedido.obligatorio.esNunca -> campoPedido.sePideSi.condicionesUnidas + OPTATIVO
        else -> campoPedido.sePideSi.condicionesUnidas + campoPedido.obligatorio.condicionesUnidas
    }

    private fun trasCalcular(rellenos: Map<String, Maneras<T>>, efectos: Map<String, Efecto>, seHace: Condicion<T>): Map<String, Maneras<T>> = rellenos + efectos.mapValues { (campo, efecto) ->
        val deAntes = rellenos[campo].orEmpty()
        when (efecto) {
            Efecto.NADA, Efecto.LO_CAMBIA -> deAntes
            Efecto.LO_RELLENA_SIEMPRE -> (deAntes + listOf(seHace.condicionesUnidas)).distinct()
            Efecto.LO_RELLENA_A_VECES -> (deAntes + listOf(seHace.condicionesUnidas + CALCULADO)).distinct()
            Efecto.LO_VACIA -> listOf(listOf(CALCULADO))
        }
    }.filterValues { it.isNotEmpty() }

    private fun loQueToca(efectos: Map<String, Efecto>) = efectos.filterValues { it != Efecto.NADA }.keys

    /** Se vuelve al estado desde el que se emitió de verdad, no a cualquiera de los que lo pueden emitir. */
    private fun esElOrigen(salida: Salida<T>, antes: Momento<T>): Boolean {
        val documento = (salida.ultimoDestino as? Destino.VuelveAtras)?.documento ?: return true
        return documento.siLoRechazanVuelveA != null || antes.origenes[documento] === salida.estadoDeLlegada
    }

    /****************************************************************************/
    /**************************** Llegar a un estado ****************************/
    /****************************************************************************/

    private fun sigue(salida: Salida<T>, hasta: State, rellenos: Map<String, Maneras<T>>, antes: Momento<T>) {
        val turno = guion.turnoDe(hasta)
        if (turno is PersonaElegida<T>) {
            exige(CampoNecesario(turno.nombreCampo, "dice a quién le toca en ${hasta.phase.code}/${hasta.code}"), salida, rellenos, antes)
        }
        val quedan = rellenos.mapValues { (_, maneras) -> alAcabar(maneras, salida.sabido) }.filterValues { it.isNotEmpty() } + yaDichos.associateWith { SIEMPRE }
        val valen = if (salida.boton.loPulsa == null || turno === salida.boton.loPulsa) quedan else quedan - yaAtendido(salida.boton.loPulsa, quedan)
        val sabido = if (hasta in guion.estadosDeEspera) salida.sabido else salida.sabido.filterKeys { it in decisiones }
        llega(hasta, Momento(valen, sabido - (rellenos.keys - valen.keys), antes.origenes + origen(salida), esSeguro(salida, antes) == false))
    }

    /** Con lo que se sabe al acabar el camino, unas maneras ya no se han podido dar y otras son seguras. */
    private fun alAcabar(maneras: Maneras<T>, sabido: Sabido): Maneras<T> {
        val posibles = maneras.filter { manera -> manera.none { sabido.descarta(it) } }
        return if (sabido.aseguraAlguna(posibles)) SIEMPRE else posibles
    }

    /** Lo mismo que hace [Guion.borraElMotivoDeLaDevolucion]. */
    private fun yaAtendido(quien: Quien<T>, rellenos: Map<String, Maneras<T>>) = guion.devolucionesA(quien).filter { rellenos[it.campoDelMotivo] == SIEMPRE }.flatMap { it.camposQueSeVacian }.toSet()

    private fun origen(salida: Salida<T>): Map<Documento<T>, State> {
        val documento = (salida.ultimoDestino as? Destino.Emite)?.documento ?: return emptyMap()
        return mapOf(documento to salida.estadoDePartida.state)
    }

    private fun exige(falta: CampoNecesario, salida: Salida<T>, rellenos: Map<String, Maneras<T>>, antes: Momento<T>) {
        val maneras = rellenos[falta.campo].orEmpty().filter { manera -> manera.none { salida.sabido.descarta(it) } }
        if (salida.sabido.aseguraAlguna(maneras)) {
            return
        }
        if (falta.siSeVe != null) {
            return saleEnBlanco(falta, falta.siSeVe, salida, maneras)
        }
        val esSeguro = esSeguro(salida, antes) && maneras.flatten().all(::seSabe)
        dice("En ${salida.dondeEs}: ${falta.campo} ${falta.para}, y por ese camino puede estar vacío. ${if (esSeguro) comoSeArregla(falta.campo, maneras) else "${porQue(maneras)}, si es que se puede ir por él"}", esSeguro)
        yaDichos += falta.campo
    }

    /** Se dice una vez por documento. Si el párrafo tiene su `visible` y el campo se pide con una condición en palabras, serán la misma dicha de dos maneras. */
    private fun saleEnBlanco(falta: CampoNecesario, siSeVe: Condicion<*>, salida: Salida<T>, maneras: Maneras<T>) {
        val seraLoMismo = siSeVe.esSiempre == false && maneras.flatten().any { it !== OPTATIVO && it !== CALCULADO && seSabe(it) == false }
        val puedeFaltar = falta.campo in inventados.campos && falta.campo !in decisiones
        if (puedeFaltar && seraLoMismo == false && yaImpresos.add(falta.campo to falta.para)) {
            dice("En ${salida.dondeEs}: ${falta.campo} ${falta.para}, y puede salir en blanco. ${porQue(maneras)}", esSeguro = false)
        }
    }

    private fun dice(que: String, esSeguro: Boolean) {
        (if (esSeguro) fallos else dudas) += que
    }

    /** Todo lo que tiene que pasar para llegar ahí puede pasar. */
    private fun esSeguro(salida: Salida<T>, antes: Momento<T>) = antes.quiza == false && (salida.boton.soloSi.condicionesUnidas + salida.casos).all(::seSabe)

    private fun seSabe(condicion: Condicion<T>) = condicion.esSiempre || condicion.deQueHabla in decididos

    private fun aquiNoSeLlega(salida: Salida<T>): String {
        val aDonde = if (salida.documentosCompletados.isEmpty()) "se llega a aquiNoSeLlega(), o a un documento al que no le toca ninguna de sus firmas" else "se completa ${salida.documentosCompletados.last().comoSeLlama} y su alCompletarse es ahí aquiNoSeLlega()"
        return "En ${salida.dondeEs} $aDonde"
    }

    private fun porQue(maneras: Maneras<T>): String {
        val aVeces = maneras.joinToString(", o si ") { manera -> manera.filter { it.esSiempre == false }.joinToString(" y ") { it.enFrase } }
        return if (aVeces.isEmpty()) "Por ese camino no se rellena" else "Solo se rellena si $aVeces"
    }

    private fun comoSeArregla(campo: String, maneras: Maneras<T>) =
        if (maneras.isEmpty()) "Pida $campo, y como obligatorio, en ese botón o en todos los que llevan hasta él" else "${porQue(maneras)}: pídalo siempre, o ponga aquí un si(…) con esa misma condición"

    private companion object {
        val SIEMPRE = listOf(emptyList<Nothing>())
        val OPTATIVO = Condicion<Any?>("quieren, porque es optativo", null) { true }
        val CALCULADO = Condicion<Any?>("lo escribe un prepara, que quizá no lo hace siempre", null) { true }
    }
}

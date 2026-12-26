package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.comprobacion.Salida
import com.axelor.meta.db.MetaFile
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.comprobacion.MapaDelTramite
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.prueba.Tramite
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.siempre
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** El recorrido.txt es lo que lee quien no va a leer el código: aquí se ejecuta cada botón en cada caso y se mira que haya pasado justo lo que dice. */
class MapaDelTramiteTest {

    @Test
    fun pasos_loQueDiceElRecorridoEsLoQueSeEjecuta() {
        val mentiras = MundoDePrueba().use { mundo -> (GeneradorDeTramites.todos + GuionDeMuchos + GuionDeMuchosEnPalabras + Tramite.guion + ConRenuncia.deTodos).flatMap { Viaje(it, mundo).mentiras() } }

        assertEquals(emptyList<String>(), mentiras)
    }

    /** El secretario firma lo que se acepta y el director lo que se rechaza: que firme uno lo que le toca al otro no es un camino. */
    @Test
    fun pasos_conFirmasCondicionales_soloLosQueSonPosibles() {
        val salidas = MapaDelTramite(GuionDeMuchos).salidas.filter { it.boton.evento == "RESOLVER" }

        assertEquals(listOf("tipoResolucion es ACEPTAR -> PENDIENTE_FIRMA_SECRETARIO", "tipoResolucion es RECHAZAR -> PENDIENTE_FIRMA_DIRECTOR"), salidas.map { "${it.enQueCasos.joinToString()} -> ${it.estadoDeLlegada?.code}" })
    }
}

private class Viaje<T : ExpedienteResoluble>(private val guion: Guion<T>, private val mundo: MundoDePrueba) {

    private val salidas = MapaDelTramite(guion).salidas
    private val esperas = guion.documentos.flatMap { it.firmas }.mapNotNull { it.estadoDeEspera }.toSet()

    /** A donde se espera una firma que solo hace falta a veces, dicho con palabras: puede que ningún expediente de los de aquí llegue. */
    private val quizas = guion.documentos.flatMap { it.firmas }.filter { it.soloSi !== siempre && it.soloSi.campos.isEmpty() }.mapNotNull { it.estadoDeEspera }.toSet()
    private val comprobados = mutableSetOf<Salida<T>>()
    private val pulsados = mutableSetOf<Boton<T>>()
    private val mentiras = mutableListOf<String>()

    /** Los que esperan una firma, tal como los ha dejado quien ha emitido el documento. */
    private val esperando = ArrayDeque<T>()
    private val yaVistos = mutableSetOf<List<Any?>>()

    /** Un camino que depende de un `cuando("en palabras")`, un plazo vencido por ejemplo, puede no darse con estos expedientes. */
    fun mentiras(): List<String> {
        mundo.mira(MundoDePrueba.QUIEN_TODO_LO_PUEDE)
        guion.estados.values.filter { it.state !in esperas }.forEach { estado -> estado.botones.forEach { boton -> casos(estado, boton).forEach { pulsa(estado, boton, it) } } }
        while (esperando.isNotEmpty()) {
            val expediente = esperando.removeFirst()
            val estado = guion.estados.values.first { it.state.code == expediente.codeState && it.state.phase.code == expediente.codePhase }
            estado.botones.forEach { pulsa(estado, it, mundo.copia(expediente)) }
        }
        val nunca = (salidas.filter { it.ultimoDestino !is Destino.Borra && it.estadoDePartida.state !in quizas } - comprobados).filter { paso -> paso.casos.none { it.campos.isEmpty() } && (paso.boton in pulsados || paso.boton.soloSi.condicionesUnidas.none { it !== siempre && it.campos.isEmpty() }) }
        return mentiras + nunca.map { "${it.enUnaLinea()}: lo dice el recorrido y no pasa nunca" }
    }

    /** Un expediente por cada combinación de aquello de lo que dependen los caminos. */
    private fun casos(estado: EstadoDelGuion<T>, boton: Boton<T>): List<T> {
        val condiciones = salidas.filter { it.estadoDePartida.state in esperas || it.boton === boton }.flatMap { it.casos } + boton.soloSi.condicionesUnidas
        val valores = condiciones.filter { it.campos.isNotEmpty() }.associate { it.deQueHabla to it.valoresPosibles.filterNotNull() } + if (guion.admitePapel) mapOf("presentadoEnPapel" to listOf(true, false)) else emptyMap()
        return combina(valores).flatMap { caso -> listOf(false, true).map { registrado -> mundo.expediente(guion, estado.state, caso, registrado) } }
    }

    private fun pulsa(estado: EstadoDelGuion<T>, boton: Boton<T>, expediente: T) {
        if (boton.soloSi.seCumple(expediente) == false || boton.evento == "DELETE") {
            return
        }
        (boton.destino as? Destino.FirmaRecibida)?.documento?.campos?.let { it.escribe(expediente, it.firmado, MetaFile()) }
        val antes = mundo.copia(expediente)
        pulsados += boton
        mundo.completados.clear()
        if (mundo.pulsa(guion, boton.evento, expediente) == false) {
            mentiras += "${boton.evento} de ${estado.nombre} no se ha podido pulsar"
            return
        }
        val losQueCuadran = salidas.filter { it.estadoDePartida === estado && it.boton === boton && it.casos.all { caso -> caso.seCumple(antes) } && it.esLoQueHaPasado(expediente) }
        val losQueSeEsperaban = salidas.filter { it.estadoDePartida === estado && it.boton === boton && it.casos.all { caso -> caso.seCumple(antes) } && it.ultimoDestino !is Destino.VuelveAtras }
        comprobados += losQueCuadran
        if (losQueCuadran.size != 1 || losQueSeEsperaban.any { it !in losQueCuadran }) {
            mentiras += "${boton.evento} de ${estado.nombre} acaba en ${expediente.codeState} con ${mundo.completados.map { it.comoSeLlama }} y el recorrido dice ${losQueSeEsperaban.map { it.enUnaLinea() }}"
        }
        if (guion.estados.values.any { it.state in esperas && it.esElDe(expediente) } && yaVistos.add(listOf(expediente.codeState, estado.nombre, guion.yaSeRegistro.seCumple(antes)) + casosDe(antes))) {
            esperando += expediente
        }
    }

    private fun casosDe(expediente: T) = salidas.flatMap { it.casos }.filter { it.campos.isNotEmpty() }.map { it.seCumple(expediente) }

    private fun EstadoDelGuion<T>.esElDe(expediente: T) = state.code == expediente.codeState && state.phase.code == expediente.codePhase

    private fun Salida<T>.esLoQueHaPasado(expediente: T) = estadoDeLlegada?.code == expediente.codeState && estadoDeLlegada?.phase?.code == expediente.codePhase && documentosCompletados == mundo.completados

    private fun Salida<T>.enUnaLinea() = "${guion.modelo.simpleName}: ${boton.evento} de ${estadoDePartida.nombre} (${enQueCasos.joinToString()}) completa ${documentosCompletados.map { it.comoSeLlama }} y acaba en ${estadoDeLlegada?.code}"
}

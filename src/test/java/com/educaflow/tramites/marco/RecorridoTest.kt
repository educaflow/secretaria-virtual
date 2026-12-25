package com.educaflow.tramites.marco

import com.axelor.meta.db.MetaFile
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.prueba.Tramite
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** El recorrido.txt es lo que lee quien no va a leer el código: aquí se ejecuta cada botón en cada caso y se mira que haya pasado justo lo que dice. */
class RecorridoTest {

    @Test
    fun pasos_loQueDiceElRecorridoEsLoQueSeEjecuta() {
        val mentiras = MundoDePrueba().use { mundo -> (Tramites.todos + GuionDeMuchos + GuionDeMuchosEnPalabras + Tramite + ConRenuncia.deTodos).flatMap { Viaje(it, mundo).mentiras() } }

        assertEquals(emptyList<String>(), mentiras)
    }

    /** El secretario firma lo que se acepta y el director lo que se rechaza: que firme uno lo que le toca al otro no es un camino. */
    @Test
    fun pasos_conFirmasCondicionales_soloLosQueSonPosibles() {
        val pasos = Recorrido(GuionDeMuchos).pasos.filter { it.boton.evento == "RESOLVER" }

        assertEquals(listOf("tipoResolucion es ACEPTAR -> PENDIENTE_FIRMA_SECRETARIO", "tipoResolucion es RECHAZAR -> PENDIENTE_FIRMA_DIRECTOR"), pasos.map { "${it.enQueCasos.joinToString()} -> ${it.hasta?.code}" })
    }
}

private class Viaje<T : ExpedienteResoluble>(private val guion: Guion<T>, private val mundo: MundoDePrueba) {

    private val pasos = Recorrido(guion).pasos
    private val esperas = guion.documentos.flatMap { it.firmas }.mapNotNull { it.espera }.toSet()

    /** A donde se espera una firma que solo hace falta a veces, dicho con palabras: puede que ningún expediente de los de aquí llegue. */
    private val quizas = guion.documentos.flatMap { it.firmas }.filter { it.soloSi !== siempre && it.soloSi.campos.isEmpty() }.mapNotNull { it.espera }.toSet()
    private val comprobados = mutableSetOf<Paso<T>>()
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
        val nunca = (pasos.filter { it.ultimo !is Destino.Borra && it.desde.state !in quizas } - comprobados).filter { paso -> paso.casos.none { it.campos.isEmpty() } && (paso.boton in pulsados || paso.boton.soloSi.partes.none { it !== siempre && it.campos.isEmpty() }) }
        return mentiras + nunca.map { "${it.enUnaLinea()}: lo dice el recorrido y no pasa nunca" }
    }

    /** Un expediente por cada combinación de aquello de lo que dependen los caminos. */
    private fun casos(estado: Estado<T>, boton: Boton<T>): List<T> {
        val condiciones = pasos.filter { it.desde.state in esperas || it.boton === boton }.flatMap { it.casos } + boton.soloSi.partes
        val valores = condiciones.filter { it.campos.isNotEmpty() }.associate { it.sobre to it.todos.filterNotNull() } + if (guion.enPapel) mapOf("presentadoEnPapel" to listOf(true, false)) else emptyMap()
        return combina(valores).flatMap { caso -> listOf(false, true).map { registrado -> mundo.expediente(guion, estado.state, caso, registrado) } }
    }

    private fun pulsa(estado: Estado<T>, boton: Boton<T>, expediente: T) {
        if (boton.soloSi.seCumple(expediente) == false || boton.evento == "DELETE") {
            return
        }
        (boton.destino as? Destino.Firmado)?.documento?.campos?.let { it.escribe(expediente, it.firmado, MetaFile()) }
        val antes = mundo.copia(expediente)
        pulsados += boton
        mundo.completados.clear()
        if (mundo.pulsa(guion, boton.evento, expediente) == false) {
            mentiras += "${boton.evento} de ${estado.nombre} no se ha podido pulsar"
            return
        }
        val losQueCuadran = pasos.filter { it.desde === estado && it.boton === boton && it.casos.all { caso -> caso.seCumple(antes) } && it.esLoQueHaPasado(expediente) }
        val losQueSeEsperaban = pasos.filter { it.desde === estado && it.boton === boton && it.casos.all { caso -> caso.seCumple(antes) } && it.ultimo !is Destino.AlOrigen }
        comprobados += losQueCuadran
        if (losQueCuadran.size != 1 || losQueSeEsperaban.any { it !in losQueCuadran }) {
            mentiras += "${boton.evento} de ${estado.nombre} acaba en ${expediente.codeState} con ${mundo.completados.map { it.comoSeLlama }} y el recorrido dice ${losQueSeEsperaban.map { it.enUnaLinea() }}"
        }
        if (guion.estados.values.any { it.state in esperas && it.esElDe(expediente) } && yaVistos.add(listOf(expediente.codeState, estado.nombre, guion.yaSeRegistro.seCumple(antes)) + casosDe(antes))) {
            esperando += expediente
        }
    }

    private fun casosDe(expediente: T) = pasos.flatMap { it.casos }.filter { it.campos.isNotEmpty() }.map { it.seCumple(expediente) }

    private fun Estado<T>.esElDe(expediente: T) = state.code == expediente.codeState && state.phase.code == expediente.codePhase

    private fun Paso<T>.esLoQueHaPasado(expediente: T) = hasta?.code == expediente.codeState && hasta?.phase?.code == expediente.codePhase && completados == mundo.completados

    private fun Paso<T>.enUnaLinea() = "${guion.modelo.simpleName}: ${boton.evento} de ${desde.nombre} (${enQueCasos.joinToString()}) completa ${completados.map { it.comoSeLlama }} y acaba en ${hasta?.code}"
}

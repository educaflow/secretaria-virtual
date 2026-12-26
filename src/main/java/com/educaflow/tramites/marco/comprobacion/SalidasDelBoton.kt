package com.educaflow.tramites.marco.comprobacion

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.alReves
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import com.educaflow.tramites.marco.vocabulario.tipoJava

/** Una manera de salir de un estado: con qué botón, en qué casos, qué documentos quedan completos por el camino y a dónde se llega (null si se borra). */
internal class Salida<T : ExpedienteResoluble>(val estadoDePartida: EstadoDelGuion<T>, val boton: Boton<T>, val casos: List<Condicion<T>>, val documentosCompletados: List<Documento<T>>, val ultimoDestino: Destino<T>, val estadoDeLlegada: State?, val sabido: Sabido) {
    val enQueCasos = casos.map { it.enFrase }.distinct()

    /** Para los mensajes: «el botón RESOLVER de RESOLUCION/PENDIENTE (tipoResolucion es ACEPTAR)». */
    val dondeEs = "el botón ${boton.evento} de ${estadoDePartida.nombre}${enQueCasos.entreParentesis()}"
}

internal fun List<String>.entreParentesis() = if (isEmpty()) "" else joinToString(", ", " (", ")")

/** Algo sin lo que un destino fallaría al cumplirse: el campo del que depende y para qué hace falta. Con [siSeVe] no fallaría: solo saldría en blanco en un párrafo que se ve entonces. */
internal class CampoNecesario(val campo: String, val para: String, val siSeVe: Condicion<*>? = null)

/** Un botón pulsado sobre el papel: todos los sitios en los que puede acabar, sin ejecutar nada. Los caminos por los que no se puede ir, porque se contradicen, no están. */
internal class SalidasDelBoton<T : ExpedienteResoluble>(private val guion: Guion<T>, private val estado: EstadoDelGuion<T>, private val boton: Boton<T>, private val loQueNoCambia: Set<String> = emptySet(), private val alHacerFalta: (CampoNecesario, Salida<T>) -> Unit = { _, _ -> }) {

    /** Si el botón calcula algo, de lo que se sabía solo vale [loQueNoCambia]. Partiendo de lo [sabido] al llegar al estado. */
    fun salidas(sabido: Sabido): List<Salida<T>> = llegadas(boton.destino, alPulsar(sabido))

    /** Lo que se pide o se calcula al pulsar puede cambiar lo que se sabía. */
    private fun alPulsar(sabido: Sabido): Hasta? {
        val alEmpezar = Hasta(sabido).si(boton.soloSi)?.sabido ?: return null
        val sigueSiendoVerdad = if (boton.calculaAlgo) alEmpezar.filterKeys { it in loQueNoCambia } else alEmpezar - boton.camposPedidos.map { it.nombre }.toSet()
        return Hasta(sigueSiendoVerdad + boton.camposPedidos.rellenas())
    }

    /** Lo que ha pasado desde que se pulsó el botón. */
    private inner class Hasta(val sabido: Sabido, val casos: List<Condicion<T>> = emptyList(), val completados: List<Documento<T>> = emptyList()) {

        /** Null si por aquí ya no se puede cumplir. Lo que se cumple siempre no es un caso. */
        fun si(condicion: Condicion<T>): Hasta? = condicion.condicionesUnidas.fold(this as Hasta?) { aqui, parte -> aqui?.siSolo(parte) }

        private fun siSolo(condicion: Condicion<T>): Hasta? {
            val posibles = sabido.posibles(condicion)
            val quedan = posibles intersect condicion.valoresQueLaCumplen
            return if (quedan.isEmpty()) null else if (quedan == posibles) this else Hasta(sabido + (condicion.deQueHabla to quedan), casos + condicion, completados)
        }

        fun completo(documento: Documento<T>) = Hasta(sabido, casos, completados + documento)

        fun llega(destino: Destino<T>, hasta: State?) = Salida(estado, boton, casos, completados, destino, hasta, sabido)

        fun haceFalta(campo: String, para: String, destino: Destino<T>, siSeVe: Condicion<T>? = null) = alHacerFalta(CampoNecesario(campo, para, siSeVe), llega(destino, null))
    }

    /****************************************************************************/
    /********************************* Destinos *********************************/
    /****************************************************************************/

    private fun llegadas(destino: Destino<T>, aqui: Hasta?): List<Salida<T>> = if (aqui == null) emptyList() else when (destino) {
        is Destino.VaA -> avisado(destino, destino.aviso, aqui, destino.estado)
        is Destino.DevuelveA -> devuelto(destino, aqui)
        is Destino.CierraSinDocumento -> avisado(destino, destino.aviso, aqui, destino.estado)
        is Destino.Borra, is Destino.AquiNoSeLlega -> listOf(aqui.llega(destino, null))
        is Destino.VuelveAtras -> origenes(destino.documento).map { aqui.llega(destino, it) }
        is Destino.Segun -> segun(destino, aqui)
        is Destino.Si -> llegadas(destino.entonces, aqui.si(destino.condicion)) + llegadas(destino.siNo, aqui.si(destino.condicion.alReves()))
        is Destino.Emite -> emitido(destino, aqui)
        is Destino.FirmaRecibida -> firmas(destino.documento, destino.documento.firmas.dropWhile { it !== destino.firma }.drop(1), aqui, destino, yaTieneAlguna = true)
    }

    private fun avisado(destino: Destino<T>, aviso: Aviso?, aqui: Hasta, estado: State): List<Salida<T>> {
        aviso?.campoDelMotivo?.let { aqui.haceFalta(it, "es el motivo que lleva el aviso «${aviso.asunto}»", destino) }
        return listOf(aqui.llega(destino, estado))
    }

    private fun devuelto(destino: Destino.DevuelveA<T>, aqui: Hasta): List<Salida<T>> {
        aqui.haceFalta(destino.motivo.nombreDelCampo(), "explica por qué se devuelve", destino)
        return listOf(aqui.llega(destino, destino.estado))
    }

    private fun segun(destino: Destino.Segun<T>, aqui: Hasta): List<Salida<T>> {
        aqui.haceFalta(destino.nombreCampo, "es de lo que depende a dónde se va", destino)
        return destino.ramas.flatMap { (valor, rama) -> llegadas(rama, aqui.si(destino.vale(valor))) }
    }

    private fun origenes(documento: Documento<T>) = documento.siLoRechazanVuelveA?.let { listOf(it) } ?: guion.estadosQueLoEmiten(documento).map { it.state }

    /****************************************************************************/
    /******************************** Documentos ********************************/
    /****************************************************************************/

    private fun emitido(destino: Destino.Emite<T>, aqui: Hasta): List<Salida<T>> {
        val documento = destino.documento
        documento.ficheroQueNecesita?.let { aqui.haceFalta(it.nombreDelCampo(), "es el fichero de ${documento.comoSeLlama}".replace("de el ", "del "), destino) }
        documento.camposQueImprime.forEach { dato -> aqui.si(dato.siSeVe)?.haceFalta(dato.campo, "lo imprime ${documento.comoSeLlama}", destino, dato.siSeVe) }
        if (guion.seAdjuntaAntesDeEmitirlo(documento) == false) {
            return firmas(documento, documento.firmas, aqui, destino, yaTieneAlguna = false)
        }
        val enPapel = aqui.si(guion.sePresentoEnPapel)?.let { completo(documento, it, destino) }.orEmpty()
        return firmas(documento, documento.firmas, aqui.si(guion.sePresentoEnPapel.alReves()), destino, yaTieneAlguna = false) + enPapel
    }

    private fun firmas(documento: Documento<T>, quedan: List<Firma<T>>, aqui: Hasta?, destino: Destino<T>, yaTieneAlguna: Boolean): List<Salida<T>> {
        if (aqui == null) {
            return emptyList()
        }
        val firma = quedan.firstOrNull() ?: return sinMasFirmas(documento, aqui, destino, yaTieneAlguna)
        val laFirma = aqui.si(firma.soloSi)
        val siLaFirma = if (firma.estadoDeEspera == null) firmas(documento, quedan.drop(1), laFirma, destino, yaTieneAlguna = true) else listOfNotNull(laFirma?.let { espera(documento, firma, it, destino) })
        return siLaFirma + firmas(documento, quedan.drop(1), aqui.si(firma.soloSi.alReves()), destino, yaTieneAlguna)
    }

    private fun espera(documento: Documento<T>, firma: Firma<T>, aqui: Hasta, destino: Destino<T>): Salida<T> {
        (firma as? Firma.EnBandeja)?.persona?.let { aqui.haceFalta(it.nombreCampo, "tiene que firmar ${documento.comoSeLlama}", destino) }
        return aqui.llega(destino, firma.estadoDeEspera)
    }

    private fun sinMasFirmas(documento: Documento<T>, aqui: Hasta, destino: Destino<T>, yaTieneAlguna: Boolean) =
        if (yaTieneAlguna || documento.porqueNoLoFirmaNadie != null) completo(documento, aqui, destino) else listOf(aqui.llega(Destino.AquiNoSeLlega(), null))

    /** Un documento que se emite a sí mismo no acabaría nunca: se corta aquí y lo dice el repaso. */
    private fun completo(documento: Documento<T>, aqui: Hasta, destino: Destino<T>): List<Salida<T>> {
        if (documento in aqui.completados) {
            return listOf(aqui.completo(documento).llega(destino, null))
        }
        return documento.alCompletarse?.let { llegadas(it, aqui.completo(documento)) }.orEmpty()
    }
}

/** Un enumerado obligatorio no puede estar vacío. */
internal fun <T : ExpedienteResoluble> List<CampoPedido<T>>.rellenas(): Sabido {
    val obligatorios = filter { it.esObligatorioSinCondiciones() && it.campo.tipoJava().isEnum }
    return obligatorios.associate { it.nombre to it.campo.tipoJava().enumConstants.toSet() }
}

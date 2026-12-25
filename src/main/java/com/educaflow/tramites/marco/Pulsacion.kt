package com.educaflow.tramites.marco

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State

/** Una manera de salir de un estado: con qué botón, en qué casos, qué documentos quedan completos por el camino y a dónde se llega (null si se borra). */
internal class Paso<T : ExpedienteResoluble>(val desde: Estado<T>, val boton: Boton<T>, val casos: List<Condicion<T>>, val completados: List<Documento<T>>, val ultimo: Destino<T>, val hasta: State?, val sabido: Sabido) {
    val enQueCasos = casos.map { it.enFrase }.distinct()

    /** Para los mensajes: «el botón RESOLVER de RESOLUCION/PENDIENTE (tipoResolucion es ACEPTAR)». */
    val dondeEs = "el botón ${boton.evento} de ${desde.nombre}${enQueCasos.entreParentesis()}"
}

internal fun List<String>.entreParentesis() = if (isEmpty()) "" else joinToString(", ", " (", ")")

/** Algo sin lo que un destino fallaría al cumplirse: el campo del que depende y para qué hace falta. Con [siSeVe] no fallaría: solo saldría en blanco en un párrafo que se ve entonces. */
internal class HaceFalta(val campo: String, val para: String, val siSeVe: Condicion<*>? = null)

/** Un botón pulsado sobre el papel: todos los sitios en los que puede acabar, sin ejecutar nada. Los caminos por los que no se puede ir, porque se contradicen, no están. */
internal class Pulsacion<T : ExpedienteResoluble>(private val guion: Guion<T>, private val estado: Estado<T>, private val boton: Boton<T>, private val loQueNoCambia: Set<String> = emptySet(), private val alHacerFalta: (HaceFalta, Paso<T>) -> Unit = { _, _ -> }) {

    /** Si el botón calcula algo, de lo que se sabía solo vale [loQueNoCambia]. Partiendo de lo [sabido] al llegar al estado. */
    fun pasos(sabido: Sabido): List<Paso<T>> = llegadas(boton.destino, alPulsar(sabido))

    /** Lo que se pide o se calcula al pulsar puede cambiar lo que se sabía. */
    private fun alPulsar(sabido: Sabido): Hasta? {
        val alEmpezar = Hasta(sabido).si(boton.soloSi)?.sabido ?: return null
        val sigueSiendoVerdad = if (boton.calculaAlgo) alEmpezar.filterKeys { it in loQueNoCambia } else alEmpezar - boton.preguntas.map { it.nombre }.toSet()
        return Hasta(sigueSiendoVerdad + boton.preguntas.rellenas())
    }

    /** Lo que ha pasado desde que se pulsó el botón. */
    private inner class Hasta(val sabido: Sabido, val casos: List<Condicion<T>> = emptyList(), val completados: List<Documento<T>> = emptyList()) {

        /** Null si por aquí ya no se puede cumplir. Lo que se cumple siempre no es un caso. */
        fun si(condicion: Condicion<T>): Hasta? = condicion.partes.fold(this as Hasta?) { aqui, parte -> aqui?.siSolo(parte) }

        private fun siSolo(condicion: Condicion<T>): Hasta? {
            val posibles = sabido.posibles(condicion)
            val quedan = posibles intersect condicion.admite
            return if (quedan.isEmpty()) null else if (quedan == posibles) this else Hasta(sabido + (condicion.sobre to quedan), casos + condicion, completados)
        }

        fun completo(documento: Documento<T>) = Hasta(sabido, casos, completados + documento)

        fun llega(destino: Destino<T>, hasta: State?) = Paso(estado, boton, casos, completados, destino, hasta, sabido)

        fun haceFalta(campo: String, para: String, destino: Destino<T>, siSeVe: Condicion<T>? = null) = alHacerFalta(HaceFalta(campo, para, siSeVe), llega(destino, null))
    }

    /****************************************************************************/
    /********************************* Destinos *********************************/
    /****************************************************************************/

    private fun llegadas(destino: Destino<T>, aqui: Hasta?): List<Paso<T>> = if (aqui == null) emptyList() else when (destino) {
        is Destino.VaA -> avisado(destino, destino.aviso, aqui, destino.estado)
        is Destino.Devuelve -> devuelto(destino, aqui)
        is Destino.CierraSinDocumento -> avisado(destino, destino.aviso, aqui, destino.estado)
        is Destino.Borra, is Destino.NoPuedeSer -> listOf(aqui.llega(destino, null))
        is Destino.AlOrigen -> origenes(destino.documento).map { aqui.llega(destino, it) }
        is Destino.Segun -> segun(destino, aqui)
        is Destino.Si -> llegadas(destino.entonces, aqui.si(destino.condicion)) + llegadas(destino.siNo, aqui.si(destino.condicion.alReves()))
        is Destino.Emite -> emitido(destino, aqui)
        is Destino.Firmado -> firmas(destino.documento, destino.documento.firmas.dropWhile { it !== destino.firma }.drop(1), aqui, destino, yaTieneAlguna = true)
    }

    private fun avisado(destino: Destino<T>, aviso: Aviso?, aqui: Hasta, estado: State): List<Paso<T>> {
        aviso?.motivo?.let { aqui.haceFalta(it, "es el motivo que lleva el aviso «${aviso.asunto}»", destino) }
        return listOf(aqui.llega(destino, estado))
    }

    private fun devuelto(destino: Destino.Devuelve<T>, aqui: Hasta): List<Paso<T>> {
        aqui.haceFalta(destino.porque.nombreDelCampo(), "explica por qué se devuelve", destino)
        return listOf(aqui.llega(destino, destino.estado))
    }

    private fun segun(destino: Destino.Segun<T>, aqui: Hasta): List<Paso<T>> {
        aqui.haceFalta(destino.nombreCampo, "es de lo que depende a dónde se va", destino)
        return destino.ramas.flatMap { (valor, rama) -> llegadas(rama, aqui.si(destino.vale(valor))) }
    }

    private fun origenes(documento: Documento<T>) = documento.alRechazar?.let { listOf(it) } ?: guion.emisores(documento).map { it.state }

    /****************************************************************************/
    /******************************** Documentos ********************************/
    /****************************************************************************/

    private fun emitido(destino: Destino.Emite<T>, aqui: Hasta): List<Paso<T>> {
        val documento = destino.documento
        documento.ficheroQueNecesita?.let { aqui.haceFalta(it.nombreDelCampo(), "es el fichero de ${documento.comoSeLlama}".replace("de el ", "del "), destino) }
        documento.loQueImprime.forEach { dato -> aqui.si(dato.siSeVe)?.haceFalta(dato.campo, "lo imprime ${documento.comoSeLlama}", destino, dato.siSeVe) }
        if (guion.seAdjuntaAntesDeEmitirlo(documento) == false) {
            return firmas(documento, documento.firmas, aqui, destino, yaTieneAlguna = false)
        }
        val enPapel = aqui.si(guion.sePresentoEnPapel)?.let { completo(documento, it, destino) }.orEmpty()
        return firmas(documento, documento.firmas, aqui.si(guion.sePresentoEnPapel.alReves()), destino, yaTieneAlguna = false) + enPapel
    }

    private fun firmas(documento: Documento<T>, quedan: List<Firma<T>>, aqui: Hasta?, destino: Destino<T>, yaTieneAlguna: Boolean): List<Paso<T>> {
        if (aqui == null) {
            return emptyList()
        }
        val firma = quedan.firstOrNull() ?: return sinMasFirmas(documento, aqui, destino, yaTieneAlguna)
        val laFirma = aqui.si(firma.soloSi)
        val siLaFirma = if (firma.espera == null) firmas(documento, quedan.drop(1), laFirma, destino, yaTieneAlguna = true) else listOfNotNull(laFirma?.let { espera(documento, firma, it, destino) })
        return siLaFirma + firmas(documento, quedan.drop(1), aqui.si(firma.soloSi.alReves()), destino, yaTieneAlguna)
    }

    private fun espera(documento: Documento<T>, firma: Firma<T>, aqui: Hasta, destino: Destino<T>): Paso<T> {
        (firma as? Firma.EnBandeja)?.persona?.let { aqui.haceFalta(it.nombreCampo, "tiene que firmar ${documento.comoSeLlama}", destino) }
        return aqui.llega(destino, firma.espera)
    }

    private fun sinMasFirmas(documento: Documento<T>, aqui: Hasta, destino: Destino<T>, yaTieneAlguna: Boolean) =
        if (yaTieneAlguna || documento.sinFirma != null) completo(documento, aqui, destino) else listOf(aqui.llega(Destino.NoPuedeSer(), null))

    /** Un documento que se emite a sí mismo no acabaría nunca: se corta aquí y lo dice el repaso. */
    private fun completo(documento: Documento<T>, aqui: Hasta, destino: Destino<T>): List<Paso<T>> {
        if (documento in aqui.completados) {
            return listOf(aqui.completo(documento).llega(destino, null))
        }
        return documento.alCompletarse?.let { llegadas(it, aqui.completo(documento)) }.orEmpty()
    }
}

/** Un enumerado obligatorio no puede estar vacío. */
internal fun <T : ExpedienteResoluble> List<Pregunta<T>>.rellenas(): Sabido {
    val obligatorios = filter { it.hayQueRellenarloSiempre() && it.campo.tipoJava().isEnum }
    return obligatorios.associate { it.nombre to it.campo.tipoJava().enumConstants.toSet() }
}

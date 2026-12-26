package com.educaflow.tramites.marco.guion

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.siempre
import kotlin.reflect.KFunction

/** Lo que pasa en un estado: a quién le toca y qué botones tiene. */
internal class EstadoDelGuion<T : ExpedienteResoluble>(guion: Guion<T>, val state: State, val turno: Quien<T>?, val textos: TextosDelEstado<T>, puedeQuedarseAbiertoPorque: String? = null) {

    val puedeQuedarseAbiertoPorque = puedeQuedarseAbiertoPorque ?: guion.porqueLaDevueltaPuedeQuedarseAbierta.takeIf { state in guion.estadosSinPresentar }

    val botones = mutableListOf<Boton<T>>()

    val nombre = "${state.phase.code}/${state.code}"

    /** Lo que se exige además a los botones que se escriban a partir de ahora. */
    var siempreQue: Condicion<T> = siempre

    fun botonDelEvento(evento: String) = checkNotNull(botones.find { it.evento == evento }) { "El guion no dice qué hace $evento en $nombre" }

    fun documentoQueSeFirma(): Documento<T>? = botones.firstNotNullOfOrNull { (it.destino as? Destino.FirmaRecibida)?.documento }

    fun botonesQueLoEmiten(documento: Documento<T>) = botones.filter { boton -> boton.destino.destinosPosibles().any { it is Destino.Emite && it.documento === documento } }

    fun quienes(): List<Quien<T>> = (listOfNotNull(turno) + botones.mapNotNull { it.loPulsa }).distinct()

    /** Los del sistema los dispara el servidor. */
    fun botonesQuePulsaAlguien() = botones.filter { it.loDisparaElSistema == false }

    /** Si actúan personas con perfiles distintos, el XML no lleva `profile` y lo que puede hacer cada una lo dice su [Quien]. */
    fun perfilDelXml() = quienes().map { it.perfil }.distinct().singleOrNull()

    /** Los internos, y lo que el centro todavía no ha firmado: puede cambiar y el interesado no tiene por qué verlo. */
    fun soloLoVeElCentro(documento: Documento<T>) = documento.clase == ClaseDeDocumento.INTERNO || (documento.clase != ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA && documento === documentoQueSeFirma())
}

/** Lo que se lee en la pantalla de un estado, además de los botones. */
internal class TextosDelEstado<T : ExpedienteResoluble>(val ayuda: String? = null, val losDemasLeen: String? = null, val aLaVista: Documento<T>? = null, val muestra: List<KFunction<*>> = emptyList(), val ayudaEnPapel: String? = ayuda)

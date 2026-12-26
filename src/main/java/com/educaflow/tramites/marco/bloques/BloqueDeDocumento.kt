package com.educaflow.tramites.marco.bloques

import com.axelor.meta.db.MetaFile
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.siempre
import kotlin.reflect.KFunction1

/** Lo que se escribe dentro de un documento: quién lo firma, qué lleva con él y qué pasa cuando está completo. */
@Bloque
class BloqueDeDocumento<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, internal val documento: Documento<T>) {

    /** Lo firma quien tiene el [cargo], en su bandeja de firmas; mientras, el expediente espera en [estadoDeEspera]. Si no se cumple [soloSi], esta firma no hace falta y se pasa a la siguiente; alguna tiene que quedar. */
    fun firmaEnBandeja(cargo: CargoCodigo, recuadroDeFirma: String, estadoDeEspera: State, soloSi: Condicion<T> = siempre) {
        documento.firmas += Firma.EnBandeja(cargo, null, recuadroDeFirma, estadoDeEspera, soloSi)
    }

    /** Lo mismo, cuando el firmante es la persona que alguien eligió. */
    fun firmaEnBandeja(persona: PersonaElegida<T>, recuadroDeFirma: String, estadoDeEspera: State, soloSi: Condicion<T> = siempre) {
        documento.firmas += Firma.EnBandeja(null, persona, recuadroDeFirma, estadoDeEspera, soloSi)
    }

    /** Lo firma quien ha pulsado el botón que emite el documento, en la pantalla siguiente ([estadoDeEspera]), pulsando [evento]; «Atrás» lo devuelve a donde estaba. En papel, en vez de firmar se adjunta el escaneado. */
    fun firmaQuienPulsaElBoton(recuadroDeFirma: String, estadoDeEspera: State, evento: String = "PRESENTAR") {
        documento.firmas += Firma.EnPantalla(recuadroDeFirma, estadoDeEspera, evento)
    }

    /** Se firma en el acto con el certificado que el centro guarda del [cargo], lo pulse quien lo pulse. [soloSi], como en [firmaEnBandeja]. */
    fun firmaConCertificado(cargo: CargoCodigo, recuadroDeFirma: String, soloSi: Condicion<T> = siempre) {
        documento.firmas += Firma.ConCertificado(cargo, recuadroDeFirma, soloSi)
    }

    /** Un documento sin ninguna firma es raro: hay que decir por qué. */
    fun noLoFirmaNadie(porque: String) {
        documento.porqueNoLoFirmaNadie = porque
    }

    /** Para lo que se registra de salida o llega de fuera pero no va dirigido al interesado. */
    fun noSeLeMandaAlInteresado(porque: String) {
        documento.porqueNoSeLeMandaAlInteresado = porque
    }

    /** Ficheros aparte, que se registran con el documento. Lo que adjunta el interesado se escribe dos veces: en `pide`, para que lo suba, y aquí o en [alFinalDelPdf]; si falta aquí, la comprobación lo dice. */
    fun conAnexos(vararg ficheros: KFunction1<T, MetaFile?>) {
        documento.anexos = ficheros.toList()
    }

    /** El fichero va dentro del propio PDF, después de lo escrito, y se firma con él; en papel se registra como un anexo más. Como en [conAnexos], hay que pedirlo además en `pide`. */
    fun alFinalDelPdf(fichero: KFunction1<T, MetaFile?>) {
        documento.alFinalDelPdf = fichero
    }

    /** A dónde vuelve el expediente si el documento no se firma: porque un firmante se niega en su bandeja, o con «Atrás» o «Seguir sin esperar» en la firma en pantalla. Sin esto, a donde se emitió; solo hace falta si lo emite otro documento. */
    fun siLoRechazanVuelveA(estado: State) {
        documento.siLoRechazanVuelveA = estado
    }

    /** A dónde va el expediente cuando el documento está firmado, registrado y avisado. */
    fun alCompletarse(destino: BloqueDeDestino<T>.() -> Destino<T>) {
        documento.despues = { guion.marcaUsado(BloqueDeDestino(guion, "alCompletarse de ${documento.comoSeLlama}").destino()) }
    }
}

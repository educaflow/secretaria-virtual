package com.educaflow.tramites.marco.ejecucion.internal

import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.metafile.MetaFileHelper
import com.educaflow.base.infrastructure.pdf.DocumentoPdf
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import java.time.LocalDateTime
import kotlin.reflect.KFunction1

/** Lo que hace la palabra `emite`: dibuja un documento, lo pasa por sus firmas y lo registra. No cambia el expediente de estado: contesta a dónde tiene que ir. */
internal class EmisionDeDocumentos<T : ExpedienteResoluble>(private val guion: Guion<T>, private val expediente: T, private val eventContext: EventContext, private val oficina: FirmasRegistroYAvisos) {

    fun emiteYDiceAdondeVa(documento: Documento<T>): Destino<T> {
        val firmas = firmasDe(documento)
        firmas.filterIsInstance<Firma.EnBandeja<T>>().forEach { oficina.quienTieneQueFirmar(it, expediente) } // Si falta alguno, que se sepa antes de que firme el primero.
        val escaneado = escaneadoDe(documento)
        val papel = dibuja(documento)
        if (escaneado == null) {
            documento.descarta(expediente)
            return pasaALaSiguienteFirma(papel, documento, firmas)
        }
        guardaElBorrador(papel, documento)
        return completa(PdfEnCurso(escaneado), documento, escaneado.createdOn)
    }

    private fun dibuja(documento: Documento<T>): PdfEnCurso = when {
        documento.clase == ClaseDeDocumento.DE_OTRO_ORGANISMO -> PdfEnCurso(elFichero(documento.campo, documento))
        documento.ficheroSubido != null -> PdfEnCurso(pdfDe(elFichero(documento.ficheroSubido!!, documento)))
        else -> PdfEnCurso(conLoDeDetras(ExpedienteDocumentoPdfUtil.getDocumentoPdf(expediente, checkNotNull(documento.plantilla)), documento))
    }

    private fun elFichero(campo: KFunction1<T, MetaFile?>, documento: Documento<T>) = campo(expediente) ?: noSePuedeSeguir(expediente, "falta el fichero de %s", documento.comoSeLlama)

    private fun conLoDeDetras(pdf: DocumentoPdf, documento: Documento<T>) = documento.alFinalDelPdf?.invoke(expediente)?.let { pdf.anyadirDocumentoPdf(pdfDe(it)) } ?: pdf

    private fun pdfDe(fichero: MetaFile) = MetaFileHelper.getDocumentoPdfFromImagenOrPdf(fichero)

    private fun firmasDe(documento: Documento<T>): List<Firma<T>> {
        val firmas = documento.firmasQueHacenFalta(expediente)
        return if (firmas.isNotEmpty() || documento.porqueNoLoFirmaNadie != null) firmas else noSePuedeSeguir(expediente, "no le toca a nadie firmar %s", documento.comoSeLlama)
    }

    /** Solo el de la solicitud en papel: de los demás, lo que hubiera es de la vez anterior. */
    private fun escaneadoDe(documento: Documento<T>) = if (guion.loFirmaAMano(documento, expediente) && guion.seAdjuntaAntesDeEmitirlo(documento)) documento.campos.lee(expediente, documento.campos.firmado) else null

    /** A la primera de las que [quedan] le llega el papel: lo firma y sigue con las demás, o lo deja esperando a que lo firmen. */
    private fun pasaALaSiguienteFirma(papel: PdfEnCurso, documento: Documento<T>, quedan: List<Firma<T>>): Destino<T> {
        if (quedan.isEmpty()) {
            return completa(papel, documento, if (documento.porqueNoLoFirmaNadie == null) fechaDeLaFirma(papel, documento) else null)
        }
        return when (val firma = quedan.first()) {
            is Firma.EnBandeja -> esperaLaBandeja(papel, documento, firma)
            is Firma.EnPantalla -> esperaEnPantalla(papel, documento, firma)
            is Firma.ConCertificado -> pasaALaSiguienteFirma(firmadoConCertificado(papel, firma), documento, quedan.drop(1))
        }
    }

    private fun firmadoConCertificado(papel: PdfEnCurso, firma: Firma.ConCertificado<T>) = PdfEnCurso(oficina.firmaConElCertificadoDelCentro(papel.pdf, firma.cargo, firma.recuadroDeFirma, expediente))

    private fun esperaLaBandeja(papel: PdfEnCurso, documento: Documento<T>, firma: Firma.EnBandeja<T>): Destino<T> {
        guardaElBorrador(papel, documento)
        oficina.poneAFirmar(papel.fichero, documento, firma, claseQueRecibeLaFirma(checkNotNull(firma.estadoDeEspera)), expediente)
        return Destino.VaA(firma.estadoDeEspera, null)
    }

    /** La clase que recibe la firma es la de la fase que la espera: su nombre queda guardado en la tarea de firma. */
    private fun claseQueRecibeLaFirma(estado: State): Class<out TareaFirmaNotifier> = Class.forName("${guion.states.javaClass.packageName}.${estado.phase.code.lowercase()}.PhaseEventManagerImpl").asSubclass(TareaFirmaNotifier::class.java)

    private fun esperaEnPantalla(papel: PdfEnCurso, documento: Documento<T>, firma: Firma.EnPantalla<T>): Destino<T> {
        guardaElBorrador(papel, documento)
        return Destino.VaA(checkNotNull(firma.estadoDeEspera), null)
    }

    fun recogeLaFirmaYDiceAdondeVa(documento: Documento<T>, firma: Firma<T>): Destino<T> {
        val quedan = documento.firmas.dropWhile { it !== firma }.drop(1).filter { it.soloSi.seCumple(expediente) }
        if (guion.loFirmaAMano(documento, expediente)) {
            val escaneado = firmado(documento)
            return completa(PdfEnCurso(escaneado), documento, escaneado.createdOn)
        }
        val papel = PdfEnCurso(loQueHaFirmado(documento, firma))
        documento.campos.escribe(expediente, documento.campos.firmado, null)
        return pasaALaSiguienteFirma(papel, documento, quedan)
    }

    /** Lo que llega de la bandeja es de la tarea de firma, no del expediente: se queda una copia. En pantalla, o lo firma ahora el servidor o ya ha llegado firmado con AutoFirma. */
    private fun loQueHaFirmado(documento: Documento<T>, firma: Firma<T>) = when (firma) {
        is Firma.EnPantalla -> oficina.firmaEnElServidor(borrador(documento), firma.recuadroDeFirma, expediente) ?: firmado(documento)
        else -> oficina.copia(firmado(documento))
    }

    private fun borrador(documento: Documento<T>) = checkNotNull(documento.campos.lee(expediente, documento.campos.borrador)) { "No está ${documento.comoSeLlama} que hay que firmar en el expediente ${expediente.numeroExpediente}" }

    private fun firmado(documento: Documento<T>) = checkNotNull(documento.campos.lee(expediente, documento.campos.firmado)) { "No ha llegado firmado ${documento.comoSeLlama} del expediente ${expediente.numeroExpediente}" }

    /** Falla si el PDF no lleva ninguna firma: es lo último que se mira antes de registrarlo. */
    private fun fechaDeLaFirma(papel: PdfEnCurso, documento: Documento<T>): LocalDateTime = checkNotNull(oficina.fechaUltimaFirma(papel.pdf)) { "No se puede dar por completo ${documento.comoSeLlama} del expediente ${expediente.numeroExpediente}: no lleva ninguna firma" }

    private fun guardaElBorrador(papel: PdfEnCurso, documento: Documento<T>) = documento.campos.escribe(expediente, documento.campos.borrador, papel.fichero, LocalDateTime.now(Convert.defaultZoneId))

    /** Firmado: se guarda, se registra, se avisa y se va a donde diga `alCompletarse`, siempre en ese orden. */
    private fun completa(papel: PdfEnCurso, documento: Documento<T>, firmadoEl: LocalDateTime?): Destino<T> {
        guardaElCompleto(papel, documento, firmadoEl)
        oficina.registra(papel.fichero, documento, guion.loFirmaAMano(documento, expediente), expediente, eventContext)
        return checkNotNull(documento.alCompletarse)
    }

    private fun guardaElCompleto(papel: PdfEnCurso, documento: Documento<T>, firmadoEl: LocalDateTime?) {
        if (documento.porqueNoLoFirmaNadie != null) {
            return guardaElBorrador(papel, documento)
        }
        documento.campos.escribe(expediente, documento.campos.firmado, papel.fichero, firmadoEl)
        if (documento.clase != ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA) {
            documento.campos.escribe(expediente, documento.campos.borrador, null) // De lo que hace el centro solo vale lo firmado.
        }
    }
}

/** Lo que presentó el interesado sigue registrado aunque lo rehaga. */
internal fun <T : ExpedienteResoluble> Documento<T>.descarta(expediente: T) = campos.vacia(expediente, if (clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA) campos.todos - campos.registrado else campos.todos)

/** El PDF mientras pasa de mano en mano. Solo se guarda como fichero cuando alguien lo necesita, para no dejar ficheros huérfanos. */
internal class PdfEnCurso private constructor(pdf: Lazy<DocumentoPdf>, fichero: Lazy<MetaFile>) {

    val pdf by pdf
    val fichero by fichero

    constructor(pdf: DocumentoPdf) : this(lazyOf(pdf), lazy { MetaFileHelper.createMetaFile(pdf) })

    constructor(fichero: MetaFile) : this(lazy { MetaFileHelper.getDocumentoPdf(fichero) }, lazyOf(fichero))
}

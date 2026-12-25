package com.educaflow.tramites.marco

import com.axelor.db.mapper.Mapper
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.metafile.MetaFileHelper
import com.educaflow.base.infrastructure.pdf.DocumentoPdf
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import java.time.LocalDateTime
import kotlin.reflect.KFunction
import kotlin.reflect.KFunction1
import kotlin.reflect.jvm.kotlinFunction

/** De quién es el papel, que es lo que decide su registro y su aviso. */
internal enum class Clase(val enFrase: String) {
    /** Lo presenta alguien de fuera: registro de entrada y resguardo. */
    ENTRADA("se registra de entrada y se manda el resguardo"),

    /** Lo emite el centro: registro de salida y copia al interesado. */
    SALIDA("se registra de salida y se notifica"),

    /** Lo ha escrito y firmado otro organismo. No se registra: un asiento de salida diría que es del centro, y uno de entrada, que lo ha presentado el interesado. */
    RECIBIDO("no se registra porque no es del centro, y se le avisa al interesado de que puede verlo"),

    /** No sale de la oficina: no se registra. */
    INTERNO("no se registra"),
}

internal sealed class Firma<T : ExpedienteResoluble>(val hueco: String, val espera: State?, val soloSi: Condicion<T>, val enFrase: String) {

    /** Quien tiene que ir a su bandeja a firmarlo. */
    open val quienFirma: String? = null

    /** Le llega el papel: lo firma y sigue con las que quedan, o lo deja esperando a que lo firmen. */
    abstract fun recibe(papel: Papel, documento: Documento<T>, quedan: List<Firma<T>>, actuacion: Actuacion<T>)

    /** En la bandeja de firmas de otra persona, cuando ella quiera. */
    class EnBandeja<T : ExpedienteResoluble>(val cargo: CargoCodigo?, val persona: PersonaElegida<T>?, hueco: String, espera: State, soloSi: Condicion<T>) :
        Firma<T>(hueco, espera, soloSi, "${cargo?.let { "el cargo $it" } ?: persona!!.enFrase} en su bandeja de firmas") {

        override val quienFirma = cargo?.enFrase ?: persona!!.enFrase

        override fun recibe(papel: Papel, documento: Documento<T>, quedan: List<Firma<T>>, actuacion: Actuacion<T>) = actuacion.esperaLaBandeja(papel, documento, this)
    }

    /** El mismo que ha pulsado el botón que emite el documento, con su certificado y en la pantalla siguiente. */
    class DeQuienLoEmite<T : ExpedienteResoluble>(hueco: String, espera: State, val evento: String) : Firma<T>(hueco, espera, siempre, "quien lo emite, en pantalla") {
        override fun recibe(papel: Papel, documento: Documento<T>, quedan: List<Firma<T>>, actuacion: Actuacion<T>) = actuacion.esperaEnPantalla(papel, documento, this)
    }

    /** En el acto, con el certificado que el centro guarda del cargo. */
    class ConCertificado<T : ExpedienteResoluble>(val cargo: CargoCodigo, hueco: String, soloSi: Condicion<T>) : Firma<T>(hueco, null, soloSi, "el certificado del centro del cargo $cargo") {
        override fun recibe(papel: Papel, documento: Documento<T>, quedan: List<Firma<T>>, actuacion: Actuacion<T>) = actuacion.reparte(actuacion.firmadoConCertificado(papel, this), documento, quedan)
    }
}

/** Un documento del trámite, con todo su recorrido: de dónde sale, quién lo firma y qué pasa cuando está completo. El registro y el aviso no se escriben: los da su clase. */
@Lenguaje
class Documento<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, internal val clase: Clase, private val campo: KFunction1<T, MetaFile?>, internal val comoSeLlama: String, internal val plantilla: String?) {

    internal val campos = CamposDelDocumento<T>(guion.modelo, campo.nombreDelCampo())
    internal val firmas = mutableListOf<Firma<T>>()
    internal var sinFirma: String? = null
    internal var sinAviso: String? = null
    internal var anexos: List<KFunction1<T, MetaFile?>> = emptyList()
    internal var detras: KFunction1<T, MetaFile?>? = null
    internal var fichero: KFunction1<T, MetaFile?>? = null
    internal var alRechazar: State? = null
    private var despues: (Salidas<T>.() -> Destino<T>)? = null

    /** Perezoso para que un documento pueda emitir otro que está escrito más abajo. */
    internal val alCompletarse: Destino<T>? by lazy { despues?.let { guion.usa(Salidas(guion, "alCompletarse de $comoSeLlama").it()) } }

    internal val loQueImprime by lazy { plantilla?.let { loQueImprime(guion.modelo, it) }.orEmpty() }

    /** Lo firma quien tiene el [cargo], en su bandeja de firmas; mientras, el expediente espera en [espera]. */
    fun firmaEnBandeja(cargo: CargoCodigo, hueco: String, espera: State, soloSi: Condicion<T> = siempre) {
        firmas += Firma.EnBandeja(cargo, null, hueco, espera, soloSi)
    }

    /** Lo mismo, cuando el firmante es la persona que alguien eligió. */
    fun firmaEnBandeja(persona: PersonaElegida<T>, hueco: String, espera: State, soloSi: Condicion<T> = siempre) {
        firmas += Firma.EnBandeja(null, persona, hueco, espera, soloSi)
    }

    /** Lo firma él mismo en la pantalla siguiente ([espera]), pulsando [evento]; «Atrás» lo devuelve a donde estaba. En papel, en vez de firmar se adjunta el escaneado. */
    fun firmaQuienLoEmite(hueco: String, espera: State, evento: String = "PRESENTAR") {
        firmas += Firma.DeQuienLoEmite(hueco, espera, evento)
    }

    /** Se firma en el acto con el certificado que el centro guarda del [cargo], lo pulse quien lo pulse. */
    fun firmaConCertificado(cargo: CargoCodigo, hueco: String, soloSi: Condicion<T> = siempre) {
        firmas += Firma.ConCertificado(cargo, hueco, soloSi)
    }

    /** Un documento sin ninguna firma es raro: hay que decir por qué. */
    fun noLoFirmaNadie(porque: String) {
        sinFirma = porque
    }

    /** Para lo que se registra de salida o llega de fuera pero no va dirigido al interesado. */
    fun noSeLeManda(porque: String) {
        sinAviso = porque
    }

    fun conAnexos(vararg ficheros: KFunction1<T, MetaFile?>) {
        anexos = ficheros.toList()
    }

    /** El fichero va dentro del propio PDF, a continuación, y se firma con él. */
    fun conDetras(fichero: KFunction1<T, MetaFile?>) {
        detras = fichero
    }

    /** Si un firmante se niega en su bandeja, el expediente vuelve a donde se emitió. Solo hace falta decir otra cosa si lo emite otro documento. */
    fun siLoRechazanVuelveA(estado: State) {
        alRechazar = estado
    }

    /** A dónde va el expediente cuando el documento está firmado, registrado y avisado. */
    fun alCompletarse(destino: Salidas<T>.() -> Destino<T>) {
        despues = destino
    }

    /** Lo que presentó el interesado sigue registrado aunque lo rehaga. */
    internal fun descarta(expediente: T) = campos.vacia(expediente, if (clase == Clase.ENTRADA) campos.todos - campos.registrado else campos.todos)

    /** Hay un borrador, y alguien tiene que firmarlo todavía. */
    internal fun esperaFirma(expediente: T) = firmas.isNotEmpty() && campos.sinFirmar(expediente)

    /** Lo que va detrás del PDF no está en un escaneado: con [loFirmoAMano] es un anexo más. */
    internal fun losAnexosDe(expediente: T, loFirmoAMano: Boolean): List<MetaFile> {
        val todos = if (loFirmoAMano) anexos + listOfNotNull(detras) else anexos
        return todos.distinctBy { it.nombreDelCampo() }.mapNotNull { it(expediente) }
    }

    internal fun seLeMandaAlInteresado() = (clase == Clase.SALIDA || clase == Clase.RECIBIDO) && sinAviso == null

    internal fun seFirmaEnPantalla() = firmas.any { it is Firma.DeQuienLoEmite }

    internal fun lasQueTocan(expediente: T) = firmas.filter { it.soloSi.seCumple(expediente) }

    internal fun dibuja(expediente: T): Papel = when {
        clase == Clase.RECIBIDO -> Papel(elFichero(campo, expediente))
        fichero != null -> Papel(pdfDe(elFichero(fichero!!, expediente)))
        else -> Papel(conLoDeDetras(ExpedienteDocumentoPdfUtil.getDocumentoPdf(expediente, checkNotNull(plantilla)), expediente))
    }

    /** El campo sin el que no se puede ni empezar a emitir: el del fichero que ha subido alguien. */
    internal val ficheroQueNecesita: KFunction1<T, MetaFile?>? get() = if (clase == Clase.RECIBIDO) campo else fichero

    private fun elFichero(campo: KFunction1<T, MetaFile?>, expediente: T) = campo(expediente) ?: noSePuedeSeguir(expediente, "falta el fichero de %s", comoSeLlama)

    private fun conLoDeDetras(pdf: DocumentoPdf, expediente: T) = detras?.invoke(expediente)?.let { pdf.anyadirDocumentoPdf(pdfDe(it)) } ?: pdf

    private fun pdfDe(fichero: MetaFile) = MetaFileHelper.getDocumentoPdfFromImagenOrPdf(fichero)
}

/** El PDF mientras pasa de mano en mano. Solo se guarda como fichero cuando alguien lo necesita, para no dejar ficheros huérfanos. */
internal class Papel private constructor(pdf: Lazy<DocumentoPdf>, fichero: Lazy<MetaFile>) {

    val pdf by pdf
    val fichero by fichero

    constructor(pdf: DocumentoPdf) : this(lazyOf(pdf), lazy { MetaFileHelper.createMetaFile(pdf) })

    constructor(fichero: MetaFile) : this(lazy { MetaFileHelper.getDocumentoPdf(fichero) }, lazyOf(fichero))
}

/** Los tres campos de un documento en la entidad y sus fechas: `pdfInforme`, `pdfInformeFirmado` y `pdfInformeRegistrado`. Las fechas son optativas. */
internal class CamposDelDocumento<T : ExpedienteResoluble>(private val modelo: Class<T>, val borrador: String) {

    // Los de ExpedienteResoluble son anteriores a la convención.
    val firmado = if (borrador in setOf("pdfSolicitud", "pdfResolucion")) "${borrador}Firmada" else "${borrador}Firmado"

    val registrado = mapOf("pdfSolicitud" to "pdfJustificanteRegistroEntrada", "pdfResolucion" to "pdfResolucionFirmadaRegistroSalida")[borrador] ?: "${borrador}Registrado"

    val todos = listOf(borrador, firmado, registrado)

    fun lee(expediente: T, campo: String) = mapper().get(expediente, campo) as MetaFile?

    fun sinFirmar(expediente: T) = lee(expediente, borrador) != null && lee(expediente, firmado) == null

    fun escribe(expediente: T, campo: String, fichero: MetaFile?, fecha: LocalDateTime? = null) {
        mapper().set(expediente, campo, fichero)
        if (existe(fechaDe(campo))) {
            mapper().set(expediente, fechaDe(campo), fecha)
        }
    }

    fun vacia(expediente: T, campos: List<String> = todos) = campos.filter(::existe).forEach { escribe(expediente, it, null) }

    fun existe(campo: String) = mapper().getProperty(campo) != null

    fun fechaDe(campo: String) = "fechaHora" + campo.replaceFirstChar(Char::uppercase)

    fun getter(campo: String): KFunction<*> = checkNotNull(modelo.getMethod("get" + campo.replaceFirstChar(Char::uppercase)).kotlinFunction)

    private fun mapper() = Mapper.of(modelo)
}

package com.educaflow.tramites.marco.guion

import com.axelor.db.mapper.Mapper
import com.axelor.meta.db.MetaFile
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import java.time.LocalDateTime
import kotlin.reflect.KFunction
import kotlin.reflect.KFunction1
import kotlin.reflect.jvm.kotlinFunction

/** De quién es el papel, que es lo que decide su registro y su aviso. */
internal enum class ClaseDeDocumento(val enFrase: String) {
    /** Lo presenta alguien de fuera: registro de entrada y resguardo. */
    CON_REGISTRO_DE_ENTRADA("se registra de entrada y se manda el resguardo"),

    /** Lo emite el centro: registro de salida y copia al interesado. */
    CON_REGISTRO_DE_SALIDA("se registra de salida y se notifica"),

    /** Lo ha escrito y firmado otro organismo. No se registra: un asiento de salida diría que es del centro, y uno de entrada, que lo ha presentado el interesado. */
    DE_OTRO_ORGANISMO("no se registra porque no es del centro, y se le avisa al interesado de que puede verlo"),

    /** No sale de la oficina: no se registra. */
    INTERNO("no se registra"),
}

/** Un documento del trámite, con todo su recorrido: de dónde sale, quién lo firma y qué pasa cuando está completo. El registro y el aviso no se escriben: los da su clase. */
class Documento<T : ExpedienteResoluble> internal constructor(private val modelo: Class<T>, internal val clase: ClaseDeDocumento, internal val campo: KFunction1<T, MetaFile?>, internal val comoSeLlama: String, internal val plantilla: String?) {

    internal val campos = CamposDelDocumento<T>(modelo, campo.nombreDelCampo())
    internal val firmas = mutableListOf<Firma<T>>()
    internal var porqueNoLoFirmaNadie: String? = null
    internal var porqueNoSeLeMandaAlInteresado: String? = null
    internal var anexos: List<KFunction1<T, MetaFile?>> = emptyList()
    internal var alFinalDelPdf: KFunction1<T, MetaFile?>? = null
    internal var ficheroSubido: KFunction1<T, MetaFile?>? = null
    internal var siLoRechazanVuelveA: State? = null
    internal var despues: (() -> Destino<T>)? = null

    /** Perezoso para que un documento pueda emitir otro que está escrito más abajo. */
    internal val alCompletarse: Destino<T>? by lazy { despues?.invoke() }

    internal val camposQueImprime: List<CampoImpreso<T>> by lazy { plantilla?.let { camposQueImprime(modelo, it) }.orEmpty() }

    /** Hay un borrador, y alguien tiene que firmarlo todavía. */
    internal fun esperaFirma(expediente: T) = firmas.isNotEmpty() && campos.sinFirmar(expediente)

    internal fun seLeMandaAlInteresado() = (clase == ClaseDeDocumento.CON_REGISTRO_DE_SALIDA || clase == ClaseDeDocumento.DE_OTRO_ORGANISMO) && porqueNoSeLeMandaAlInteresado == null

    internal fun seFirmaEnPantalla() = firmas.any { it is Firma.EnPantalla }

    internal fun firmasQueHacenFalta(expediente: T) = firmas.filter { it.soloSi.seCumple(expediente) }

    /** El campo sin el que no se puede ni empezar a emitir: el del fichero que ha subido alguien. */
    internal val ficheroQueNecesita: KFunction1<T, MetaFile?>? get() = if (clase == ClaseDeDocumento.DE_OTRO_ORGANISMO) campo else ficheroSubido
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

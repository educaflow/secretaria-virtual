package com.educaflow.tramites.marco.guion

import com.axelor.db.mapper.Mapper
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.Quien

internal const val FIRMAR = "FIRMAR"
internal const val RECHAZAR_FIRMA = "RECHAZAR_FIRMA"
internal const val BACK = "BACK"
internal const val RETOMAR = "RETOMAR"

internal const val LE_TOCA = "leToca"
internal const val ES_DEL_CENTRO = "esDelCentro"

/** Un evento del motor atendido en un estado. Los que no tienen [loPulsa] los dispara el servidor al llegar una firma. */
internal class Boton<T : ExpedienteResoluble>(
    val evento: String,
    val loPulsa: Quien<T>?,
    val titulo: String,
    val confirma: String?,
    val soloSi: Condicion<T>,
    val camposPedidos: List<CampoPedido<T>>,
    val decisiones: List<String>,
    val calculos: List<CalculoDelBoton<T>>,
    val destino: Destino<T>,
    private val reglasDeFirma: List<FieldValidationRules> = emptyList(),
    val tituloDelPanel: String = titulo,
) {

    /** No lo pulsa nadie. */
    val loDisparaElSistema = loPulsa == null

    val linea = lineaDelTramite()

    /** Tiene un `prepara` escrito en el Tramite.kt, aparte de los del marco. */
    val calculaAlgo = calculos.any { it.esDelTramite }

    /** El campo de la pantalla que dice si quien la mira lo puede pulsar: `puedeResolver`. */
    val campoDePantalla = "puede${evento.enCamello()}"

    /** El título y la pregunta cuando lo pulsa en papel la oficina, si son otros. */
    var tituloEnPapel: String? = null
    var confirmaEnPapel: String? = null

    val documentoQueFirmaEnPantalla get() = (destino as? Destino.FirmaRecibida)?.takeIf { it.firma is Firma.EnPantalla }?.documento

    fun reglas(): List<FieldValidationRules> = camposPedidos.map { it.regla() } + reglasDeFirma

    /** Quien pulsó decidió una cosa y el PDF y el final tienen que ser de esa: un cálculo no la puede cambiar. */
    fun haceSusCalculos(expediente: T) {
        val decidido = decididoEn(expediente)
        calculos.filter { it.seHace.seCumple(expediente) }.forEach { it.calculo(expediente) }
        check(decididoEn(expediente) == decidido) { "Un prepara de $evento cambia lo que se ha decidido al pulsarlo: ${decidido.keys}" }
    }

    private fun decididoEn(expediente: T) = decisiones.associateWith { Mapper.of(expediente.javaClass).get(expediente, it) }

    fun personasQueElige() = camposPedidos.mapNotNull { it.persona }.distinct()

    /** El mismo campo se puede pedir en dos ramas: solo sobra si no se pide en ninguna. */
    fun vaciaLoQueNoSeHaPedido(expediente: T) {
        val sobran = camposPedidos.groupBy { it.nombre }.filterValues { veces -> veces.none { it.sePideSi.seCumple(expediente) } }.keys
        sobran.forEach { expediente.vacia(it) }
    }
}

/** Un `prepara` y cuándo se hace. */
internal class CalculoDelBoton<T : ExpedienteResoluble>(val seHace: Condicion<T>, val calculo: (T) -> Unit) {

    /** Lo ha escrito un Tramite.kt, no el marco. */
    val esDelTramite = calculo.javaClass.name.esDeUnTramite()
}

internal fun ExpedienteResoluble.vacia(campo: String) {
    Mapper.of(javaClass).set(this, campo, null)
}

/** De `PENDIENTE_FIRMA` a `PendienteFirma`, como lo busca el motor. */
internal fun String.enCamello() = split('_').joinToString("") { it.lowercase().replaceFirstChar(Char::uppercase) }

package com.educaflow.tramites.marco.comprobacion.alcompilar.internal

import com.axelor.db.mapper.Mapper
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.ReglaPropia
import com.educaflow.tramites.marco.guion.causas
import com.educaflow.tramites.marco.guion.enUnaLinea
import com.educaflow.tramites.marco.guion.esDeUnTramite
import com.educaflow.tramites.marco.guion.lineaDelTramite
import com.educaflow.tramites.marco.guion.vacia
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.comprobandoUnCampo
import com.educaflow.tramites.marco.vocabulario.enFrase
import java.time.LocalDate

/**
 * Ejecuta todo el código suelto de un guion (los `alCrear`, `prepara`, `cumple`, `cuando`… y las plantillas de los PDF) con expedientes inventados.
 *
 * No mira si lo que contesta es lo que tenía que contestar, sino que conteste: sin esto, una regla que falla siempre compila, pasa el build y no se descubre hasta que alguien pulsa el botón.
 * Cada botón se ensaya con cada una de sus decisiones y dejando vacío lo que, según por dónde se haya llegado, puede no estar todavía relleno ([ComprobacionDeCamposVacios]); y dos veces: con todo lo demás relleno y con solo lo que es obligatorio.
 */
internal class EnsayoDelCodigo<T : ExpedienteResoluble>(private val guion: Guion<T>, private val caminos: ComprobacionDeCamposVacios<T>) {

    /** Lo que ha fallado, y aparte lo que no se ha podido ensayar porque consulta la base de datos. */
    private val fallos = LinkedHashMap<String, String>()
    private val sinEnsayar = LinkedHashMap<String, String>()

    private val inventados = ExpedientesInventados(guion)

    init {
        alta()
        guion.estados.values.forEach { estado -> estado.botones.forEach { ensaya(it, estado) } }
    }

    fun fallos(): List<String> = fallos.map { (que, porque) -> "$que $porque" }

    fun advertencias(): List<String> = sinEnsayar.map { (que, porque) -> "$que $porque" }

    private fun alta() = listOf(false, true).filter { guion.admitePapel || it == false }.forEach { enPapel ->
        intenta("alCrear") { guion.ponLosValoresIniciales(inventados.nuevo().also { it.presentadoEnPapel = enPapel }) }
    }

    private fun ensaya(boton: Boton<T>, estado: EstadoDelGuion<T>) {
        val donde = "el botón ${boton.evento} de ${estado.nombre}"
        val losVacios = caminos.camposQuePuedenFaltar(estado)
        losVacios.forEach { vacios ->
            decisiones(boton).forEach { decidido ->
                val recienPedido = boton.camposPedidos.map { it.nombre }.toSet()
                listOf(false, true).forEach { conLoMinimo -> Prueba(boton, donde) { inventados.relleno(decidido, conLoMinimo, vacios - recienPedido) }.haz() }
            }
        }
        if (boton.soloSi.dependeDeLoQueNoHay(caminos.camposQueFaltan(estado))) {
            fallos["El soloSi de $donde"] = "usa algo que ahí todavía está vacío, así que no se podría pulsar nunca${boton.linea?.let { " ($it)" }.orEmpty()}: «${boton.soloSi}»"
        }
    }

    private fun decisiones(boton: Boton<T>): List<Map<String, Any>> = boton.decisiones.fold(listOf(emptyMap())) { hasta, campo ->
        val valores = Mapper.of(guion.modelo).getProperty(campo).javaType.enumConstants
        valores.flatMap { valor -> hasta.map { it + (campo to valor) } }
    }

    /** Una condición en palabras que con todo relleno se puede cumplir y con lo que hay en ese estado, no. */
    private fun Condicion<T>.dependeDeLoQueNoHay(losVacios: Set<Set<String>>) = losVacios.isNotEmpty() && seCumpleCon(emptySet()) && losVacios.none { seCumpleCon(it) }

    private fun Condicion<T>.seCumpleCon(vacios: Set<String>) = FECHAS.any { dia -> runCatching { seCumple(inventados.relleno(vacios = vacios, enSuDia = dia)) }.getOrDefault(false) }

    /****************************************************************************/
    /**************************** Ensayo de un botón ****************************/
    /****************************************************************************/

    private inner class Prueba(private val boton: Boton<T>, private val donde: String, private val expediente: () -> T) {

        fun haz() {
            intenta("El soloSi de $donde", boton.linea) { boton.soloSi.seCumple(alLlegar()) }
            boton.camposPedidos.forEach(::ensayaLoQueSeComprueba)
            val pulsado = expediente()
            intenta("El prepara de $donde", boton.linea) {
                boton.vaciaLoQueNoSeHaPedido(pulsado)
                boton.haceSusCalculos(pulsado)
            }
            sigue(boton.destino, pulsado, donde, boton.linea)
        }

        /** El `soloSi` se mira antes de que se teclee nada. */
        private fun alLlegar() = expediente()

        private fun ensayaLoQueSeComprueba(campoPedido: CampoPedido<T>) {
            val quePide = "Lo que se comprueba de ${campoPedido.nombre} en $donde"
            intenta("$quePide, sin rellenar,", campoPedido.linea) { comprueba(campoPedido, expediente().also(::sinResponder)) }
            intenta(quePide, campoPedido.linea) { comprueba(campoPedido, expediente()) }
        }

        private fun sinResponder(expediente: T) = boton.camposPedidos.filter { it.datosDeLaPersona.isEmpty() }.forEach { expediente.vacia(it.nombre) }
    }

    private fun comprueba(campoPedido: CampoPedido<T>, expediente: T) = try {
        comprobandoUnCampo.set(true)
        pasaSusReglas(campoPedido, expediente)
    } finally {
        comprobandoUnCampo.set(false)
    }

    private fun pasaSusReglas(campoPedido: CampoPedido<T>, expediente: T) {
        campoPedido.obligatorio.seCumple(expediente)
        if (campoPedido.sePideSi.seCumple(expediente)) {
            val valor = Mapper.of(guion.modelo).get(expediente, campoPedido.nombre)
            val sinAbrirElFichero = campoPedido.reglas.filter { it is ReglaPropia || valor !is MetaFile } // Uno inventado no se puede abrir.
            FieldValidationRules(campoPedido.campo, sinAbrirElFichero).validate(valor, expediente)
        }
    }

    private fun sigue(destino: Destino<T>, expediente: T, donde: String, linea: String?, emitidos: Set<Documento<T>> = emptySet()) {
        when (destino) {
            is Destino.Si -> {
                val seCumple = intenta("La condición «${destino.condicion}» de $donde", linea) { destino.condicion.seCumple(expediente) }
                sigue(if (seCumple == true) destino.entonces else destino.siNo, expediente, donde, linea, emitidos)
            }
            is Destino.Segun -> destino.ramas[destino.campo(expediente)]?.let { sigue(it, expediente, donde, linea, emitidos) }
            is Destino.Emite -> if (destino.documento !in emitidos) emite(destino.documento, expediente, emitidos)
            is Destino.VaA, is Destino.DevuelveA, is Destino.CierraSinDocumento, is Destino.Borra, is Destino.VuelveAtras, is Destino.FirmaRecibida, is Destino.AquiNoSeLlega -> Unit
        }
    }

    private fun emite(documento: Documento<T>, expediente: T, emitidos: Set<Documento<T>>) {
        documento.firmas.forEach { firma -> intenta("El soloSi con el que ${documento.comoSeLlama} lo firma ${firma.enFrase}") { firma.soloSi.seCumple(expediente) } }
        documento.plantilla?.takeIf { guion.modelo.getResource(it) != null }?.let { plantilla ->
            intenta("La plantilla $plantilla") { ExpedienteDocumentoPdfUtil.getDocumentoPdf(expediente, plantilla) }
        }
        documento.alCompletarse?.let { sigue(it, expediente, "alCompletarse de ${documento.comoSeLlama}", null, emitidos + documento) }
    }

    private fun <R> intenta(que: String, linea: String? = null, codigo: () -> R): R? = try {
        codigo()
    } catch (ex: BusinessException) {
        null // Decir que no es una respuesta.
    } catch (ex: Throwable) {
        val dondeFalla = linea?.takeIf { ex.lineaDelTramite() == null }?.let { " ($it)" }.orEmpty()
        val apuntados = if (ex.esPorFaltaDeAplicacion()) sinEnsayar else fallos
        apuntados.putIfAbsent(que.replace(" de el ", " del "), "falla$dondeFalla: ${ex.enUnaLinea()}")
        null
    }

    private companion object {
        /** Los plazos están vencidos en unas y sin vencer en otras. */
        val FECHAS get() = LocalDate.now(Convert.defaultZoneId).let { hoy -> listOf(hoy, hoy.minusYears(50), hoy.plusYears(50)) }
    }
}

/** Lo ha intentado hacer con la base de datos, con un servicio o con el usuario, que al compilar no están. */
private fun Throwable.esPorFaltaDeAplicacion() = causas().any { causa ->
    val delMarcoHaciaDentro = causa.stackTrace.takeWhile { it.className.esDeUnTramite().not() }
    delMarcoHaciaDentro.any { llamada -> DE_LA_APLICACION.any { llamada.className.startsWith(it) } }
}

private val DE_LA_APLICACION = listOf("com.axelor.db.JPA", "com.axelor.db.Jpa", "com.axelor.db.Query", "com.axelor.inject.", "com.axelor.auth.", "com.google.inject.", "org.hibernate.", "jakarta.persistence.")

package com.educaflow.tramites.marco

import com.axelor.db.mapper.Mapper
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil
import java.time.LocalDate

/**
 * Ejecuta todo el código suelto de un guion (los `alCrear`, `prepara`, `cumple`, `cuando`… y las plantillas de los PDF) con expedientes inventados.
 *
 * No mira si lo que contesta es lo que tenía que contestar, sino que conteste: sin esto, una regla que falla siempre compila, pasa el build y no se descubre hasta que alguien pulsa el botón.
 * Cada botón se ensaya con cada una de sus decisiones y dejando vacío lo que, según por dónde se haya llegado, puede no estar todavía relleno ([Caminos]); y dos veces: con todo lo demás relleno y con solo lo que es obligatorio.
 */
internal class Ensayo<T : ExpedienteResoluble>(private val guion: Guion<T>, private val caminos: Caminos<T>) {

    /** Lo que ha fallado, y aparte lo que no se ha podido ensayar porque consulta la base de datos. */
    private val fallos = LinkedHashMap<String, String>()
    private val sinEnsayar = LinkedHashMap<String, String>()

    private val inventados = Inventados(guion)

    init {
        alta()
        guion.estados.values.forEach { estado -> estado.botones.forEach { ensaya(it, estado) } }
    }

    fun fallos(): List<String> = fallos.map { (que, porque) -> "$que $porque" }

    fun sinEnsayar(): List<String> = sinEnsayar.map { (que, porque) -> "$que $porque" }

    private fun alta() = listOf(false, true).filter { guion.enPapel || it == false }.forEach { enPapel ->
        intenta("alCrear") { guion.ponLosValoresIniciales(inventados.nuevo().also { it.presentadoEnPapel = enPapel }) }
    }

    private fun ensaya(boton: Boton<T>, estado: Estado<T>) {
        val donde = "el botón ${boton.evento} de ${estado.nombre}"
        val losVacios = caminos.vacios(estado)
        losVacios.forEach { vacios ->
            decisiones(boton).forEach { decidido ->
                val recienPedido = boton.preguntas.map { it.nombre }.toSet()
                listOf(false, true).forEach { conLoMinimo -> Prueba(boton, donde) { inventados.relleno(decidido, conLoMinimo, vacios - recienPedido) }.haz() }
            }
        }
        if (boton.soloSi.dependeDeLoQueNoHay(caminos.sinTocar(estado))) {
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
            boton.preguntas.forEach(::ensayaLoQueSeComprueba)
            val pulsado = expediente()
            intenta("El prepara de $donde", boton.linea) {
                boton.vaciaLoQueNoSeHaPedido(pulsado)
                boton.prepara(pulsado)
            }
            sigue(boton.destino, pulsado, donde, boton.linea)
        }

        /** El `soloSi` se mira antes de que se teclee nada. */
        private fun alLlegar() = expediente()

        private fun ensayaLoQueSeComprueba(pregunta: Pregunta<T>) {
            val quePide = "Lo que se comprueba de ${pregunta.nombre} en $donde"
            intenta("$quePide, sin rellenar,", pregunta.linea) { comprueba(pregunta, expediente().also(::sinResponder)) }
            intenta(quePide, pregunta.linea) { comprueba(pregunta, expediente()) }
        }

        private fun sinResponder(expediente: T) = boton.preguntas.filter { it.datosDeLaPersona.isEmpty() }.forEach { expediente.vacia(it.nombre) }
    }

    private fun comprueba(pregunta: Pregunta<T>, expediente: T) = try {
        comprobandoUnCampo.set(true)
        pasaSusReglas(pregunta, expediente)
    } finally {
        comprobandoUnCampo.set(false)
    }

    private fun pasaSusReglas(pregunta: Pregunta<T>, expediente: T) {
        pregunta.obligatorio.seCumple(expediente)
        if (pregunta.seHace.seCumple(expediente)) {
            val valor = Mapper.of(guion.modelo).get(expediente, pregunta.nombre)
            val sinAbrirElFichero = pregunta.reglas.filter { it is Comprobacion || valor !is MetaFile } // Uno inventado no se puede abrir.
            FieldValidationRules(pregunta.campo, sinAbrirElFichero).validate(valor, expediente)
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
            else -> Unit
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

private fun Throwable.causas() = generateSequence(this) { it.cause }

/** «Tramite.kt:57: NullPointerException: …», con la causa de verdad. */
internal fun Throwable.enUnaLinea(): String {
    val linea = causas().toList().asReversed().firstNotNullOfOrNull { it.lineaDelTramite() }
    val causa = causas().last()
    return "${linea?.let { "$it: " }.orEmpty()}${causa.javaClass.simpleName}: ${causa.message.orEmpty().lineSequence().first()}"
}

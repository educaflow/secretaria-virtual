package com.educaflow.tramites.marco.guion

/** Dónde está escrito algo en un Tramite.kt, para que cada mensaje lo diga. */
private const val TRAMITES = "com.educaflow.tramites."

private const val MARCO = "${TRAMITES}marco"

/** Por su nombre, y no todo lo que cuelga del Marco, porque «marco.prueba» es el trámite de sus tests. */
private val CARPETAS_DEL_MARCO = listOf("bloques", "vocabulario", "guion", "comprobacion", "ejecucion", "generacion").map { "$MARCO.$it." }

internal fun String.esDeUnTramite() = startsWith(TRAMITES) && startsWith("${TRAMITES}shared.") == false && esDelMarco() == false

private fun String.esDelMarco() = substringBeforeLast('.') == MARCO || CARPETAS_DEL_MARCO.any { startsWith(it) }

/** La línea del Tramite.kt que se está ejecutando ahora mismo, como «Tramite.kt:57». */
internal fun lineaDelTramite(): String? = Throwable().lineaDelTramite()

/** La primera línea del trámite por la que ha pasado una excepción. */
internal fun Throwable.lineaDelTramite(): String? = stackTrace.find { it.className.esDeUnTramite() }?.let { "${it.fileName}:${it.lineNumber}" }

internal fun Throwable.causas() = generateSequence(this) { it.cause }

/** «Tramite.kt:57: NullPointerException: …», con la causa de verdad. */
internal fun Throwable.enUnaLinea(): String {
    val linea = causas().toList().asReversed().firstNotNullOfOrNull { it.lineaDelTramite() }
    val causa = causas().last()
    return "${linea?.let { "$it: " }.orEmpty()}${causa.javaClass.simpleName}: ${causa.message.orEmpty().lineSequence().first()}"
}

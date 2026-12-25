package com.educaflow.tramites.marco

/** Dónde está escrito algo en un Tramite.kt, para que cada mensaje lo diga. */
private const val TRAMITES = "com.educaflow.tramites."

internal fun String.esDeUnTramite() = startsWith(TRAMITES) && startsWith("${TRAMITES}shared.") == false && substringBeforeLast('.') != "${TRAMITES}marco"

/** La línea del Tramite.kt que se está ejecutando ahora mismo, como «Tramite.kt:57». */
internal fun lineaDelTramite(): String? = Throwable().lineaDelTramite()

/** La primera línea del trámite por la que ha pasado una excepción. */
internal fun Throwable.lineaDelTramite(): String? = stackTrace.find { it.className.esDeUnTramite() }?.let { "${it.fileName}:${it.lineNumber}" }

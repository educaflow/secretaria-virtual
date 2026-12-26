package com.educaflow.tramites.marco.comprobacion

import com.educaflow.tramites.marco.comprobacion.internal.ComprobacionDeCamposPedidos
import com.educaflow.tramites.marco.comprobacion.internal.ComprobacionDeDocumentos
import com.educaflow.tramites.marco.comprobacion.internal.ComprobacionDeEstados
import com.educaflow.tramites.marco.guion.Guion
import java.util.concurrent.ConcurrentHashMap

/** Lo que está mal en un guion con solo leerlo, dicho todo de una vez: los caminos y a quién le toca, los documentos y los campos. Solo hay errores: si algo pudiera ser correcto, no se comprueba. Se mira al compilar y también en la aplicación, al dar de alta un expediente. */
internal object ComprobacionDelGuion {

    private val fallosDeUno = ConcurrentHashMap<Guion<*>, List<String>>()

    fun fallos(guion: Guion<*>): List<String> = (ComprobacionDeEstados(guion).fallos() + ComprobacionDeDocumentos(guion).fallos() + ComprobacionDeCamposPedidos(guion).fallos()).distinct()

    /** Se llama al dar de alta un expediente. Solo importa que esté bien el suyo, y se mira una sola vez. */
    fun exigeQueEsteBien(guion: Guion<*>) = exigeQueNoHayaFallos(fallosDeUno.computeIfAbsent(guion) { fallos(it) })
}

internal fun exigeQueNoHayaFallos(fallos: List<String>) = check(fallos.isEmpty()) { "Hay trámites mal escritos:\n - ${fallos.joinToString("\n - ")}" }

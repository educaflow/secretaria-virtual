package com.educaflow.tramites.marco

import com.axelor.common.reflections.Reflections
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.comprobacion.alcompilar.ComprobacionAlCompilar
import com.educaflow.tramites.marco.comprobacion.exigeQueNoHayaFallos
import com.educaflow.tramites.marco.generacion.FicherosGenerados
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.enUnaLinea
import org.slf4j.LoggerFactory
import java.nio.file.Path

/** Busca todos los trámites de la aplicación y escribe, a partir de su guion ya compilado, los ficheros generados de los que estén bien. */
internal object GeneradorDeTramites {

    private val log = LoggerFactory.getLogger(GeneradorDeTramites::class.java)

    private val creados: Map<Class<*>, Result<Guion<*>?>> by lazy {
        val clases = Reflections.findSubTypesOf(TramiteConSolicitud::class.java).within("com.educaflow.tramites").find()
        val deTramites = clases.filter { it.packageName.startsWith("com.educaflow.tramites.marco") == false }.sortedBy { it.name } // Los del marco son los de sus tests.
        deTramites.associateWith { clase -> runCatching { (clase.kotlin.objectInstance as TramiteConSolicitud<*>?)?.guion } }
    }

    val todos: List<Guion<*>> by lazy { creados.values.mapNotNull { it.getOrNull() } }

    /** Los que ni siquiera se han podido crear, con el paquete y el porqué. */
    val rotos: List<String> by lazy {
        val fallidos = creados.filterValues { it.isFailure }
        fallidos.map { (clase, intento) -> "${clase.packageName.delTramite()}: ${intento.exceptionOrNull()!!.enUnaLinea()}" }
    }

    private val fallosDeTodos: List<String> by lazy { rotos + todos.flatMap { fallosDelCodigoDe(it) } }

    /** Escribe los ficheros de los trámites cuyo paquete contiene el argumento (todos, si no hay). Los que están mal no los toca. */
    @JvmStatic
    fun main(args: Array<String>) {
        val pedidos = todos.filter { guion -> args.all { it in guion.paquete } }.map { ficherosDe(it) }
        val rotosPedidos = rotos.filter { roto -> args.all { it in roto } }
        exigeQueHayaAlguno(pedidos.size + rotosPedidos.size, args)
        exigeQueNoFalle(rotosPedidos + pedidos.mapNotNull { escribeSiEstaBien(it) })
    }

    private fun exigeQueHayaAlguno(cuantos: Int, args: Array<String>) = check(cuantos > 0) { "No hay ningún Tramite.kt en un paquete que contenga ${args.toList()}" }

    private fun exigeQueNoFalle(fallos: List<String>) = check(fallos.isEmpty()) { "No se generan:\n" + fallos.joinToString("\n") }

    /** Lo que está mal, o null si se ha escrito todo. */
    private fun escribeSiEstaBien(ficheros: FicherosGenerados<*>): String? {
        val paquete = ficheros.guion.paquete
        val fallos = ficheros.comprobacion.fallos()
        if (fallos.isEmpty()) {
            ficheros.escribe()
        }
        ficheros.comprobacion.advertencias().forEach { log.warn("Aviso de {}, {}", paquete, it) }
        return "$paquete\n - ${fallos.joinToString("\n - ")}".takeIf { fallos.isNotEmpty() }
    }

    fun exigeQueTodoEsteAlDia() = exigeQueNoHayaFallos(fallosDeTodos)

    private fun fallosDelCodigoDe(guion: Guion<*>): List<String> = ficherosDe(guion).desfasados().map { "${guion.paquete.delTramite()}: $it" }

    private fun <T : ExpedienteResoluble> ficherosDe(guion: Guion<T>): FicherosGenerados<T> {
        val carpeta = carpetaDe(guion)
        return FicherosGenerados(guion, carpeta, ComprobacionAlCompilar(guion, carpeta))
    }

    fun carpetaDe(guion: Guion<*>): Path = Path.of("src/main/java", *guion.paquete.split('.').toTypedArray())

    private fun String.delTramite() = substringAfter("tramites.")
}

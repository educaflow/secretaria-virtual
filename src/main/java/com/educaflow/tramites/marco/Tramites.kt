package com.educaflow.tramites.marco

import com.axelor.common.reflections.Reflections
import com.axelor.db.JPA
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

/** Todos los guiones de la aplicación, y cuándo se mira que estén bien. */
internal object Tramites {

    private val creados: Map<Class<*>, Result<Guion<*>?>> by lazy {
        val clases = Reflections.findSubTypesOf(Guion::class.java).within("com.educaflow.tramites").find()
        val deTramites = clases.filter { it.packageName.startsWith(Guion::class.java.packageName) == false }.sortedBy { it.name } // Los del marco son los de sus tests.
        deTramites.associateWith { clase -> runCatching { clase.kotlin.objectInstance as Guion<*>? } }
    }

    val todos: List<Guion<*>> by lazy { creados.values.mapNotNull { it.getOrNull() } }

    /** Los que ni siquiera se han podido crear, con el paquete y el porqué. */
    val rotos: List<String> by lazy {
        val fallidos = creados.filterValues { it.isFailure }
        fallidos.map { (clase, intento) -> "${clase.packageName.delTramite()}: ${intento.exceptionOrNull()!!.enUnaLinea()}" }
    }

    private val fallosDeTodos: List<String> by lazy { rotos + todos.flatMap(::fallosDelCodigoDe) }

    private fun fallosDelCodigoDe(guion: Guion<*>) = Generador(guion, carpetaDe(guion)).desfasados().map { "${guion.javaClass.packageName.delTramite()}: $it" }

    private val fallosDeUno = ConcurrentHashMap<Guion<*>, List<String>>()

    /** Se llama al dar de alta un expediente. En la aplicación solo importa que esté bien el suyo; en un test, que es cuando se está compilando, lo están todos o ninguno. */
    fun exigeQueEsteBien(guion: Guion<*>) {
        if (seEstaCompilando) {
            exigeQueEstenBienTodos()
        } else {
            exige(fallosDeUno.computeIfAbsent(guion) { Repaso(it).fallos() })
        }
    }

    fun exigeQueEstenBienTodos() = exige(fallosDeTodos)

    private fun exige(fallos: List<String>) = check(fallos.isEmpty()) { "Hay trámites mal escritos:\n - ${fallos.joinToString("\n - ")}" }

    /** Está el código fuente delante y no hay base de datos. */
    private val seEstaCompilando by lazy { Files.isDirectory(Path.of("src/main/java/com/educaflow/tramites")) && runCatching { JPA.em() }.isFailure }

    fun carpetaDe(guion: Guion<*>): Path = Path.of("src/main/java", *guion.javaClass.packageName.split('.').toTypedArray())

    private fun String.delTramite() = substringAfter("tramites.")
}

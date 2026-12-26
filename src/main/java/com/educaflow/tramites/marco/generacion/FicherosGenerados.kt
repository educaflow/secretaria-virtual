package com.educaflow.tramites.marco.generacion

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.tramites.marco.comprobacion.MapaDelTramite
import com.educaflow.tramites.marco.comprobacion.alcompilar.ComprobacionAlCompilar
import com.educaflow.tramites.marco.comprobacion.alcompilar.PanelesEscritosAMano
import com.educaflow.tramites.marco.generacion.internal.ClasesDeFase
import com.educaflow.tramites.marco.generacion.internal.DiagramaDeEstados
import com.educaflow.tramites.marco.generacion.internal.PantallasDeFase
import com.educaflow.tramites.marco.generacion.internal.RecorridoEnFrases
import com.educaflow.tramites.marco.guion.Guion
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Lo que sale de un guion y el motor busca por convención: las clases de cada fase, sus pantallas y el diagrama; y el recorrido contado en frases. Nada de ello decide nada. */
internal class FicherosGenerados<T : ExpedienteResoluble>(val guion: Guion<T>, private val carpeta: Path, val comprobacion: ComprobacionAlCompilar<T>) {

    private val recorrido = MapaDelTramite(guion)
    private val diagrama = DiagramaDeEstados(guion, recorrido)
    private val clases = ClasesDeFase(guion)

    /** El código del tipo de expediente es el nombre de su entidad. */
    private val pantallas = PantallasDeFase(guion, guion.modelo.simpleName, PanelesEscritosAMano(carpeta.resolve("views.xml")))

    fun ficheros(): Map<Path, String> = deLaVersion() + guion.states.phases.flatMap(::deLaFase)

    private fun deLaVersion(): Map<Path, String> {
        val enFrases = RecorridoEnFrases(guion, recorrido, comprobacion.quienTramita(), comprobacion.dudas()).todo()
        return mapOf(
            carpeta.resolve("InitialEventManagerImpl.java") to clases.altaDelTipo(),
            carpeta.resolve("estados.puml") to "' $CABECERA_DE_LO_GENERADO\n${diagrama.diagrama()}",
            carpeta.resolve("recorrido.txt") to "$CABECERA_DE_LO_GENERADO Es para compararlo con la descripción del trámite.\n\n$enFrases\n",
        )
    }

    /** Con el código fuente delante se mira además que lo generado esté al día. */
    fun desfasados(): List<String> = comprobacion.fallos().ifEmpty {
        val viejos = ficheros().filterNot { (fichero, texto) -> fichero.exists() && fichero.readText() == texto }.keys
        viejos.map { "${carpeta.relativize(it)} no es lo que dice Tramite.kt. Si no ha tocado Tramite.kt, lo ha cambiado el marco: revise el diff. Si lo ha tocado, ejecute $ORDEN" }
    }

    fun escribe() = ficheros().forEach { (fichero, texto) ->
        Files.createDirectories(fichero.parent)
        fichero.writeText(texto)
    }

    private fun deLaFase(fase: Phase): List<Pair<Path, String>> {
        val carpetaDeLaFase = carpeta.resolve(fase.code.lowercase())
        return listOf(
            carpetaDeLaFase.resolve("PhaseEventManagerImpl.java") to clases.eventos(fase),
            carpetaDeLaFase.resolve("StateEventValidatorImpl.kt") to clases.validador(fase),
            carpetaDeLaFase.resolve("views.xml") to pantallas.deLaFase(fase),
        )
    }

    companion object {
        const val CABECERA_DE_LO_GENERADO = "Generado a partir de Tramite.kt: MUST NOT editarse a mano."
        const val ORDEN = "./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites"
    }
}

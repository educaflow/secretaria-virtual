package com.educaflow.tramites.marco

import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

/** Que lo generado esté al día lo mira [TramitesTest]; aquí, que sea lo que pide el motor. */
class GeneradorTest {

    private val carpeta = Path.of("src/main/java", *States.INSTANCE.javaClass.packageName.split('.').toTypedArray())

    private val ficheros = Generador(GuionDeMuchos, carpeta).ficheros().mapKeys { (fichero, _) -> carpeta.relativize(fichero).toString() }

    @Test
    fun ficheros_soloRecibeFirmasLaFaseQueLasEspera() = assertEquals(listOf("firma"), States.INSTANCE.phases.map { it.code.lowercase() }.filter { "implements TareaFirmaNotifier" in ficheros.getValue("$it/PhaseEventManagerImpl.java") })

    @Test
    fun ficheros_unTriggerPorBotonAunqueEsteEnVariosEstados() = assertEquals(1, Regex("void triggerCaducar\\(").findAll(ficheros.getValue("entrada/PhaseEventManagerImpl.java")).count())

    @Test
    fun ficheros_elDiagramaTieneTodosLosEstados() {
        val diagrama = ficheros.getValue("estados.puml")

        assertEquals(emptyList<String>(), GuionDeMuchos.estados.keys.map { it.code }.filter { it !in diagrama })
    }

    @Test
    fun falloDelEnumerado_exigeLoMismoQueElTestDeConvenciones() {
        val campos = Campos(GuionDeMuchos)

        assertTrue("RadioSelect" in campos.falloDelEnumerado("tipoResolucion", "", "").orEmpty())
        assertNull(campos.falloDelEnumerado("tipoResolucion", "RadioSelect", "horizontal"))
        assertNull(campos.falloDelEnumerado("cursoAcademico", "", ""))
    }
}

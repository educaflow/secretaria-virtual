package com.educaflow.tramites.marco

import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States
import com.educaflow.tramites.marco.comprobacion.alcompilar.ComprobacionAlCompilar
import com.educaflow.tramites.marco.comprobacion.alcompilar.PanelesEscritosAMano
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDePaneles
import com.educaflow.tramites.marco.generacion.FicherosGenerados
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path

/** Que lo generado esté al día lo mira [TramitesTest]; aquí, que sea lo que pide el motor. */
class FicherosGeneradosTest {

    private val carpeta = Path.of("src/main/java", *States.INSTANCE.javaClass.packageName.split('.').toTypedArray())

    private val ficheros = FicherosGenerados(GuionDeMuchos, carpeta, ComprobacionAlCompilar(GuionDeMuchos, carpeta)).ficheros().mapKeys { (fichero, _) -> carpeta.relativize(fichero).toString() }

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
        val repaso = ComprobacionDePaneles(GuionDeMuchos, PanelesEscritosAMano(Path.of("noexiste/views.xml")))

        assertTrue("RadioSelect" in repaso.falloDelEnumerado("tipoResolucion", "", "").orEmpty())
        assertNull(repaso.falloDelEnumerado("tipoResolucion", "RadioSelect", "horizontal"))
        assertNull(repaso.falloDelEnumerado("cursoAcademico", "", ""))
    }
}

package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.Ayuda.Decision
import com.educaflow.tramites.marco.prueba.States
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

/** Un campo que en la pantalla se exige o se enseña de otra manera que en el servidor. */
class PanelesTest {

    @TempDir
    lateinit var carpeta: Path

    /** Lo único que cambia es cómo se pide el ciclo al resolver. */
    private class PideElCiclo(enElPanel: Boolean, pregunta: Pide<Ayuda>.() -> Unit) : GuionConSolicitud<Ayuda>(Ayuda::class.java, States, enPapel = false, enRepresentacion = false) {
        init {
            if (enElPanel) datos("compra")
            entrada(plantilla = "solicitud.xml", pide = { campo(Ayuda::getDecision) }, alPresentarla = { vaA(States.RESOLUCION) })
            en(States.RESOLUCION, turno = Quien.JEFATURA_ESTUDIOS) {
                boton("RESOLVER", "Resolver") {
                    pide(pregunta)
                    cierraSinDocumento(States.DENEGADA, "x")
                }
            }
        }
    }

    private fun fallos(campo: String?, pregunta: Pide<Ayuda>.() -> Unit) = repaso(campo, pregunta).fallos().filter { "presupuesto" in it }

    private fun repaso(campo: String?, pregunta: Pide<Ayuda>.() -> Unit): RepasoDePaneles<Ayuda> {
        val views = carpeta.resolve("views.xml")
        Files.writeString(views, """<object-views><form><panel name="compra"><field name="decision" widget="RadioSelect" x-direction="vertical"/>${campo.orEmpty()}</panel></form></object-views>""")
        return RepasoDePaneles(PideElCiclo(campo != null, pregunta), PanelesDeLaRaiz(views))
    }

    private fun exigeElFallo(fallos: List<String>, texto: String) {
        assertEquals(1, fallos.size, fallos.toString())
        assertTrue(texto in fallos.single(), fallos.single())
    }

    private val siSeConcede = cuando(Ayuda::getDecision, Decision.CONCEDER)
    private val enPalabras = cuando<Ayuda>("la ayuda es cara") { it.decision == Decision.CONCEDER }

    @Test
    fun seVeSiempreYSoloSePideAVeces() = exigeElFallo(fallos("""<field name="presupuesto"/>""") { soloSi(siSeConcede) { adjunto(Ayuda::getPresupuesto) } }, "se ve siempre")

    @Test
    fun obligatorioAVecesYLaPantallaNoLoDice() = exigeElFallo(fallos("""<field name="presupuesto"/>""") { adjunto(Ayuda::getPresupuesto, obligatorio = siSeConcede) }, "póngale requiredIf")

    @Test
    fun optativoYLaPantallaLoExige() = exigeElFallo(fallos("""<field name="presupuesto" required="true"/>""") { adjunto(Ayuda::getPresupuesto, obligatorio = nunca) }, "quítele required")

    @Test
    fun conLaMismaCondicion_bien() = assertEquals(emptyList<String>(), fallos("""<field name="presupuesto" showIf="decision=='CONCEDER'" required="true"/>""") { soloSi(siSeConcede) { adjunto(Ayuda::getPresupuesto) } })

    @Test
    fun condicionEnPalabrasQueTendriaQuePintarElMarco() = exigeElFallo(fallos(null) { soloSi(enPalabras) { adjunto(Ayuda::getPresupuesto) } }, "no sabe evaluar una condición escrita con palabras")

    @Test
    fun condicionQueLaPantallaEntiende_bien() = assertEquals(emptyList<String>(), fallos(null) { soloSi(siSeConcede) { adjunto(Ayuda::getPresupuesto) } })

    @Test
    fun avisos_loQueSePideSiempreYNoSeMarca() {
        val avisos = { campo: String -> repaso(campo) { adjunto(Ayuda::getPresupuesto) }.avisos().filter { "presupuesto" in it }.size }
        assertEquals(listOf(1, 0), listOf(avisos("""<field name="presupuesto"/>"""), avisos("""<field name="presupuesto" required="true"/>""")))
    }
}

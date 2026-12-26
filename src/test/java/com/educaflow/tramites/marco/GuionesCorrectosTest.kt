package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.comprobacion.ComprobacionDelGuion
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDeCamposVacios
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.EnsayoDelCodigo
import com.educaflow.tramites.marco.prueba.DecisionQueCalculaUnPrepara
import com.educaflow.tramites.marco.prueba.DosRamasQueSeJuntanYSeSeparanOtraVez
import com.educaflow.tramites.marco.prueba.ElInteresadoProponeTutorSiQuiere
import com.educaflow.tramites.marco.prueba.FicheroOptativoQueSeRegistraSiLoAdjunta
import com.educaflow.tramites.marco.prueba.FicheroQueSeRegistraSegunUnaCasilla
import com.educaflow.tramites.marco.prueba.FirmaElCentroYDespuesElInteresado
import com.educaflow.tramites.marco.prueba.FirmaUnoUOtroSegunElImporte
import com.educaflow.tramites.marco.prueba.InformeOptativoApuntadoEnUnaCasillaPorUnPrepara
import com.educaflow.tramites.marco.prueba.InformeOptativoQueSePuedeDevolverSiLoHay
import com.educaflow.tramites.marco.prueba.Inventado
import com.educaflow.tramites.marco.prueba.MuchasVueltas
import com.educaflow.tramites.marco.prueba.PedirDocumentacionLasVecesQueHagaFalta
import com.educaflow.tramites.marco.prueba.PersonaQueSePideDeUnaManeraODeOtra
import com.educaflow.tramites.marco.prueba.PersonaQueSoloHaceFaltaAVeces
import com.educaflow.tramites.marco.prueba.PlazoDesdeLaFechaQueGuardoUnPrepara
import com.educaflow.tramites.marco.prueba.RecurrirUnaVez
import com.educaflow.tramites.marco.prueba.UnEstado
import com.educaflow.tramites.marco.prueba.UnoProponeYOtroConfirmaODevuelve
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Trámites correctos y rebuscados, los de prueba/Correctos.kt, que el generador **no** puede rechazar. Los escribió quien validó el marco, sin mirar cómo estaba hecho.
 *
 * Si alguno depende de algo que el marco no puede saber, sale como `OJO` en el recorrido: qué tiene que decir está escrito a mano en cada caso, y en los demás no puede salir ninguno.
 */
class GuionesCorrectosTest {

    private fun exigeQueEsteBien(guion: Inventado, vararg dudas: List<String>) {
        guion.losEstados.states.forEach { (it as UnEstado).guion = guion.guion }
        val caminos = ComprobacionDeCamposVacios(guion.guion)
        val fallos = ComprobacionDelGuion.fallos(guion.guion) + caminos.fallos() + EnsayoDelCodigo(guion.guion, caminos).fallos()

        assertEquals(emptyList<String>(), fallos.filterNot { "recuadro" in it }, "las plantillas son las del trámite de prueba, con otras firmas; lo demás tiene que estar bien")
        assertEquals(dudas.size, caminos.dudas().size, caminos.dudas().toString())
        dudas.forEachIndexed { i, trozos -> assertTrue(trozos.all { it in caminos.dudas()[i] }, "$trozos en ${caminos.dudas()[i]}") }
    }

    @Test
    fun pedirDocumentacionLasVecesQueHagaFalta() = exigeQueEsteBien(PedirDocumentacionLasVecesQueHagaFalta())

    @Test
    fun personaQueSoloHaceFaltaAVeces() = exigeQueEsteBien(PersonaQueSoloHaceFaltaAVeces())

    @Test
    fun personaQueSePideDeUnaManeraODeOtra() = exigeQueEsteBien(PersonaQueSePideDeUnaManeraODeOtra())

    @Test
    fun ficheroOptativoQueSeRegistraSiLoAdjunta() = exigeQueEsteBien(FicheroOptativoQueSeRegistraSiLoAdjunta(), listOf("factura es el fichero de la factura", "optativo"))

    @Test
    fun ficheroQueSeRegistraSegunUnaCasilla() = exigeQueEsteBien(FicheroQueSeRegistraSegunUnaCasilla())

    @Test
    fun informeOptativoQueSePuedeDevolverSiLoHay() = exigeQueEsteBien(InformeOptativoQueSePuedeDevolverSiLoHay(), listOf("tutor dice a quién le toca en X/INF"))

    @Test
    fun informeOptativoApuntadoEnUnaCasillaPorUnPrepara() = exigeQueEsteBien(InformeOptativoApuntadoEnUnaCasillaPorUnPrepara())

    @Test
    fun unoProponeYOtroConfirmaODevuelve() = exigeQueEsteBien(UnoProponeYOtroConfirmaODevuelve())

    @Test
    fun recurrirUnaVez() = exigeQueEsteBien(RecurrirUnaVez())

    @Test
    fun firmaUnoUOtroSegunElImporte() = exigeQueEsteBien(FirmaUnoUOtroSegunElImporte(), listOf("no le toca ninguna de sus firmas"))

    @Test
    fun elInteresadoProponeTutorSiQuiere() = exigeQueEsteBien(ElInteresadoProponeTutorSiQuiere())

    @Test
    fun dosRamasQueSeJuntanYSeSeparanOtraVez() = exigeQueEsteBien(DosRamasQueSeJuntanYSeSeparanOtraVez())

    @Test
    fun decisionQueCalculaUnPrepara() = exigeQueEsteBien(DecisionQueCalculaUnPrepara(), listOf("aquiNoSeLlega()"))

    @Test
    fun plazoDesdeLaFechaQueGuardoUnPrepara() = exigeQueEsteBien(PlazoDesdeLaFechaQueGuardoUnPrepara())

    @Test
    fun firmaElCentroYDespuesElInteresado() = exigeQueEsteBien(FirmaElCentroYDespuesElInteresado())

    @Test
    fun muchasVueltas() = exigeQueEsteBien(MuchasVueltas())
}

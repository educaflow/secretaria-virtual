package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.vocabulario.hoy
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1
import com.educaflow.subsystem.expedientes.db.Expediente
import com.educaflow.subsystem.expedientes.db.HistorialEstado
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1
import com.educaflow.subsystem.expedientes.db.MotivoFaltaJustificacionFaltaProfesoradoV1
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States
import com.educaflow.tramites.marco.ejecucion.HistorialDelExpediente
import com.educaflow.tramites.marco.guion.RequeridoAunqueSeaCero
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.vocabulario.DentroDeAlMenos
import com.educaflow.tramites.marco.vocabulario.NoHaceMasDe
import com.educaflow.tramites.marco.vocabulario.ReglasDePersonas
import com.educaflow.tramites.marco.vocabulario.comprobandoUnCampo
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.cuandoNo
import com.educaflow.tramites.marco.vocabulario.nunca
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReglasTest {

    private fun persona(nombre: String?, dni: String?) = Persona().also {
        it.nombre = nombre
        it.apellidos = nombre
        it.dni = dni
    }

    private fun expediente(papel: Boolean, representacion: Boolean, solicitante: Persona, interesada: Persona = persona("Eva", "12345678Z")): Expediente = JustificacionFaltaProfesoradoV1().also {
        it.presentadoEnPapel = papel
        it.presentadoEnRepresentacion = representacion
        it.personaSolicitante = solicitante
        it.personaInteresada = interesada
    }

    @Test
    fun tieneIdentificadoAlSolicitante_enPapelYRepresentacionSinNombre_no() = assertFalse(ReglasDePersonas.tieneIdentificadoAlSolicitante(expediente(true, true, persona(null, "12345678Z"))))

    @Test
    fun tieneIdentificadoAlSolicitante_enPapelYRepresentacionConDniMalo_no() = assertFalse(ReglasDePersonas.tieneIdentificadoAlSolicitante(expediente(true, true, persona("Ana", "1"))))

    @Test
    fun tieneIdentificadoAlSolicitante_porLaWeb_noSePregunta() = assertTrue(ReglasDePersonas.tieneIdentificadoAlSolicitante(expediente(false, true, persona(null, null))))

    @Test
    fun interesadoDistintoDelSolicitante_enRepresentacionConElMismoDni_no() = assertFalse(ReglasDePersonas.interesadoDistintoDelSolicitante(expediente(false, true, persona("Eva", "12345678z"))))

    @Test
    fun interesadoDistintoDelSolicitante_paraSiMismo_da_igual() = assertTrue(ReglasDePersonas.interesadoDistintoDelSolicitante(expediente(false, false, persona("Eva", "12345678Z"))))

    @Test
    fun noHaceMasDe_cuentaDesdeHoy() {
        val hoy = LocalDate.now(Convert.defaultZoneId)

        assertNull(NoHaceMasDe(7).validate(hoy.minusDays(7), Any()))
        assertNotNull(NoHaceMasDe(7).validate(hoy.minusDays(8), Any()))
    }

    @Test
    fun dentroDeAlMenos_conCero_valeHoy() {
        val hoy = LocalDate.now(Convert.defaultZoneId)

        assertNull(DentroDeAlMenos(0).validate(hoy, Any()))
        assertNotNull(DentroDeAlMenos(1).validate(hoy, Any()))
    }

    private fun solicitud(textoSubsanacion: String?, vararg llegadas: Pair<Int, State>) = AnulacionMatriculaCicloFormativoV1().also { solicitud ->
        solicitud.codePhase = States.Entrada.ENTRADA_DATOS.phase.code
        solicitud.codeState = States.Entrada.ENTRADA_DATOS.code
        solicitud.textoSubsanacion = textoSubsanacion
        llegadas.forEach { (haceDias, estado) ->
            solicitud.addHistorialEstado(HistorialEstado().also {
                it.codePhase = estado.phase.code
                it.codeState = estado.code
                it.fecha = LocalDate.now(Convert.defaultZoneId).minusDays(haceDias.toLong()).atStartOfDay()
            })
        }
    }

    private fun fechaDePresentacion(solicitud: AnulacionMatriculaCicloFormativoV1) = HistorialDelExpediente(GuionDeMuchos).fechaDePresentacion(solicitud)

    @Test
    fun fechaDePresentacion_devueltaDosVeces_laPrimera() {
        val solicitud = solicitud("falta el NIA", 40 to States.Entrada.ENTRADA_DATOS, 39 to States.Entrada.PENDIENTE_PRESENTACION, 30 to States.Verificacion.PENDIENTE_VERIFICACION, 20 to States.Entrada.ENTRADA_DATOS, 10 to States.Verificacion.PENDIENTE_VERIFICACION, 5 to States.Entrada.ENTRADA_DATOS)

        assertEquals(LocalDate.now(Convert.defaultZoneId).minusDays(30), fechaDePresentacion(solicitud))
    }

    /** Guardar un borrador no para el plazo. */
    @Test
    fun fechaDePresentacion_sinPresentar_hoy() = assertEquals(LocalDate.now(Convert.defaultZoneId), fechaDePresentacion(solicitud(null, 40 to States.Entrada.ENTRADA_DATOS, 39 to States.Entrada.PENDIENTE_PRESENTACION)))

    @Test
    fun requeridoAunqueSeaCero_soloRechazaElVacio() {
        assertNull(RequeridoAunqueSeaCero().validate(0, Any()))
        assertNotNull(RequeridoAunqueSeaCero().validate(null, Any()))
    }

    @Test
    fun hoy_enLoQueSeCompruebaDeUnCampo_seNiega() {
        comprobandoUnCampo.set(true)
        try {
            assertThrows(IllegalStateException::class.java) { hoy() }
        } finally {
            comprobandoUnCampo.set(false)
        }
    }

    @Test
    fun cuandoNo_seCumpleAlRevesQueCuando() {
        val otros = JustificacionFaltaProfesoradoV1().also { it.motivoFalta = MotivoFaltaJustificacionFaltaProfesoradoV1.OTROS }
        val si = cuando(JustificacionFaltaProfesoradoV1::getMotivoFalta, MotivoFaltaJustificacionFaltaProfesoradoV1.OTROS)
        val no = cuandoNo(JustificacionFaltaProfesoradoV1::getMotivoFalta, MotivoFaltaJustificacionFaltaProfesoradoV1.OTROS)

        assertTrue(si.seCumple(otros))
        assertFalse(no.seCumple(otros))
        assertEquals("motivoFalta no es OTROS", no.enFrase)
    }

    /** En la pantalla una casilla es verdadera o falsa: comparada con el texto «true» no se cumpliría nunca. */
    @Test
    fun cuando_conUnaCasilla_enLaPantallaNoSeComparaConUnTexto() {
        val condiciones = listOf(cuando(Ayuda::getUrgente), cuando(Ayuda::getUrgente, true), cuando(Ayuda::getUrgente, false), cuandoNo(Ayuda::getUrgente))
        assertEquals(listOf("urgente", "urgente", "!urgente", "!urgente"), condiciones.map { it.enPantalla?.filterNot { letra -> letra in "()" } })
        assertEquals(listOf(true, true, false, false), condiciones.map { it.seCumple(Ayuda().also { ayuda -> ayuda.urgente = true }) })
    }
}

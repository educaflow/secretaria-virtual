package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.guion.esDeUnTramite
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** De saber si una clase es de un trámite o del Marco salen las líneas de los mensajes y qué cálculos ha escrito el trámite. */
class LineaEnElFicheroTest {

    @Test
    fun unaClaseDelMarco_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.Guion".esDeUnTramite())
    }

    @Test
    fun unaClaseDeBloques_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.bloques.BloqueDeEstado".esDeUnTramite())
    }

    @Test
    fun unaClaseDeVocabulario_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.vocabulario.Actor".esDeUnTramite())
    }

    @Test
    fun unaClaseDeGuion_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.guion.Guion".esDeUnTramite())
    }

    @Test
    fun unaClaseDeComprobacion_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.comprobacion.ComprobacionDelGuion".esDeUnTramite())
    }

    @Test
    fun unaClaseDeEjecucion_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.ejecucion.EjecucionDelTramite".esDeUnTramite())
    }

    @Test
    fun unaClaseDeGeneracion_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.generacion.Generador".esDeUnTramite())
    }

    @Test
    fun unaClaseDeUnaSubcarpetaDelMarco_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.marco.comprobacion.alcompilar.internal.EnsayoDelCodigo".esDeUnTramite())
    }

    @Test
    fun unaClaseDeShared_noEsDeUnTramite() {
        assertFalse("com.educaflow.tramites.shared.firma.FirmaExpedienteHelper".esDeUnTramite())
    }

    @Test
    fun unaClaseDelMotor_noEsDeUnTramite() {
        assertFalse("com.educaflow.subsystem.tramitador.service.TramitadorService".esDeUnTramite())
    }

    @Test
    fun elTramiteDeLosTests_esDeUnTramite() {
        assertTrue("com.educaflow.tramites.marco.prueba.Tramite".esDeUnTramite())
    }

    @Test
    fun unaCarpetaQueSoloEmpiezaComoUnaDelMarco_esDeUnTramite() {
        assertTrue("com.educaflow.tramites.marco.guionista.Tramite".esDeUnTramite())
    }

    @Test
    fun unTramiteDeVerdad_esDeUnTramite() {
        assertTrue("com.educaflow.tramites.alumnos.certificado_academico.v1.Tramite".esDeUnTramite())
    }
}

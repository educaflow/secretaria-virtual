package com.educaflow.tramites.marco

import com.axelor.auth.db.User
import com.axelor.db.modelservice.ModelServiceFactory
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.ContextoTramitacion
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.CentroDePrueba.Companion.EL_REGISTRO
import com.educaflow.tramites.marco.CentroDePrueba.Companion.INTERESADA
import com.educaflow.tramites.marco.CentroDePrueba.Companion.LA_FIRMA
import com.educaflow.tramites.marco.CentroDePrueba.Companion.LA_SUBIDA
import com.educaflow.tramites.marco.CentroDePrueba.Companion.SOLICITANTE
import com.educaflow.tramites.marco.ejecucion.EjecucionDelTramite
import com.educaflow.tramites.marco.ejecucion.internal.EjecucionDelBoton
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.Ayuda.Decision
import com.educaflow.tramites.marco.prueba.Ayuda.Forma
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.prueba.Tramite
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import jakarta.validation.ValidationException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Lo que hace el servidor con el trámite de prueba, de extremo a extremo: quién puede y quién no, qué se exige, qué se firma, se registra y se avisa y en qué orden, qué accesos se dan y se quitan y qué se vacía.
 *
 * Lo esperado está escrito a mano leyendo prueba/Tramite.kt. **MUST NOT** sacarse del marco (de sus condiciones, de su recorrido…): entonces un error del marco se daría la razón a sí mismo.
 */
class ServidorTest {

    private val centro = CentroDePrueba()
    private val expediente get() = centro.expediente
    private val hoy = LocalDate.now()

    @AfterEach
    fun cierra() = centro.close()

    /****************************************************************************/
    /**************************** Hasta cada estado *****************************/
    /****************************************************************************/

    private fun datos(vararg otros: Pair<String, Any?>) = arrayOf("fechaCompra" to hoy.toString(), "presupuesto" to centro.fichero("presupuesto"), *otros)

    private fun rellenada() = centro.alta().haz("GUARDAR_DATOS", centro.ana, *datos())

    private fun presentada() = rellenada().haz("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*"))

    private fun conTutor() = presentada().haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "CORRECTO", "tutor" to centro.paco, "instructor" to centro.eva)

    private fun informada() = conTutor().haz("INFORMAR", centro.paco, "opinion" to "Me parece muy bien")

    private fun conElInforme() = informada().haz("FIRMAR_INFORME", centro.paco, "pdfInformeFirmado" to centro.fichero("informe*")).firmaEnSuBandeja()

    private val concedida = arrayOf<Pair<String, Any?>>("decision" to "CONCEDER", "importe" to "100.50", "forma" to "EFECTIVO")
    private val denegada = arrayOf<Pair<String, Any?>>("decision" to "DENEGAR", "motivoDenegacion" to "No queda dinero")

    private fun resuelta(vararg como: Pair<String, Any?>) = conElInforme().haz("RESOLVER", centro.jefeDeEstudios, *como)

    private fun aLaFirma(vararg como: Pair<String, Any?>) = resuelta(*como).haz("FIRMAR_RESOLUCION", centro.jefeDeEstudios, "pdfResolucionFirmada" to centro.fichero("resolucion*"))

    private fun esperandoLaFactura() = aLaFirma(*concedida).firmaEnSuBandeja().firmaEnSuBandeja()

    private fun conLaFactura() = esperandoLaFactura().haz("APORTAR_FACTURA", centro.ana, "factura" to centro.fichero("factura"))

    /****************************************************************************/
    /****************************** Quién puede *********************************/
    /****************************************************************************/

    /** En la pantalla y en el servidor: quien no está en [quienes] no puede pulsar nada, y quien está, solo lo suyo. */
    private fun soloPueden(estado: State, eventos: Map<String, Array<Pair<String, Any?>>>, vararg quienes: Pair<User, Set<String>>) {
        val esperado = quienes.toMap()
        assertEquals(estado, centro.estado)
        centro.todos.forEach { alguien ->
            val suyos = esperado[alguien].orEmpty()
            assertEquals(suyos, centro.botonesDe(alguien), "lo que se le ofrece a ${alguien.nombre} en ${estado.code}")
            (eventos.keys - suyos).forEach { evento ->
                val quejas = centro.pulsa(evento, alguien, *eventos.getValue(evento))
                assertTrue(quejas.isNotEmpty(), "${alguien.nombre} ha podido pulsar $evento en ${estado.code}")
                assertEquals(emptyList<String>(), centro.hecho, "al rechazar a ${alguien.nombre} en $evento")
                assertEquals(estado, centro.estado)
            }
        }
    }

    private val nada = emptyArray<Pair<String, Any?>>()

    @Test
    fun entradaDeDatos_soloQuienLaHaCreado() {
        centro.alta()
        soloPueden(States.DATOS, mapOf("DELETE" to nada, "BACK" to nada, "GUARDAR_DATOS" to datos(), "CERRAR_SIN_CORREGIR" to nada), centro.ana to setOf("DELETE", "GUARDAR_DATOS"))
    }

    @Test
    fun enPapel_soloQuienLaHaRegistrado() {
        val escaneado = arrayOf<Pair<String, Any?>>("pdfSolicitudFirmada" to centro.fichero("escaneado"))

        centro.alta(papel = true)
        soloPueden(States.ESCANEADO, mapOf("DELETE" to nada, "CONTINUAR" to escaneado, "CERRAR_SIN_CORREGIR" to nada), centro.administrativa to setOf("DELETE", "CONTINUAR"))

        centro.haz("CONTINUAR", centro.administrativa, *escaneado)
        soloPueden(States.DATOS, mapOf("DELETE" to nada, "BACK" to nada, "GUARDAR_DATOS" to datos("personaInteresada" to eva()), "CERRAR_SIN_CORREGIR" to nada), centro.administrativa to setOf("DELETE", "BACK", "GUARDAR_DATOS"))
    }

    @Test
    fun presentacion_soloQuienLaHaCreado() {
        rellenada()
        soloPueden(States.PRESENTACION, mapOf("BACK" to nada, "PRESENTAR" to arrayOf("pdfSolicitudFirmada" to centro.fichero("solicitud*")), "CERRAR_SIN_CORREGIR" to nada), centro.ana to setOf("BACK", "PRESENTAR"))
    }

    private fun devuelta() = presentada().haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "SUBSANAR", "textoSubsanacion" to "Falta un papel")

    /** Devuelta ya no se puede borrar, y si no la corrige la cierra la oficina: ni un minuto antes de haberse presentado. */
    @Test
    fun devuelta_laCorrigeQuienLaPresentoOLaCierraLaOficina() {
        val laOficina = setOf("CERRAR_SIN_CORREGIR")
        devuelta()
        soloPueden(States.DATOS, mapOf("DELETE" to nada, "BACK" to nada, "GUARDAR_DATOS" to datos(), "CERRAR_SIN_CORREGIR" to nada), centro.ana to setOf("GUARDAR_DATOS"), centro.administrativa to laOficina, centro.otraAdministrativa to laOficina)

        centro.haz("GUARDAR_DATOS", centro.ana, *datos())
        soloPueden(States.PRESENTACION, mapOf("PRESENTAR" to arrayOf("pdfSolicitudFirmada" to centro.fichero("solicitud*")), "CERRAR_SIN_CORREGIR" to nada), centro.ana to setOf("BACK", "PRESENTAR"), centro.administrativa to laOficina, centro.otraAdministrativa to laOficina)
    }

    /** Lo que se entregó en ventanilla ya está registrado: se escanea otra vez o se cierra, pero no se borra. */
    @Test
    fun devueltaEnPapel_noSePuedeBorrar() {
        centro.alta(papel = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        centro.haz("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva()))
        centro.haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "SUBSANAR", "textoSubsanacion" to "Falta un papel")
        soloPueden(States.ESCANEADO, mapOf("DELETE" to nada), centro.administrativa to setOf("CONTINUAR", "CERRAR_SIN_CORREGIR"), centro.otraAdministrativa to setOf("CERRAR_SIN_CORREGIR"))
    }

    @Test
    fun verificacion_soloLaOficinaDeSuCentro() {
        presentada()
        soloPueden(States.VERIFICACION, mapOf("VERIFICAR" to arrayOf("resultadoVerificacion" to "SUBSANAR", "textoSubsanacion" to "Falta un papel")), centro.administrativa to setOf("VERIFICAR"), centro.otraAdministrativa to setOf("VERIFICAR"))
    }

    /** El instructor también tiene acceso al expediente, pero no le toca. */
    @Test
    fun informe_soloElTutorElegidoYLaOficinaParaCambiarlo() {
        conTutor()
        val eventos = mapOf("INFORMAR" to arrayOf<Pair<String, Any?>>("opinion" to "Me parece muy bien"), "CEDER" to arrayOf<Pair<String, Any?>>("tutor" to centro.iris), "REASIGNAR" to arrayOf<Pair<String, Any?>>("tutor" to centro.iris))
        soloPueden(States.INFORME, eventos, centro.paco to setOf("INFORMAR", "CEDER"), centro.administrativa to setOf("REASIGNAR"), centro.otraAdministrativa to setOf("REASIGNAR"))
    }

    /** Mandar el propio nombre en la petición no convierte a nadie en tutor, ni siquiera en el botón con el que el tutor elige a otro. */
    @Test
    fun informe_quienDiceQueEsElTutor_no() {
        conTutor()
        assertTrue(centro.pulsa("INFORMAR", centro.eva, "opinion" to "Me parece muy bien", "tutor" to centro.eva).isNotEmpty())
        assertTrue(centro.pulsa("CEDER", centro.eva, "tutor" to centro.eva).isNotEmpty())
        assertTrue(centro.pulsa("REASIGNAR", centro.eva, "tutor" to centro.eva).isNotEmpty())
        assertEquals(centro.paco.id, expediente.tutor.id)
    }

    @Test
    fun firmaDelTutor_soloElYLaOficinaParaSeguir() {
        informada()
        val eventos = mapOf("BACK" to nada, "FIRMAR_INFORME" to arrayOf<Pair<String, Any?>>("pdfInformeFirmado" to centro.fichero("informe*")), "RETOMAR" to nada, "CAMBIAR_TUTOR" to arrayOf<Pair<String, Any?>>("tutor" to centro.iris))
        val laOficina = setOf("RETOMAR", "CAMBIAR_TUTOR")
        soloPueden(States.FIRMA_TUTOR, eventos, centro.paco to setOf("BACK", "FIRMAR_INFORME"), centro.administrativa to laOficina, centro.otraAdministrativa to laOficina)
    }

    /** La vicedirectora tiene el mismo perfil, pero no es jefa de estudios. */
    @Test
    fun resolucion_soloQuienTieneElCargo() {
        conElInforme()
        soloPueden(States.RESOLUCION, mapOf("RESOLVER" to denegada), centro.jefeDeEstudios to setOf("RESOLVER"), centro.otraJefa to setOf("RESOLVER"))
    }

    /** La otra jefa podría hacerla de nuevo, pero no firmar lo que ha escrito él. */
    @Test
    fun firmaDeLaJefatura_soloQuienLaEscribio() {
        resuelta(*denegada)
        soloPueden(States.FIRMA_JEFATURA, mapOf("BACK" to nada, "FIRMAR_RESOLUCION" to arrayOf("pdfResolucionFirmada" to centro.fichero("resolucion*"))), centro.jefeDeEstudios to setOf("BACK", "FIRMAR_RESOLUCION"), centro.otraJefa to setOf("BACK"))
    }

    /** Él la dejó sin firmar y la ha escrito de nuevo la otra jefa: la firma ella, no el primero que la escribió. */
    @Test
    fun firmaDeLaJefatura_siLaHaVueltoAEscribirOtra_laFirmaElla() {
        resuelta(*denegada).haz("BACK", centro.jefeDeEstudios).haz("RESOLVER", centro.otraJefa, *denegada)
        soloPueden(States.FIRMA_JEFATURA, mapOf("FIRMAR_RESOLUCION" to arrayOf("pdfResolucionFirmada" to centro.fichero("resolucion*"))), centro.otraJefa to setOf("BACK", "FIRMAR_RESOLUCION"), centro.jefeDeEstudios to setOf("BACK"))
    }

    /** Mientras un documento está en la bandeja de alguien no se puede hacer nada desde el expediente, ni siquiera él. */
    @Test
    fun enUnaBandeja_nadie() {
        aLaFirma(*concedida)
        soloPueden(States.FIRMA_SECRETARIO, emptyMap())
        centro.firmaEnSuBandeja()
        soloPueden(States.FIRMA_DIRECTOR, emptyMap())
    }

    @Test
    fun factura_soloElSolicitanteYLaOficinaCuandoVenceElPlazo() {
        esperandoLaFactura()
        val eventos = mapOf("APORTAR_FACTURA" to arrayOf<Pair<String, Any?>>("factura" to centro.fichero("factura")), "CERRAR_POR_PLAZO" to nada)
        soloPueden(States.FACTURA, eventos, centro.ana to setOf("APORTAR_FACTURA"))

        expediente.fechaConcesion = hoy.minusDays(11)
        soloPueden(States.FACTURA, eventos, centro.ana to setOf("APORTAR_FACTURA"), centro.administrativa to setOf("CERRAR_POR_PLAZO"), centro.otraAdministrativa to setOf("CERRAR_POR_PLAZO"))
    }

    @Test
    fun organismo_soloLaOficina() {
        conLaFactura()
        soloPueden(States.ORGANISMO, mapOf("INCORPORAR_RESPUESTA" to arrayOf("respuesta" to centro.fichero("respuesta"))), centro.administrativa to setOf("INCORPORAR_RESPUESTA"), centro.otraAdministrativa to setOf("INCORPORAR_RESPUESTA"))
    }

    /** Lo que decide qué ve cada uno en la pantalla. */
    @Test
    fun enPantalla_aQuienLeTocaYQuienEsDelCentro() {
        conTutor()

        assertEquals(mapOf("puedeInformar" to true, "puedeCeder" to true, "puedeReasignar" to false, "leToca" to true, "esDelCentro" to true), centro.enPantallaDe(centro.paco))
        assertEquals(mapOf("puedeInformar" to false, "puedeCeder" to false, "puedeReasignar" to true, "leToca" to false, "esDelCentro" to true), centro.enPantallaDe(centro.administrativa))
        assertEquals(mapOf("puedeInformar" to false, "puedeCeder" to false, "puedeReasignar" to false, "leToca" to false, "esDelCentro" to false), centro.enPantallaDe(centro.ana))
        assertEquals(mapOf("puedeInformar" to false, "puedeCeder" to false, "puedeReasignar" to false, "leToca" to false, "esDelCentro" to true), centro.enPantallaDe(centro.admin))
    }

    /** Con él sale en «Pendientes de mí». */
    @Test
    fun perfilEstado_elDeQuienTieneElTurno() {
        centro.alta()
        assertEquals(Profile.CREADOR, expediente.perfilEstado, "recién creado")
        presentada()
        assertEquals(Profile.TRAMITADOR, expediente.perfilEstado)
        conTutor()
        assertEquals(Profile.COLABORADOR, expediente.perfilEstado)
        conElInforme()
        assertEquals(Profile.AUDITOR, expediente.perfilEstado)
        esperandoLaFactura()
        assertEquals(Profile.CREADOR, expediente.perfilEstado)
    }

    /****************************************************************************/
    /******************************* Qué se exige *******************************/
    /****************************************************************************/

    private fun camposConQueja(evento: String, por: User, vararg datos: Pair<String, Any?>): Set<String> {
        val antes = centro.estado
        val quejas = centro.pulsa(evento, por, *datos)
        if (quejas.isNotEmpty()) {
            assertEquals(antes, centro.estado)
            assertEquals(emptyList<String>(), centro.hecho)
        }
        return quejas.map { it.substringBefore(':') }.toSet()
    }

    @Test
    fun obligatorios_enLaSolicitud() {
        centro.alta()
        assertEquals(setOf("fechaCompra"), camposConQueja("GUARDAR_DATOS", centro.ana))
        assertEquals(setOf("motivoUrgencia"), camposConQueja("GUARDAR_DATOS", centro.ana, *datos("urgente" to true)))
        assertEquals(setOf("motivoUrgencia"), camposConQueja("GUARDAR_DATOS", centro.ana, *datos("urgente" to true, "motivoUrgencia" to "corto")))
        assertEquals(emptySet<String>(), camposConQueja("GUARDAR_DATOS", centro.ana, "fechaCompra" to hoy.toString()))
    }

    /** Un adjunto que no es de los que se admiten no entra, aunque la pantalla deje elegirlo. */
    @Test
    fun adjunto_deOtroTipo_seRechaza() {
        centro.alta()
        assertEquals(setOf("presupuesto"), camposConQueja("GUARDAR_DATOS", centro.ana, *datos("presupuesto" to centro.fichero("presupuesto.txt"))))
        assertEquals(emptySet<String>(), camposConQueja("GUARDAR_DATOS", centro.ana, *datos()))
    }

    @Test
    fun dniDelInteresado_queNoExiste_seRechaza() {
        centro.alta(papel = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        assertEquals(setOf("personaInteresada.dni"), camposConQueja("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva("dni" to "87654321A"))))
        assertEquals(emptySet<String>(), camposConQueja("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva())))
    }

    @Test
    fun obligatorios_segunLoQueSeDecide() {
        conElInforme()
        val jefe = centro.jefeDeEstudios
        assertEquals(setOf("decision"), camposConQueja("RESOLVER", jefe))
        assertEquals(setOf("importe", "forma"), camposConQueja("RESOLVER", jefe, "decision" to "CONCEDER"))
        assertEquals(setOf("cuenta"), camposConQueja("RESOLVER", jefe, "decision" to "CONCEDER", "importe" to "10", "forma" to "TRANSFERENCIA"))
        assertEquals(setOf("importe"), camposConQueja("RESOLVER", jefe, "decision" to "CONCEDER", "importe" to "10.005", "forma" to "EFECTIVO"))
        assertEquals(setOf("importe"), camposConQueja("RESOLVER", jefe, "decision" to "CONCEDER", "importe" to "0.5", "forma" to "EFECTIVO"))
        assertEquals(setOf("motivoDenegacion"), camposConQueja("RESOLVER", jefe, "decision" to "DENEGAR"))
        assertEquals(setOf("motivoDevolucion"), camposConQueja("RESOLVER", jefe, "decision" to "DEVOLVER"))
        assertEquals(emptySet<String>(), camposConQueja("RESOLVER", jefe, *denegada))
    }

    @Test
    fun personaElegida_tieneQueSerDelCentroYDelTipoQueSeDice() {
        presentada()
        val elige = { tutor: User? -> camposConQueja("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "CORRECTO", "tutor" to tutor, "instructor" to centro.eva) }
        assertEquals(setOf("tutor"), elige(null))
        assertEquals(setOf("tutor"), elige(centro.berta))
        assertEquals(setOf("tutor"), elige(centro.profesorDeOtroCentro))
        assertEquals(emptySet<String>(), elige(centro.paco))
    }

    @Test
    fun personaElegida_sinDecirElTipo_tieneQueSerDelCentro() {
        val cualquiera = PersonaElegida(Ayuda::getTutor, "el tutor", tipo = null, cargo = null)
        val sirve = { quien: User -> cualquiera.sirve(centro.alta().expediente.also { it.tutor = quien }) }
        assertEquals(listOf(true, false), listOf(sirve(centro.berta), sirve(centro.profesorDeOtroCentro)))
    }

    @Test
    fun personaElegida_conUnCargo_loTieneQueTenerEnEseCentro() {
        val laJefatura = PersonaElegida(Ayuda::getTutor, "quien informa", tipo = null, cargo = CargoCodigo.JEFE_ESTUDIOS)
        val sirve = { quien: User -> laJefatura.sirve(centro.alta().expediente.also { it.tutor = quien }) }
        assertEquals(listOf(true, false, false), listOf(sirve(centro.jefeDeEstudios), sirve(centro.vicedirectora), sirve(centro.jefaDelOtroCentro)))
    }

    /** El botón se busca en el estado en el que está guardado, no en el que diga lo que llega del navegador. */
    @Test
    fun botonDeOtroEstado_noValeAunqueLoQueLlegaDigaQueEstaEnEl() {
        rellenada()
        val guardado = centro.copia().also { it.codeState = States.DATOS.code }
        val fallo = assertThrows(IllegalStateException::class.java) { Tramite.atiende("ENTRADA", "PRESENTAR", expediente, guardado, EventContext(expediente, null, expediente.uidEstado, mock(ModelServiceFactory::class.java))) }
        assertTrue("no dice qué hace PRESENTAR en ENTRADA/ENTRADA_DATOS" in fallo.message.orEmpty(), fallo.message)
    }

    /** Antes de firmar no hay nada presentado: un PDF sin firmar no cuela. */
    @Test
    fun firmaEnPantalla_conAutoFirma_elPdfTieneQueLlegarFirmado() {
        rellenada()
        assertEquals(setOf("pdfSolicitudFirmada"), camposConQueja("PRESENTAR", centro.ana))
        assertEquals(setOf("pdfSolicitudFirmada"), camposConQueja("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud")))
        assertEquals(emptySet<String>(), camposConQueja("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*")))
    }

    /** Con el certificado en el servidor se firma lo que hay guardado, no lo que mande el navegador, y la clave no se guarda. */
    @Test
    fun firmaEnPantalla_enElServidor_pideLaClaveYFirmaElBorrador() {
        rellenada()
        centro.firmaEnElServidor = true
        assertEquals(setOf("claveCertificado"), camposConQueja("PRESENTAR", centro.ana, "claveCertificado" to "mala"))

        centro.haz("PRESENTAR", centro.ana, "claveCertificado" to "buena", "pdfSolicitudFirmada" to centro.fichero("otra cosa*"))
        assertEquals("firma solicitud en firmaSolicitante", centro.hecho.first())
        assertEquals("solicitud*", expediente.pdfSolicitudFirmada.fileName)
        assertNull(expediente.claveCertificado)
    }

    /** Entre rellenarla y firmarla se ha pasado el plazo. */
    @Test
    fun alFirmar_seVuelveAComprobarLoQueSeRelleno() {
        centro.alta().haz("GUARDAR_DATOS", centro.ana, "fechaCompra" to hoy.minusDays(10).toString())
        expediente.fechaCompra = hoy.minusDays(11)

        assertEquals(setOf("fechaCompra"), camposConQueja("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*")))
    }

    @Test
    fun plazo_seCuentaDesdeQueSePresentoLaPrimeraVez() {
        centro.alta()
        assertEquals(setOf("fechaCompra"), camposConQueja("GUARDAR_DATOS", centro.ana, "fechaCompra" to hoy.minusDays(11).toString()))

        presentada()
        expediente.historialEstados.forEach { it.fecha = hoy.minusDays(5).atStartOfDay() }
        centro.haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "SUBSANAR", "textoSubsanacion" to "Falta un papel")
        assertEquals(setOf("fechaCompra"), camposConQueja("GUARDAR_DATOS", centro.ana, "fechaCompra" to hoy.minusDays(16).toString()))
        assertEquals(emptySet<String>(), camposConQueja("GUARDAR_DATOS", centro.ana, "fechaCompra" to hoy.minusDays(15).toString()))
    }

    /** Un trámite solo por la web y para uno mismo, aunque el asistente ofrezca otra cosa. */
    @Test
    fun alta_comoElTramiteNoAdmite_seRechaza() {
        val soloWeb = object : TramiteConSolicitud<Ayuda>(Ayuda::class.java, States, admitePapel = false, admiteRepresentacion = false) {}
        val alta = { papel: Boolean, representacion: Boolean ->
            val nuevo = Ayuda().also {
                it.tipoExpediente = centro.alta().expediente.tipoExpediente
                it.presentadoEnPapel = papel
                it.presentadoEnRepresentacion = representacion
            }
            EjecucionDelTramite(soloWeb.guion).empieza(InitialEventContext(nuevo, mock(ContextoTramitacion::class.java)))
        }

        assertThrows(BusinessException::class.java) { alta(true, false) }
        assertThrows(BusinessException::class.java) { alta(false, true) }
        assertDoesNotThrow { alta(false, false) }
    }

    @Test
    fun alta_deUnTramiteMalEscrito_seRechazaSinPonerNingunEstado() {
        val aMedias = object : TramiteConSolicitud<Ayuda>(Ayuda::class.java, States, admitePapel = false, admiteRepresentacion = false) {}
        val nuevo = Ayuda().also { it.tipoExpediente = centro.alta().expediente.tipoExpediente }

        val fallo = assertThrows(IllegalStateException::class.java) { aMedias.alta(InitialEventContext(nuevo, mock(ContextoTramitacion::class.java))) }

        assertTrue("Hay trámites mal escritos" in fallo.message!!, fallo.message)
        assertNull(nuevo.codePhase)
        assertNull(nuevo.codeState)
        assertNull(nuevo.perfilEstado)
    }

    /** La firma de un paso no vale para el siguiente, aunque los dos esperen la del mismo documento. */
    @Test
    fun firmaDeUnPasoAnterior_seRechaza() {
        aLaFirma(*concedida).firmaEnSuBandeja()
        val esperaba = centro.estado
        assertThrows(ValidationException::class.java) { centro.vuelveALlegarLaFirmaAnterior() }
        assertEquals(esperaba, centro.estado)
    }

    @Test
    fun loQueLaPantallaMarcaComoObligatorio() {
        centro.alta()
        assertEquals(listOf("fechaCompra"), centro.obligatoriosPara(centro.ana))
        assertEquals(emptyList<String>(), centro.obligatoriosPara(centro.berta))
    }

    private fun eva(vararg otros: Pair<String, Any?>) = mapOf("id" to INTERESADA, "nombre" to "Eva", "apellidos" to "Mota", "dni" to "87654321X", *otros)

    /** Lo que ha entregado alguien en ventanilla no puede quedar a nombre de nadie. */
    @Test
    fun enPapel_hayQueDecirDeQuienEs() {
        centro.alta(papel = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        assertEquals(setOf("personaInteresada.apellidos", "personaInteresada.nombre", "personaInteresada.dni"), camposConQueja("GUARDAR_DATOS", centro.administrativa, *datos()))

        centro.haz("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva()))
        assertEquals("Eva Mota 87654321X", expediente.personaSolicitante.quienEs())
    }

    @Test
    fun enPapelYEnRepresentacion_hayQueDecirDeQuienEsYQuienLaPresenta() {
        centro.alta(papel = true, enRepresentacion = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        assertEquals(setOf("personaSolicitante"), camposConQueja("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva())))
    }

    @Test
    fun enRepresentacion_deOtraPersona() {
        centro.alta(enRepresentacion = true)
        assertEquals(setOf("personaInteresada"), camposConQueja("GUARDAR_DATOS", centro.ana, *datos("personaInteresada" to eva("dni" to "12345678Z"))))

        centro.haz("GUARDAR_DATOS", centro.ana, *datos("personaInteresada" to eva()))
        assertEquals("Eva Mota 87654321X", expediente.personaInteresada.quienEs())
        assertEquals("Ana de Prueba 12345678Z", expediente.personaSolicitante.quienEs())
    }

    private fun Persona.quienEs() = "$nombre $apellidos $dni"

    /****************************************************************************/
    /************************* Lo que no se ha pedido ***************************/
    /****************************************************************************/

    @Test
    fun loQueNoSePide_noSeAceptaAunqueLlegue() {
        centro.alta()
        val colados = arrayOf("decision" to "CONCEDER", "importe" to "9999", "tutor" to centro.berta, "pdfResolucionFirmada" to centro.fichero("resolucion*"), "name" to "Otro nombre", "fechaConcesion" to hoy.toString(), "personaSolicitante" to mapOf("id" to SOLICITANTE, "nombre" to "Otra", "email" to "otra@mala"))
        centro.haz("GUARDAR_DATOS", centro.ana, *datos(*colados))

        assertEquals("Ayuda de Ana", expediente.name)
        assertEquals("Ana de Prueba 12345678Z", expediente.personaSolicitante.quienEs())
        assertEquals("ana@centro", expediente.personaSolicitante.email)
        assertEquals(BigDecimal.ZERO, expediente.importe)
        assertEquals(listOf(null, null, null, null), listOf(expediente.decision, expediente.tutor, expediente.pdfResolucionFirmada, expediente.fechaConcesion))
    }

    @Test
    fun loQueYaNoToca_seVacia() {
        centro.alta().haz("GUARDAR_DATOS", centro.ana, *datos("urgente" to false, "motivoUrgencia" to "Esto ya no hace falta"))
        assertNull(expediente.motivoUrgencia)

        conElInforme().haz("RESOLVER", centro.jefeDeEstudios, *concedida, "motivoDenegacion" to "Esto ya no hace falta")
        assertNull(expediente.motivoDenegacion)
        assertEquals(hoy, expediente.fechaConcesion)
    }

    /** El `prepara` de la rama de conceder no se hace al denegar. */
    @Test
    fun loQuePreparaUnaRama_soloSiSeVaPorElla() {
        resuelta(*denegada, "importe" to "50")

        assertNull(expediente.fechaConcesion)
        assertEquals(BigDecimal.ZERO, expediente.importe)
        assertEquals(Decision.DENEGAR, expediente.decision)
        assertEquals("No queda dinero", expediente.motivoDenegacion)
    }

    /****************************************************************************/
    /**************************** Qué pasa y en qué orden ***********************/
    /****************************************************************************/

    private fun exigeQueSeHagaYSeVayaA(estado: State, vararg hecho: String) {
        assertEquals(hecho.toList(), centro.hecho)
        assertEquals(estado, centro.estado)
    }

    @Test
    fun solicitud_seDibujaSeFirmaSeRegistraYSeMandaElResguardo() {
        centro.alta().haz("GUARDAR_DATOS", centro.ana, *datos())
        exigeQueSeHagaYSeVayaA(States.PRESENTACION, "dibuja solicitud")

        centro.haz("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*"))
        exigeQueSeHagaYSeVayaA(States.VERIFICACION, "registro de entrada: solicitud* con [presupuesto]", "correo a ana@centro: $RESGUARDO")
        assertEquals("solicitud*", expediente.pdfSolicitudFirmada.fileName)
        assertEquals(LA_FIRMA, expediente.fechaHoraPdfSolicitudFirmada)
        assertEquals("resguardo", expediente.pdfJustificanteRegistroEntrada.fileName)
        assertEquals(EL_REGISTRO, expediente.fechaHoraPdfJustificanteRegistroEntrada)
        assertNotNull(expediente.historialEstados.last().registroEntrada)
    }

    /** No se firma nada en la pantalla: vale el escaneado, y se registra al teclear los datos. */
    @Test
    fun solicitudEnPapel_seRegistraElEscaneado() {
        centro.alta(papel = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        exigeQueSeHagaYSeVayaA(States.DATOS)

        centro.haz("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva("email" to "eva@casa")))
        exigeQueSeHagaYSeVayaA(States.VERIFICACION, "dibuja solicitud", "registro de entrada: escaneado con [presupuesto]", "correo a eva@casa: $RESGUARDO")
        assertEquals(LA_SUBIDA, expediente.fechaHoraPdfSolicitudFirmada)
    }

    @Test
    fun subsanar_seLeExplicaYSeOlvidaAlVolverAPresentarla() {
        presentada().haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "SUBSANAR", "textoSubsanacion" to "Falta un papel", "tutor" to centro.paco)
        exigeQueSeHagaYSeVayaA(States.DATOS, "correo a ana@centro: $SUBSANACION")
        assertEquals("Falta un papel", expediente.textoSubsanacion)
        assertNull(expediente.tutor)
        assertEquals(setOf("GUARDAR_DATOS"), centro.botonesDe(centro.ana))

        centro.haz("GUARDAR_DATOS", centro.ana, *datos())
        assertEquals("Falta un papel", expediente.textoSubsanacion)
        assertEquals("resguardo", expediente.pdfJustificanteRegistroEntrada.fileName, "lo que ya presentó sigue registrado")
        assertEquals(hoy, expediente.fechaHoraPdfSolicitud.toLocalDate())

        centro.haz("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*"))
        assertNull(expediente.textoSubsanacion)
        assertNull(expediente.resultadoVerificacion)
        assertEquals("resguardo", expediente.pdfJustificanteRegistroEntrada.fileName)
    }

    @Test
    fun personasElegidas_empiezanAVerloYSeAvisaAQuienLeToca() {
        conTutor()
        exigeQueSeHagaYSeVayaA(States.INFORME, "da acceso a Paco como COLABORADOR", "da acceso a Eva como COLABORADOR", "correo a paco@centro: $LE_TOCA_A_USTED")
    }

    @Test
    fun cambiarDeTutor_elAnteriorDejaDeVerloYSePierdeLoSuyo() {
        informada()
        assertEquals("Me parece muy bien", expediente.opinion)

        centro.haz("CAMBIAR_TUTOR", centro.administrativa, "tutor" to centro.iris)
        exigeQueSeHagaYSeVayaA(States.INFORME, "quita acceso a Paco como COLABORADOR", "da acceso a Iris como COLABORADOR", "correo a iris@centro: $LE_TOCA_A_USTED")
        assertNull(expediente.opinion)
        assertNull(expediente.pdfInforme)
        assertEquals(setOf("INFORMAR", "CEDER"), centro.botonesDe(centro.iris))
        assertEquals(emptySet<String>(), centro.botonesDe(centro.paco))
    }

    /** Si no, el expediente no se podría borrar: su fila de acceso lo nombra. */
    @Test
    fun borrar_quitaElAccesoDeLosElegidos() {
        conTutor()
        centro.hecho.clear()
        EjecucionDelBoton(Tramite.guion, expediente, centro.copia(), EventContext(expediente, null, expediente.uidEstado, mock(ModelServiceFactory::class.java)), Quien.SOLICITANTE).quitaLosAccesos()
        assertTrue("quita acceso a Paco como COLABORADOR" in centro.hecho, centro.hecho.toString())
    }

    /** El propio tutor se lo pasa a otro: deja de verlo él. */
    @Test
    fun cederElInforme_elNuevoLoTieneYElAnteriorDejaDeVerlo() {
        conTutor().haz("CEDER", centro.paco, "tutor" to centro.iris)

        exigeQueSeHagaYSeVayaA(States.INFORME, "quita acceso a Paco como COLABORADOR", "da acceso a Iris como COLABORADOR", "correo a iris@centro: $LE_TOCA_A_USTED")
        assertEquals(setOf("INFORMAR", "CEDER"), centro.botonesDe(centro.iris))
        assertEquals(emptySet<String>(), centro.botonesDe(centro.paco))
    }

    @Test
    fun cambiarDeTutor_siElAnteriorTieneOtroPapel_loSigueViendo() {
        presentada().haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "CORRECTO", "tutor" to centro.paco, "instructor" to centro.paco)
        assertEquals(listOf("Paco"), centro.conAcceso)

        centro.haz("REASIGNAR", centro.administrativa, "tutor" to centro.iris)
        assertEquals(listOf("Paco", "Iris"), centro.conAcceso)
    }

    @Test
    fun cambiarDeTutor_porElMismo_noPierdeNada() {
        informada().haz("CAMBIAR_TUTOR", centro.administrativa, "tutor" to centro.paco)

        assertEquals("Me parece muy bien", expediente.opinion)
        assertEquals(listOf("Paco", "Eva"), centro.conAcceso)
    }

    /** Un informe se firma y se queda en la oficina: ni se registra ni se le dice nada al interesado. */
    @Test
    fun informe_loFirmaQuienLoEscribeYDespuesElInstructorEnSuBandeja() {
        informada()
        exigeQueSeHagaYSeVayaA(States.FIRMA_TUTOR, "dibuja informe")

        centro.haz("FIRMAR_INFORME", centro.paco, "pdfInformeFirmado" to centro.fichero("informe*"))
        exigeQueSeHagaYSeVayaA(States.FIRMA_INSTRUCTOR, "a firmar por Eva en firmaInstructor: [informe*]")

        centro.firmaEnSuBandeja()
        exigeQueSeHagaYSeVayaA(States.RESOLUCION)
        assertEquals("informe**", expediente.pdfInformeFirmado.fileName)
        assertNull(expediente.pdfInforme)
    }

    @Test
    fun atras_yRetomar_descartanElBorradorSinTocarLoEscrito() {
        informada().haz("BACK", centro.paco)
        exigeQueSeHagaYSeVayaA(States.INFORME)
        assertNull(expediente.pdfInforme)
        assertEquals("Me parece muy bien", expediente.opinion)

        informada().haz("RETOMAR", centro.administrativa)
        exigeQueSeHagaYSeVayaA(States.INFORME, "correo a paco@centro: $LE_TOCA_A_USTED")
        assertNull(expediente.pdfInforme)
    }

    @Test
    fun devolverAlTutor_seLeExplicaYSeOlvidaCuandoLoAtiende() {
        resuelta("decision" to "DEVOLVER", "motivoDevolucion" to "Explíquelo mejor")
        exigeQueSeHagaYSeVayaA(States.INFORME, "correo a paco@centro: $SE_LO_DEVUELVEN")
        assertEquals("Explíquelo mejor", expediente.motivoDevolucion)

        centro.haz("INFORMAR", centro.paco, "opinion" to "Ahora lo explico mejor").haz("FIRMAR_INFORME", centro.paco, "pdfInformeFirmado" to centro.fichero("informe*"))
        assertNull(expediente.motivoDevolucion)
        assertNull(expediente.decision)
    }

    /** El informe nuevo no puede quedar a la vista con la firma del que se devolvió. */
    @Test
    fun informeDevuelto_alEscribirloDeNuevoYaNoEstaElFirmado() {
        resuelta("decision" to "DEVOLVER", "motivoDevolucion" to "Explíquelo mejor")
        assertEquals("informe**", expediente.pdfInformeFirmado.fileName)

        centro.haz("INFORMAR", centro.paco, "opinion" to "Ahora lo explico mejor")
        assertNull(expediente.pdfInformeFirmado)
        assertEquals("informe", expediente.pdfInforme.fileName)
    }

    /** Al conceder firman los tres, cada uno en su sitio; y solo cuando ha firmado el último se registra y se notifica. */
    @Test
    fun conceder_firmanTresYSeNotificaAlFinal() {
        resuelta(*concedida)
        exigeQueSeHagaYSeVayaA(States.FIRMA_JEFATURA, "dibuja resolucion")

        centro.haz("FIRMAR_RESOLUCION", centro.jefeDeEstudios, "pdfResolucionFirmada" to centro.fichero("resolucion*"))
        exigeQueSeHagaYSeVayaA(States.FIRMA_SECRETARIO, "a firmar por Simón en firmaSecretario: [resolucion*]")
        assertEquals("Firmar la resolución del expediente ${expediente.numeroExpediente}: Ayuda de Ana", centro.motivoDeLaFirma)

        centro.firmaEnSuBandeja()
        exigeQueSeHagaYSeVayaA(States.FIRMA_DIRECTOR, "a firmar por David en firmaDirector: [resolucion**]")
        assertNull(expediente.pdfResolucionFirmada)

        centro.firmaEnSuBandeja()
        exigeQueSeHagaYSeVayaA(States.FACTURA, "registro de salida: resolucion*** con [presupuesto]", "correo a ana@centro: $NOTIFICACION", "correo a ana@centro: $LE_TOCA_A_USTED")
        assertEquals("resolucion***", expediente.pdfResolucionFirmada.fileName)
        assertEquals("resolucion*** registrado", expediente.pdfResolucionFirmadaRegistroSalida.fileName)
        assertEquals(LA_FIRMA, expediente.fechaHoraPdfResolucionFirmada)
        assertEquals(EL_REGISTRO, expediente.fechaHoraPdfResolucionFirmadaRegistroSalida)
        assertNull(expediente.pdfResolucion)
        assertNotNull(expediente.historialEstados.last().registroSalida)
    }

    /** En papel el turno es de la oficina, que lo registró: al interesado se le notifica la resolución, pero no se le pide nada. */
    @Test
    fun conceder_enPapel_alInteresadoNoSeLeDiceQueLeToca() {
        centro.alta(papel = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        centro.haz("GUARDAR_DATOS", centro.administrativa, *datos("personaInteresada" to eva("email" to "eva@casa")))
        centro.haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "CORRECTO", "tutor" to centro.paco, "instructor" to centro.eva)
        centro.haz("INFORMAR", centro.paco, "opinion" to "Me parece muy bien")
        centro.haz("FIRMAR_INFORME", centro.paco, "pdfInformeFirmado" to centro.fichero("informe*")).firmaEnSuBandeja()
        centro.haz("RESOLVER", centro.jefeDeEstudios, *concedida)
        centro.haz("FIRMAR_RESOLUCION", centro.jefeDeEstudios, "pdfResolucionFirmada" to centro.fichero("resolucion*")).firmaEnSuBandeja().firmaEnSuBandeja()
        exigeQueSeHagaYSeVayaA(States.FACTURA, "registro de salida: resolucion*** con [presupuesto]", "correo a eva@casa: $NOTIFICACION")
    }

    /** Se sabe antes de que firme el primero, no cuando ya han firmado dos. */
    @Test
    fun resolver_sinDirectorQueFirme_noEmpiezaLaFirma() {
        conElInforme()
        centro.director.centroUsuarios.forEach { it.centroUsuarioCargo = mutableListOf() }
        assertThrows(NoSuchElementException::class.java) { centro.haz("RESOLVER", centro.jefeDeEstudios, *concedida) }
    }

    /** Al denegar el secretario no firma. Se cierra y los profesores dejan de verlo. */
    @Test
    fun denegar_soloFirmaElDirectorYSeCierra() {
        aLaFirma(*denegada)
        exigeQueSeHagaYSeVayaA(States.FIRMA_DIRECTOR, "a firmar por David en firmaDirector: [resolucion*]")

        centro.firmaEnSuBandeja()
        exigeQueSeHagaYSeVayaA(States.DENEGADA, "registro de salida: resolucion** con [presupuesto]", "correo a ana@centro: $NOTIFICACION", "quita acceso a Paco como COLABORADOR", "quita acceso a Eva como COLABORADOR")
        assertEquals(emptyList<String>(), centro.conAcceso)
        assertEquals("No queda dinero", expediente.motivoDenegacion)
    }

    @Test
    fun unFirmanteSeNiega_seDescartaYVuelveAQuienLaEscribio() {
        aLaFirma(*concedida).seNiegaAFirmar("Está mal sumado")

        exigeQueSeHagaYSeVayaA(States.RESOLUCION, "nota: Rechazo firmar la resolución: Está mal sumado")
        assertNull(expediente.pdfResolucion)
        assertNull(expediente.pdfResolucionFirmada)
    }

    /** La factura la firma la tienda: se registra tal cual, y al interesado le llega su resguardo. */
    @Test
    fun factura_seRegistraDeEntradaSinFirma() {
        conLaFactura()
        exigeQueSeHagaYSeVayaA(States.ORGANISMO, "registro de entrada: factura con []", "correo a ana@centro: $RESGUARDO")
        assertEquals("factura", expediente.pdfFactura.fileName)
        assertEquals("resguardo", expediente.pdfFacturaRegistrado.fileName)
    }

    /** Lo que llega de fuera no se registra, solo se avisa; detrás va el certificado, que se firma en el acto y no se manda porque se recoge. */
    @Test
    fun respuestaDelOrganismo_seAvisaYSeEmiteElCertificado() {
        conLaFactura().haz("INCORPORAR_RESPUESTA", centro.administrativa, "respuesta" to centro.fichero("respuesta"))

        exigeQueSeHagaYSeVayaA(
            States.CONCEDIDA,
            "correo a ana@centro: Hay novedades en su expediente",
            "dibuja certificado",
            "certificado del SECRETARIO",
            "firma certificado en firmaSecretario",
            "registro de salida: certificado* con []",
            "quita acceso a Paco como COLABORADOR",
            "quita acceso a Eva como COLABORADOR",
        )
    }

    @Test
    fun cierreSinDocumento_seAvisaYSeQuitanLosAccesos() {
        esperandoLaFactura()
        expediente.fechaConcesion = hoy.minusDays(11)
        centro.haz("CERRAR_POR_PLAZO", centro.administrativa)

        exigeQueSeHagaYSeVayaA(States.SIN_FACTURA, "correo a ana@centro: Ayuda cerrada", "quita acceso a Paco como COLABORADOR", "quita acceso a Eva como COLABORADOR")
    }

    /** En representación se escribe a quien la presentó, que es quien puede abrir el expediente. */
    @Test
    fun cierreSinDocumento_enRepresentacion_seAvisaAQuienLaPresento() {
        centro.alta(enRepresentacion = true).haz("GUARDAR_DATOS", centro.ana, *datos("personaInteresada" to eva("email" to "eva@casa")))
        centro.haz("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*"))
        centro.haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "CORRECTO", "tutor" to centro.paco, "instructor" to centro.eva)
        centro.haz("INFORMAR", centro.paco, "opinion" to "Me parece muy bien").haz("FIRMAR_INFORME", centro.paco, "pdfInformeFirmado" to centro.fichero("informe*")).firmaEnSuBandeja()
        centro.haz("RESOLVER", centro.jefeDeEstudios, *concedida).haz("FIRMAR_RESOLUCION", centro.jefeDeEstudios, "pdfResolucionFirmada" to centro.fichero("resolucion*")).firmaEnSuBandeja().firmaEnSuBandeja()
        expediente.fechaConcesion = hoy.minusDays(11)
        centro.haz("CERRAR_POR_PLAZO", centro.administrativa)

        assertEquals("correo a ana@centro: Ayuda cerrada", centro.hecho.first())
    }

    @Test
    fun borrar_soloAntesDePresentarla() {
        centro.alta().haz("DELETE", centro.ana)
        assertEquals(listOf("borra el expediente"), centro.hecho)

        presentada().haz("VERIFICAR", centro.administrativa, "resultadoVerificacion" to "SUBSANAR", "textoSubsanacion" to "Falta un papel")
        assertTrue(centro.pulsa("DELETE", centro.ana).isNotEmpty())
        assertEquals(emptyList<String>(), centro.hecho)
    }

    private companion object {
        const val RESGUARDO = "Registro de entrada E1"
        const val SUBSANACION = "Tiene que subsanar su solicitud"
        const val NOTIFICACION = "Registro de salida S1"
        const val LE_TOCA_A_USTED = "Tiene un trámite pendiente"
        const val SE_LO_DEVUELVEN = "Le han devuelto un trámite"
    }
}

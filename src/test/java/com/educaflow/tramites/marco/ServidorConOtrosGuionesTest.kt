package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.vocabulario.hoy
import com.educaflow.tramites.marco.guion.Documento
import com.axelor.auth.db.User
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.bloques.BloqueDeBoton
import com.educaflow.tramites.marco.bloques.BloqueDeDocumento
import com.educaflow.tramites.marco.bloques.BloqueDeEstado
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.Ayuda.Decision
import com.educaflow.tramites.marco.prueba.Ayuda.Forma
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.nunca
import com.educaflow.tramites.marco.vocabulario.siempre
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.reflect.KFunction1
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Una solicitud que al presentarla va derecha a la jefatura de estudios. Lo demás lo pone cada caso, con los estados y los eventos del trámite de prueba. */
internal class OtroGuion(detras: Boolean = false, demas: OtroGuion.(Documento<Ayuda>) -> Unit) : TramiteConSolicitud<Ayuda>(Ayuda::class.java, States, admitePapel = true, admiteRepresentacion = false) {
    val tutor = persona(Ayuda::getTutor, "el tutor", tipo = TipoUsuarioCodigo.PROFESOR)

    init {
        demas(faseDeEntrada("solicitud.xml", alFinalDelPdf = if (detras) Ayuda::getPresupuesto else null, pide = { interesado(); campo(Ayuda::getFechaCompra); adjunto(Ayuda::getPresupuesto, obligatorio = nunca) }, alPresentarla = { vaA(States.RESOLUCION) }))
    }

    /** Del centro. La plantilla lleva dentro la opinión de quien resuelve. */
    fun conLaOpinion(interno: Boolean, circuito: BloqueDeDocumento<Ayuda>.() -> Unit) = if (interno) documentoInterno(Ayuda::getPdfInforme, "el informe", "con-opinion.xml", circuito) else documentoConRegistroDeSalida(Ayuda::getPdfCertificado, "el certificado", "con-opinion.xml", circuito = circuito)

    /** Lo que ha entregado ya firmado. */
    fun escrito(plantilla: String? = null, fichero: KFunction1<Ayuda, MetaFile?>? = Ayuda::getFactura) = documentoConRegistroDeEntrada(Ayuda::getPdfFactura, "el escrito", plantilla, fichero) {
        noLoFirmaNadie("viene firmado en papel")
        alCompletarse { vaA(States.ORGANISMO) }
    }

    fun conPanel(nombre: String) = panelesDeDatos(nombre)

    // Los de aquí abajo son `protected` en el guion.
    fun enEl(estado: State, turno: Quien<Ayuda>, botones: BloqueDeEstado<Ayuda>.() -> Unit) = en(estado, turno, botones = botones)

    fun resuelve(soloSi: Condicion<Ayuda> = siempre, accion: BloqueDeBoton<Ayuda>.() -> Destino<Ayuda>) = enEl(States.RESOLUCION, Quien.JEFATURA_ESTUDIOS) { boton("RESOLVER", "Resolver", soloSi = soloSi, accion = accion) }

    fun resolucion(circuito: BloqueDeDocumento<Ayuda>.() -> Unit) = documentoConRegistroDeSalida(Ayuda::getPdfResolucion, "la resolución", "resolucion.xml", circuito = circuito)

    fun alegacion(circuito: BloqueDeDocumento<Ayuda>.() -> Unit) = documentoConRegistroDeEntrada(Ayuda::getPdfCertificado, "la alegación", "alegacion.xml", circuito = circuito)
}

/** Lo mismo que [ServidorTest], con lo que el trámite de prueba no tiene. Lo esperado también está escrito a mano. */
class ServidorConOtrosGuionesTest {

    private lateinit var centro: CentroDePrueba
    private val expediente get() = centro.expediente
    private val hoy = LocalDate.now()

    @AfterEach
    fun cierra() = centro.close()

    private fun abre(guion: OtroGuion) {
        if (::centro.isInitialized) centro.close()
        centro = CentroDePrueba(guion)
    }

    private fun presentada(guion: OtroGuion) {
        abre(guion)
        centro.alta().haz("GUARDAR_DATOS", centro.ana, "fechaCompra" to hoy.toString(), "presupuesto" to centro.fichero("presupuesto"))
        centro.haz("PRESENTAR", centro.ana, "pdfSolicitudFirmada" to centro.fichero("solicitud*"))
    }

    private fun presentadaEnPapel(guion: OtroGuion) {
        abre(guion)
        centro.alta(papel = true).haz("CONTINUAR", centro.administrativa, "pdfSolicitudFirmada" to centro.fichero("escaneado"))
        val eva = mapOf("id" to CentroDePrueba.INTERESADA, "nombre" to "Eva", "apellidos" to "Mota", "dni" to "87654321X", "email" to "eva@casa")
        centro.haz("GUARDAR_DATOS", centro.administrativa, "fechaCompra" to hoy.toString(), "presupuesto" to centro.fichero("presupuesto"), "personaInteresada" to eva)
    }

    private fun quejasAlResolver(vararg datos: Pair<String, Any?>) = centro.pulsa("RESOLVER", centro.jefeDeEstudios, *datos)

    private fun camposConQueja(vararg datos: Pair<String, Any?>) = quejasAlResolver(*datos).map { it.substringBefore(':') }.toSet()

    /****************************************************************************/
    /******************************** Se exige **********************************/
    /****************************************************************************/

    /** Dejándolo a medio firmar no se salta el plazo. */
    @Test
    fun plazoQueVenceEntreEscribirloYFirmarlo_noSePuedeFirmar() {
        presentada(OtroGuion {
            val resolucion = resolucion {
                firmaQuienPulsaElBoton(recuadroDeFirma = "firmaJefatura", estadoDeEspera = States.FIRMA_JEFATURA, evento = "FIRMAR_RESOLUCION")
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            resuelve(soloSi = cuando("no han pasado diez días") { it.fechaCompra >= hoy().minusDays(10) }) { emite(resolucion) }
        })
        centro.haz("RESOLVER", centro.jefeDeEstudios)
        val firma = { centro.pulsa("FIRMAR_RESOLUCION", centro.jefeDeEstudios, "pdfResolucionFirmada" to centro.fichero("resolucion*")) }

        expediente.fechaCompra = hoy.minusDays(11)
        assertEquals(listOf("Ahora no se puede hacer «Resolver» en este expediente"), firma())
        assertEquals(States.FIRMA_JEFATURA, centro.estado)

        expediente.fechaCompra = hoy.minusDays(10)
        assertEquals(emptyList<String>(), firma())
        assertEquals(States.CONCEDIDA, centro.estado)
    }

    /** La cuenta solo hace falta si es urgente **y** por transferencia. */
    @Test
    fun unaCondicionDentroDeOtra_tienenQueCumplirseLasDos() {
        presentada(OtroGuion {
            resuelve {
                pide {
                    campo(Ayuda::getUrgente)
                    campo(Ayuda::getForma)
                    soloSi(cuando(Ayuda::getUrgente)) { soloSi(cuando(Ayuda::getForma, Forma.TRANSFERENCIA)) { campo(Ayuda::getCuenta) } }
                }
                vaA(States.ORGANISMO)
            }
        })

        assertEquals(setOf("cuenta"), camposConQueja("urgente" to true, "forma" to "TRANSFERENCIA"))
        assertEquals(emptySet<String>(), camposConQueja("urgente" to false, "forma" to "TRANSFERENCIA", "cuenta" to "no toca"))
        assertNull(expediente.cuenta)
    }

    @Test
    fun loQueSePideEnDosRamas_noSePierdeEnNinguna() = listOf("CONCEDER", "DENEGAR").forEach { decision ->
        presentada(OtroGuion {
            resuelve {
                pideYDecide(Ayuda::getDecision) {
                    if (it != Decision.DEVOLVER) pide { texto(Ayuda::getOpinion) }
                    vaA(States.ORGANISMO)
                }
            }
        })
        assertEquals(setOf("opinion"), camposConQueja("decision" to decision))

        centro.haz("RESOLVER", centro.jefeDeEstudios, "decision" to decision, "opinion" to "Me parece muy bien")
        assertEquals("Me parece muy bien", expediente.opinion)
    }

    @Test
    fun unCero_esUnaRespuestaSiSeAdmite() {
        presentada(OtroGuion { resuelve { pide { campo(Ayuda::getImporte, MinValue(BigDecimal.ZERO)) }; vaA(States.ORGANISMO) } })

        assertEquals(setOf("importe"), camposConQueja("importe" to "-1"))
        assertEquals(emptySet<String>(), camposConQueja("importe" to "0"))
    }

    /** Si no, sería la base de datos la que se quejara. */
    @Test
    fun unTextoCorto_conMasLetrasDeLasQueCaben() {
        presentada(OtroGuion { resuelve { pide { campo(Ayuda::getCuenta) }; vaA(States.ORGANISMO) } })

        assertEquals(setOf("cuenta"), camposConQueja("cuenta" to "9".repeat(256)))
        assertEquals(emptySet<String>(), camposConQueja("cuenta" to "9".repeat(255)))
    }

    /****************************************************************************/
    /********************************* Accesos **********************************/
    /****************************************************************************/

    /** La primera vez se elige a un tutor; la segunda se decide algo en lo que ya no pinta nada. */
    @Test
    fun unaDecisionNuevaQueNoNecesitaALaPersona_leQuitaElAcceso() {
        presentada(OtroGuion {
            resuelve {
                pideYDecide(Ayuda::getDecision) {
                    if (it == Decision.CONCEDER) pide { elige(tutor) }
                    if (it == Decision.CONCEDER) vaA(States.INFORME) else vaA(States.ORGANISMO)
                }
            }
            enEl(States.INFORME, tutor) { boton("INFORMAR", "Informar") { vaA(States.RESOLUCION) } }
        })
        centro.haz("RESOLVER", centro.jefeDeEstudios, "decision" to "CONCEDER", "tutor" to centro.paco).haz("INFORMAR", centro.paco)
        assertEquals(listOf("Paco"), centro.conAcceso)

        centro.haz("RESOLVER", centro.jefeDeEstudios, "decision" to "DENEGAR")
        assertEquals(emptyList<String>(), centro.conAcceso)
        assertNull(expediente.tutor)
    }

    /****************************************************************************/
    /********************************** Firmas **********************************/
    /****************************************************************************/

    @Test
    fun siSeNieganAFirmar_vuelveADondeDiceElDocumento() {
        presentada(OtroGuion {
            val resolucion = resolucion {
                firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.FIRMA_DIRECTOR)
                siLoRechazanVuelveA(States.ORGANISMO)
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            resuelve { emite(resolucion) }
        })
        centro.haz("RESOLVER", centro.jefeDeEstudios).seNiegaAFirmar("Está mal sumado")

        assertEquals(States.ORGANISMO, centro.estado)
        assertNull(expediente.pdfResolucion)
    }

    private fun conAlegacion() = OtroGuion {
        val alegacion = alegacion {
            firmaQuienPulsaElBoton(recuadroDeFirma = "firmaSolicitante", estadoDeEspera = States.FIRMA_TUTOR, evento = "FIRMAR_INFORME")
            alFinalDelPdf(Ayuda::getFactura)
            alCompletarse { vaA(States.ORGANISMO) }
        }
        resuelve { vaA(States.INFORME) }
        enEl(States.INFORME, Quien.SOLICITANTE) { boton("INFORMAR", "Alegar") { pide { adjunto(Ayuda::getFactura) }; emite(alegacion) } }
    }

    /** Lo que se entrega en ventanilla después de la solicitud también va firmado a mano: se adjunta escaneado, y sin él no se sigue. */
    @Test
    fun alegacionEnPapel_seExigeElEscaneadoYQueSeaUnPdf() {
        presentadaEnPapel(conAlegacion())
        centro.haz("RESOLVER", centro.jefeDeEstudios).haz("INFORMAR", centro.administrativa, "factura" to centro.fichero("factura"))
        val adjunta = { fichero: String? -> centro.pulsa("FIRMAR_INFORME", centro.administrativa, "pdfCertificadoFirmado" to fichero?.let(centro::fichero)).map { it.substringBefore(':') } }

        assertEquals(listOf("pdfCertificadoFirmado"), adjunta(null))
        assertEquals(listOf("pdfCertificadoFirmado"), adjunta("escaneado.txt"))
        assertEquals(emptyList<String>(), adjunta("escaneada la alegación"))
        assertEquals("registro de entrada: escaneada la alegación con [factura]", centro.hecho.first())
    }

    @Test
    fun alegacionPorLaWeb_loDeDetrasVaDentroDelPdfYSeFirmaConEl() {
        presentada(conAlegacion())
        centro.haz("RESOLVER", centro.jefeDeEstudios).haz("INFORMAR", centro.ana, "factura" to centro.fichero("factura"))
        assertEquals("alegacion+factura", expediente.pdfCertificado.fileName)

        centro.haz("FIRMAR_INFORME", centro.ana, "pdfCertificadoFirmado" to centro.fichero("alegacion+factura*"))
        assertEquals("registro de entrada: alegacion+factura* con []", centro.hecho.first())
    }

    /** En el escaneado no está lo que en la web va detrás: si no se registra como anexo, se pierde. */
    @Test
    fun solicitudEnPapel_loDeDetrasSeRegistraComoAnexo() {
        presentadaEnPapel(OtroGuion(detras = true) { resuelve { vaA(States.ORGANISMO) } })

        assertTrue("registro de entrada: escaneado con [presupuesto]" in centro.hecho, centro.hecho.toString())
    }

    /** El escaneado que hay es el de la vez anterior: hay que adjuntar el nuevo. */
    @Test
    fun alegacionEnPapel_laSegundaVezNoValeElEscaneadoDeLaPrimera() {
        presentadaEnPapel(OtroGuion {
            val alegacion = alegacion {
                firmaQuienPulsaElBoton(recuadroDeFirma = "firmaSolicitante", estadoDeEspera = States.FIRMA_TUTOR, evento = "FIRMAR_INFORME")
                alCompletarse { vaA(States.RESOLUCION) }
            }
            resuelve { vaA(States.INFORME) }
            enEl(States.INFORME, Quien.SOLICITANTE) { boton("INFORMAR", "Alegar") { emite(alegacion) } }
        })
        centro.haz("RESOLVER", centro.jefeDeEstudios).haz("INFORMAR", centro.administrativa).haz("FIRMAR_INFORME", centro.administrativa, "pdfCertificadoFirmado" to centro.fichero("la primera"))
        assertEquals(States.RESOLUCION, centro.estado)

        centro.haz("RESOLVER", centro.jefeDeEstudios).haz("INFORMAR", centro.administrativa)
        assertEquals(States.FIRMA_TUTOR, centro.estado)
        assertEquals(1, centro.pulsa("FIRMAR_INFORME", centro.administrativa).size)
        centro.haz("FIRMAR_INFORME", centro.administrativa, "pdfCertificadoFirmado" to centro.fichero("la segunda"))
        assertEquals("registro de entrada: la segunda con []", centro.hecho.first())
    }

    /** Un escrito que llega firmado en papel: lo registra cualquiera de la oficina, no solo quien registró la solicitud, y nadie más. */
    @Test
    fun escritoEnPapel_loRegistraLaOficinaYNadieMas() {
        presentadaEnPapel(OtroGuion {
            val escrito = escrito()
            resuelve { vaA(States.FACTURA) }
            enEl(States.FACTURA, Quien.UNIDAD_TRAMITADORA) { boton("APORTAR_FACTURA", "Registrar el escrito", soloSi = cuando(Ayuda::getPresentadoEnPapel)) { pide { adjunto(Ayuda::getFactura) }; emite(escrito) } }
        })
        centro.haz("RESOLVER", centro.jefeDeEstudios)
        val registra = { quien: User, fichero: String? -> centro.pulsa("APORTAR_FACTURA", quien, "factura" to fichero?.let(centro::fichero)) }

        val pueden = setOf(centro.administrativa, centro.otraAdministrativa)
        (centro.todos - pueden).forEach { nadie ->
            assertTrue(registra(nadie, "escrito").isNotEmpty(), "${nadie.nombre} no lo puede registrar")
            assertEquals(States.FACTURA, centro.estado)
            assertEquals(emptyList<String>(), centro.hecho)
            assertFalse("APORTAR_FACTURA" in centro.botonesDe(nadie), "a ${nadie.nombre} no le sale")
        }
        assertEquals(listOf("factura"), registra(centro.otraAdministrativa, null).map { it.substringBefore(':') })
        assertEquals(listOf("factura"), registra(centro.otraAdministrativa, "escrito.txt").map { it.substringBefore(':') })

        assertEquals(emptyList<String>(), registra(centro.otraAdministrativa, "escrito"))
        assertEquals("registro de entrada: escrito con []", centro.hecho.first())
        assertEquals(States.ORGANISMO, centro.estado)
    }

    /****************************************************************************/
    /********************************** Avisos **********************************/
    /****************************************************************************/

    private fun queAvisa(a: CargoCodigo?) = OtroGuion {
        resuelve {
            pide { texto(Ayuda::getMotivoDenegacion) }
            cierraSinDocumento(States.DENEGADA, "x", avisando = Aviso("Ayuda denegada", "No se le concede por esto:", motivo = Ayuda::getMotivoDenegacion, paraElCargo = a))
        }
    }

    @Test
    fun aviso_conElMotivoQueSeAcabaDeEscribir() {
        presentada(queAvisa(a = null))
        centro.haz("RESOLVER", centro.jefeDeEstudios, "motivoDenegacion" to "No queda dinero")

        assertEquals(listOf("correo a ana@centro: Ayuda denegada"), centro.hecho)
        assertTrue("No se le concede por esto:\n\nNo queda dinero" in centro.textos.last(), centro.textos.last())
    }

    /** A los dos jefes de estudios de este centro, y a la del otro no. */
    @Test
    fun aviso_aUnCargo_leLlegaATodosLosQueLoTienen() {
        presentada(queAvisa(a = CargoCodigo.JEFE_ESTUDIOS))
        centro.haz("RESOLVER", centro.jefeDeEstudios, "motivoDenegacion" to "No queda dinero")

        assertEquals(listOf("correo a jaime@centro: Ayuda denegada", "correo a julia@centro: Ayuda denegada"), centro.hecho)
        assertTrue("Es el expediente ${expediente.numeroExpediente}, «${expediente.name}»." in centro.textos.last(), centro.textos.last())
    }

    /** Basta con que le llegue a uno. */
    @Test
    fun aviso_aUnCargoSinCorreoNiTelefono_quedaEnLasNotas() {
        presentada(queAvisa(a = CargoCodigo.JEFE_ESTUDIOS))
        centro.jefeDeEstudios.apply { email = null; telefono = " " }
        centro.otraJefa.apply { email = ""; telefono = null }
        val antes = centro.copia()
        centro.haz("RESOLVER", centro.jefeDeEstudios, "motivoDenegacion" to "No queda dinero")
        assertEquals(listOf("nota: No se ha avisado a la jefatura de estudios: no tiene correo ni teléfono en la aplicación"), centro.hecho)

        centro.expediente = antes
        centro.otraJefa.email = "julia@centro"
        centro.haz("RESOLVER", centro.jefeDeEstudios, "motivoDenegacion" to "No queda dinero")
        assertEquals(listOf("correo a julia@centro: Ayuda denegada"), centro.hecho)
    }

    /** No es motivo para no poder cerrarlo. */
    @Test
    fun aviso_aUnCargoQueNoTieneNadie_quedaEnLasNotas() {
        presentada(queAvisa(a = CargoCodigo.VICESECRETARIO))
        centro.haz("RESOLVER", centro.jefeDeEstudios, "motivoDenegacion" to "No queda dinero")

        assertEquals(listOf("nota: No se ha avisado al vicesecretario: en el centro no hay nadie con ese cargo"), centro.hecho)
        assertEquals(States.DENEGADA, centro.estado)
    }

    /****************************************************************************/
    /******************** Lo que el generador avisó con un OJO ******************/
    /****************************************************************************/

    /** Se rechaza con un mensaje que se entiende, y no se queda nada a medias. */
    private fun exigeQueNoSePuedaSeguir(porque: String, guion: OtroGuion, datos: () -> Pair<String, Any?>) {
        presentada(guion)
        val numero = expediente.numeroExpediente
        assertEquals(listOf("No se puede seguir con el expediente $numero: $porque. Avise a quien administra la secretaría virtual"), quejasAlResolver(datos()))
        assertEquals(States.RESOLUCION, centro.estado)
    }

    @Test
    fun loQueNoEstabaPrevisto_seDiceQueFalta() {
        val leTocaA = { prepara: (Ayuda) -> Unit ->
            OtroGuion {
                resuelve { pide { elige(tutor) }; prepara(prepara); vaA(States.INFORME) }
                enEl(States.INFORME, tutor) { boton("INFORMAR", "Informar") { vaA(States.RESOLUCION) } }
            }
        }
        val conHuecoEntreLasFirmas = OtroGuion {
            val resolucion = resolucion {
                firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.FIRMA_SECRETARIO, soloSi = cuando("menos de 600") { it.importe < BigDecimal(600) })
                firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.FIRMA_DIRECTOR, soloSi = cuando("más de 600") { it.importe > BigDecimal(600) })
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            resuelve { pide { campo(Ayuda::getImporte) }; emite(resolucion) }
        }
        val conRamaImposible = OtroGuion { resuelve { prepara { it.decision = Decision.DEVOLVER }; segun(Ayuda::getDecision) { if (it == Decision.DEVOLVER) aquiNoSeLlega() else vaA(States.ORGANISMO) } } }

        exigeQueNoSePuedaSeguir("falta por elegir el tutor", leTocaA { it.tutor = null }) { "tutor" to centro.paco }
        exigeQueNoSePuedaSeguir("no le toca a nadie firmar la resolución", conHuecoEntreLasFirmas) { "importe" to "600" }
        exigeQueNoSePuedaSeguir("se ha llegado a algo que no estaba previsto", conRamaImposible) { "decision" to null }
    }
}

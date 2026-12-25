package com.educaflow.tramites.marco

import com.educaflow.base.infrastructure.validation.rules.Lambda
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.TipoResolucionAnulacionMatriculaCicloFormativoV1
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.States as DePrueba
import java.nio.file.Files
import java.nio.file.Path
import kotlin.reflect.KFunction1
import com.axelor.meta.db.MetaFile
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1 as Expediente

/** Cada test escribe el mismo guion con un solo error. Usa los estados y los PDF de un trámite de verdad. */
class RepasoTest {

    private class Cambios(
        val alAceptar: Accion<Expediente>.(Documento<Expediente>) -> Destino<Expediente> = { emite(it) },
        val finalDeAceptar: State = States.Cierre.ACEPTADA,
        val finalDeRechazar: State = States.Cierre.RECHAZADA,
        val turno: Quien<ExpedienteResoluble> = Quien.UNIDAD_TRAMITADORA,
        val hueco: String = "firmaDirector",
        val completo: Boolean = true,
        val atras: Boolean = true,
        val pide: Pide<Expediente>.() -> Unit = {},
        val alRechazar: Accion<Expediente>.(Documento<Expediente>) -> Destino<Expediente> = { emite(it) },
        val turnoDeVerificacion: Quien<ExpedienteResoluble> = Quien.UNIDAD_TRAMITADORA,
        val alCrear: (Expediente) -> Unit = {},
        val ademas: Ademas? = null,
        val plantilla: String? = Expediente.TipoDocumentoPdf.RESOLUCION.fileName,
        val firmaElSecretario: Condicion<Expediente> = siempre,
        val firmaElDirector: Condicion<Expediente> = siempre,
        val siLoRechazan: State? = null,
        val nadieLaCierra: String? = "lo dice la descripción",
    )

    /** Un `en(estado) { … }` sin turno. */
    private class Ademas(val estado: State, val quien: Quien<ExpedienteResoluble>? = Quien.UNIDAD_TRAMITADORA)

    private class GuionDePrueba(cambios: Cambios) : GuionConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, enPapel = true, enRepresentacion = true) {
        init {
            alCrear(cambios.alCrear)
            val resolucion = documentoDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", cambios.plantilla) {
                firmaEnBandeja(CargoCodigo.SECRETARIO, hueco = "firmaSecretario", espera = States.Firma.PENDIENTE_FIRMA_SECRETARIO, soloSi = cambios.firmaElSecretario)
                firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = cambios.hueco, espera = States.Firma.PENDIENTE_FIRMA_DIRECTOR, soloSi = cambios.firmaElDirector)
                cambios.siLoRechazan?.let { siLoRechazanVuelveA(it) }
                if (cambios.completo) {
                    alCompletarse { segun(Expediente::getTipoResolucion) { if (it == TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR) vaA(cambios.finalDeAceptar) else vaA(cambios.finalDeRechazar) } }
                }
            }
            val solicitud = entrada(plantilla = Expediente.TipoDocumentoPdf.SOLICITUD.fileName, pide = { interesado(); cambios.pide(this) }, nadieMasPuede = cambios.nadieLaCierra, alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) })
            verificacion(aLaVista = solicitud, turno = cambios.turnoDeVerificacion, siEsCorrecta = { vaA(States.Resolucion.PENDIENTE_RESOLUCION) })
            cambios.ademas?.let { ademas -> en(ademas.estado) { boton("CERRAR", "Cerrar", quien = ademas.quien) { cierraSinDocumento(States.Cierre.RECHAZADA, "x") } } }
            en(States.Resolucion.PENDIENTE_RESOLUCION, turno = cambios.turno) {
                if (cambios.atras) {
                    boton("BACK", "Atrás") { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
                }
                boton("RESOLVER", "Resolver") {
                    decide(Expediente::getTipoResolucion) { if (it == TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR) cambios.alAceptar(this, resolucion) else cambios.alRechazar(this, resolucion) }
                }
            }
        }
    }

    private fun fallos(cambios: Cambios) = Repaso(GuionDePrueba(cambios)).fallos()

    private fun exigeElFallo(cambios: Cambios, texto: String) {
        val fallos = fallos(cambios)
        assertTrue(fallos.any { texto in it }, "Se esperaba «$texto» en $fallos")
    }

    @Test
    fun fallos_guionCorrecto_ninguno() = assertEquals(emptyList<String>(), fallos(Cambios()))

    @Test
    fun fallos_finalSinDocumento() = exigeElFallo(Cambios(alAceptar = { vaA(States.Cierre.ACEPTADA) }), "sin emitir ningún documento")

    @Test
    fun fallos_dosDestinosEnUnBoton() = exigeElFallo(Cambios(alAceptar = { vaA(States.Verificacion.PENDIENTE_VERIFICACION); emite(it) }), "un destino que no es el último")

    /** El recorrido dice en qué acaba cada rama: si están cruzados se ve leyéndolo, y por el nombre solo se podría adivinar. */
    @Test
    fun fallos_finalesCruzados_noSeAdivinan() = assertEquals(emptyList<String>(), fallos(Cambios(finalDeAceptar = States.Cierre.RECHAZADA, finalDeRechazar = States.Cierre.ACEPTADA)))

    /** Si se niegan, ahí no habría nada que firmar ni ningún botón. */
    @Test
    fun fallos_siLoRechazanVuelveADondeSeEsperaOtraFirma() = exigeElFallo(Cambios(siLoRechazan = States.Firma.PENDIENTE_FIRMA_SECRETARIO), "se vuelve a PENDIENTE_FIRMA_SECRETARIO, que espera la firma de un documento")

    @Test
    fun fallos_siLoRechazanVuelveADondeSeHizo_bien() = assertEquals(emptyList<String>(), fallos(Cambios(siLoRechazan = States.Resolucion.PENDIENTE_RESOLUCION)))

    @Test
    fun fallos_unaSolicitudDevueltaQueNadieMasPuedeCerrar() = exigeElFallo(Cambios(nadieLaCierra = null), "Si se devuelve la solicitud para corregirla y no se corrige, de ENTRADA/ENTRADA_DATOS no la puede sacar nadie más")

    /** Quien atiende la devolución borraría lo que acaba de escribir. */
    @Test
    fun fallos_elMotivoDeDevolverEsElCampoQueSePideAhi() = exigeElFallo(Cambios(alAceptar = { pide { texto(Expediente::getMotivoRechazo) }; emite(it) }, alRechazar = { devuelve(States.Resolucion.PENDIENTE_RESOLUCION, porque = Expediente::getMotivoRechazo) }), "se pide motivoRechazo, que es también el motivo con el que se devuelve ahí")

    /****************************************************************************/
    /******************** Avisos con lo que alguien ha escrito ******************/
    /****************************************************************************/

    @TempDir
    lateinit var carpeta: Path

    /** Sin decir nada, el trámite no tiene ningún panel propio. */
    private fun avisos(guion: OtroGuion, panel: String = ""): RepasoDeAvisos<Ayuda> {
        val views = Files.writeString(carpeta.resolve("views.xml"), "<object-views><form>$panel</form></object-views>")
        return RepasoDeAvisos(guion, PanelesDeLaRaiz(views))
    }

    private val conSuOpinion = Aviso("Cerrado", "Por esto:", con = Ayuda::getOpinion)

    /** La jefatura escribe su opinión y la oficina lo cierra mandándosela al interesado. */
    private fun mandaLaOpinion(antes: OtroGuion.() -> Unit = {}) = OtroGuion {
        antes()
        resuelve { pide { texto(Ayuda::getOpinion) }; vaA(DePrueba.ORGANISMO) }
        enEl(DePrueba.ORGANISMO, Quien.UNIDAD_TRAMITADORA) { boton("INCORPORAR_RESPUESTA", "Cerrar") { cierraSinDocumento(DePrueba.DENEGADA, "x", avisando = conSuOpinion) } }
    }

    private val noLoVe = "lleva opinion, que quien presentó la solicitud no ve en ningún sitio"

    private fun OtroGuion.imprimeLaOpinion(documento: Documento<Ayuda>.() -> Unit = {}) = conLaOpinion(interno = false) { noLoFirmaNadie("x"); documento(); alCompletarse { vaA(DePrueba.CONCEDIDA) } }

    @Test
    fun avisos_conAlgoQueSoloImprimeUnInforme_seRechaza() {
        val guion = mandaLaOpinion { conLaOpinion(interno = true) { noLoFirmaNadie("x"); alCompletarse { vaA(DePrueba.ORGANISMO) } } }

        assertTrue(noLoVe in avisos(guion).fallos().single())
    }

    @Test
    fun avisos_conAlgoQueImprimeUnDocumentoQueNoSeLeManda_seRechaza() {
        assertTrue(noLoVe in avisos(mandaLaOpinion { imprimeLaOpinion { noSeLeManda("x") } }).fallos().single())
        assertEquals(emptyList<String>(), avisos(mandaLaOpinion { imprimeLaOpinion() }).fallos())
    }

    @Test
    fun avisos_alCompletarseUnaFirma_tambienSeMiran() {
        val guion = OtroGuion {
            val resolucion = resolucion { firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = "firmaDirector", espera = DePrueba.FIRMA_DIRECTOR); alCompletarse { vaA(DePrueba.CONCEDIDA, avisando = conSuOpinion) } }
            resuelve { pide { texto(Ayuda::getOpinion) }; emite(resolucion) }
        }

        assertTrue(noLoVe in avisos(guion).fallos().single())
    }

    /** Se le va a mandar, pero quizá no se escribió para él. */
    @Test
    fun avisos_conAlgoQueTambienEscribeOtro_soloEsUnaDuda() {
        val soloEnElCertificado = avisos(mandaLaOpinion { imprimeLaOpinion() })
        val tambienLoRellenoEl = avisos(mandaLaOpinion { enEl(DePrueba.FACTURA, Quien.SOLICITANTE) { boton("APORTAR_FACTURA", "x") { pide { texto(Ayuda::getOpinion) }; vaA(DePrueba.RESOLUCION) } } })

        listOf(soloEnElCertificado, tambienLoRellenoEl).forEach {
            assertEquals(emptyList<String>(), it.fallos())
            assertTrue("le manda opinion a quien presentó la solicitud, y también lo escribe la jefatura de estudios" in it.dudas().single())
        }
    }

    /** Se pide para él, y en otra rama es lo que dice el informe. */
    @Test
    fun avisos_conAlgoQueImprimeUnInformeEnOtraRama_soloEsUnaDuda() {
        val guion = OtroGuion {
            val informe = conLaOpinion(interno = true) { noLoFirmaNadie("x"); alCompletarse { vaA(DePrueba.ORGANISMO) } }
            resuelve { pide { campo(Ayuda::getUrgente); texto(Ayuda::getOpinion) }; si(cuando(Ayuda::getUrgente), emite(informe), cierraSinDocumento(DePrueba.DENEGADA, "x", avisando = conSuOpinion)) }
        }

        assertEquals(emptyList<String>(), avisos(guion).fallos())
        assertTrue("también lo imprime el informe, que es interno" in avisos(guion).dudas().single())
    }

    /** El certificado que lo lleva es el que se le acaba de mandar. */
    @Test
    fun avisos_conLoQueDiceElPropioDocumento_ningunaDuda() {
        val guion = OtroGuion {
            val certificado = conLaOpinion(interno = false) { firmaConCertificado(CargoCodigo.DIRECTOR, "firmaDirector"); alCompletarse { vaA(DePrueba.CONCEDIDA, avisando = conSuOpinion) } }
            resuelve { pide { texto(Ayuda::getOpinion) }; emite(certificado) }
        }

        assertEquals(emptyList<String>(), avisos(guion).fallos() + avisos(guion).dudas())
    }

    @Test
    fun avisos_conAlgoQueSeLeEnseñaEnUnPanel_bien() {
        val guion = mandaLaOpinion { conPanel("la-opinion") }
        val panel = { atributos: String -> """<panel name="la-opinion"><field name="opinion" readonly="true" $atributos/></panel>""" }

        assertEquals(emptyList<String>(), avisos(guion, panel("")).let { it.fallos() + it.dudas() })
        assertEquals(1, avisos(guion, panel("""showIf="opinion!=null"""")).let { it.fallos() + it.dudas() }.count { "también lo escribe la jefatura" in it })
        assertTrue(noLoVe in avisos(guion, panel("""hidden="true"""")).fallos().single())
    }

    /** Lo que se escribe para el centro no se le manda por correo a quien no lo puede ver. */
    @Test
    fun fallos_unAvisoConAlgoQueElInteresadoNoVe() {
        val seSuma = { loEscribeOtro: Boolean, a: CargoCodigo? ->
            OtroGuion {
                resuelve { pide { texto(Ayuda::getOpinion) }; if (loEscribeOtro) vaA(DePrueba.ORGANISMO) else cierraSinDocumento(DePrueba.DENEGADA, "x", avisando = Aviso("Se rechaza", "Por esto:", con = Ayuda::getOpinion, a = a)) }
                enEl(DePrueba.ORGANISMO, Quien.UNIDAD_TRAMITADORA) { boton("INCORPORAR_RESPUESTA", "Cerrar") { cierraSinDocumento(DePrueba.DENEGADA, "x", avisando = Aviso("Se rechaza", "Por esto:", con = Ayuda::getOpinion, a = a)) } }
            }
        }
        val fallos = { guion: OtroGuion -> avisos(guion).fallos() }

        assertTrue("lleva opinion, que quien presentó la solicitud no ve en ningún sitio" in fallos(seSuma(true, null)).single())
        assertEquals(emptyList<String>(), fallos(seSuma(true, CargoCodigo.JEFE_ESTUDIOS)))
    }

    /** Un escrito que llega firmado en papel lo registra la oficina. Lo que decide el centro, o lo que dibuja, no es de entrada. */
    @Test
    fun fallos_unDocumentoDeEntradaQueRegistraElCentro() {
        val fallos = { quien: Quien<ExpedienteResoluble>, plantilla: String?, fichero: KFunction1<Ayuda, MetaFile?>? ->
            Repaso(OtroGuion {
                val escrito = escrito(plantilla, fichero)
                enEl(DePrueba.FACTURA, quien) { boton("APORTAR_FACTURA", "Registrar el escrito") { pide { adjunto(Ayuda::getFactura) }; emite(escrito) } }
            }).fallos().count { "sería documentoDeSalida" in it }
        }

        assertEquals(0, fallos(Quien.UNIDAD_TRAMITADORA, null, Ayuda::getFactura))
        assertEquals(1, fallos(Quien.DIRECTOR, null, Ayuda::getFactura))
        assertEquals(1, fallos(Quien.JEFATURA_ESTUDIOS, null, Ayuda::getFactura))
        assertEquals(1, fallos(Quien.UNIDAD_TRAMITADORA, "certificado.xml", null))
    }

    @Test
    fun fallos_unFinalAlQueNoSeLlega() = exigeElFallo(Cambios(finalDeRechazar = States.Cierre.ACEPTADA), "A CIERRE/RECHAZADA no se llega")

    @Test
    fun fallos_turnoQueNoEsElDelXml() = exigeElFallo(Cambios(turno = Quien.SOLICITANTE), "el profile tiene que ser")

    @Test
    fun fallos_elDirectorFirmaEnElHuecoDelSecretario() = exigeElFallo(Cambios(hueco = "firmaSecretario"), "es de SECRETARIO y firma en él el cargo DIRECTOR")

    @Test
    fun fallos_documentoSinAlCompletarse() = exigeElFallo(Cambios(completo = false), "no dice qué pasa alCompletarse")

    @Test
    fun fallos_eventoDelXmlSinTratar() = exigeElFallo(Cambios(atras = false), "RESOLUCION/PENDIENTE_RESOLUCION: el XML tiene events")

    @Test
    fun prepara_queCambiaLoDecidido_seDetiene() {
        val guion = GuionDePrueba(Cambios(alAceptar = { prepara { expediente -> expediente.tipoResolucion = null }; emite(it) }))
        val expediente = Expediente().also { it.tipoResolucion = TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR }

        assertThrows(IllegalStateException::class.java) { guion.estados.getValue(States.Resolucion.PENDIENTE_RESOLUCION).boton("RESOLVER").prepara(expediente) }
    }

    @Test
    fun fallos_reglaConLambda() = exigeElFallo(Cambios(pide = { campo(Expediente::getCiclo, Lambda({ texto: String -> texto.isBlank() }, "mal")) }), "Lambda e IfLambda reciben el expediente entero")

    @Test
    fun fallos_unMotivoDeDevolucionQueNoSeEnseña() = exigeElFallo(Cambios(alRechazar = { pide { texto(ExpedienteResoluble::getTextoSubsanacion) }; emite(it) }), "pide textoSubsanacion y no se lo enseña")

    @Test
    fun fallos_verificaQuienLaPresenta() = exigeElFallo(Cambios(turnoDeVerificacion = Quien.SOLICITANTE), "comprueba la solicitud quien la presenta")

    @Test
    fun fallos_unEstadoEnElQueSoloActuaElInteresado() = exigeElFallo(Cambios(turno = Quien.SOLICITANTE), "De RESOLUCION/PENDIENTE_RESOLUCION solo puede sacar el expediente quien presenta la solicitud")

    @Test
    fun fallos_unTextoQueNoCabeEnSuColumna() = exigeElFallo(Cambios(pide = { texto(Expediente::getCursoAcademico, maximo = 1000) }), "admite más letras de las 255")

    @Test
    fun fallos_documentoSinPlantillaNiFichero() = exigeElFallo(Cambios(plantilla = null), "necesita una plantilla o un fichero")

    @Test
    fun fallos_unBotonDeMasDondeSeFirmaEnUnaBandeja() = exigeElFallo(Cambios(ademas = Ademas(States.Firma.PENDIENTE_FIRMA_DIRECTOR)), "espera a que alguien firme en su bandeja")

    @Test
    fun fallos_unBotonDeMasSinDecirDeQuien() = exigeElFallo(Cambios(ademas = Ademas(States.Entrada.PENDIENTE_PRESENTACION, quien = null)), "hay que decir quién pulsa CERRAR")

    @Test
    fun fallos_unEstadoQueNoPoneElMarcoSinTurno() = exigeElFallo(Cambios(ademas = Ademas(States.Cierre.ACEPTADA)), "falta decir a quién le toca")

    @Test
    fun fallos_unDocumentoQueAVecesNoFirmaNadie() {
        val aceptada = cuando(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR)

        val fallos = Caminos(GuionDePrueba(Cambios(firmaElSecretario = aceptada, firmaElDirector = aceptada))).fallos()
        assertTrue(fallos.any { "no le toca ninguna de sus firmas" in it }, fallos.toString())
    }

    /** El director decide y quien tramita pasa el turno sin que se le haya devuelto nada: la decisión sigue valiendo. */
    @Test
    fun olvidaLoDevueltoA_sinDevolucion_noTocaLoDecidido() {
        val guion = GuionDePrueba(Cambios(alRechazar = { pide { texto(Expediente::getMotivoRechazo) }; devuelve(States.Verificacion.PENDIENTE_VERIFICACION, porque = Expediente::getMotivoRechazo) }))
        val expediente = Expediente().also { it.tipoResolucion = TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR }

        guion.olvidaLoDevueltoA(Quien.UNIDAD_TRAMITADORA, expediente)
        assertEquals(TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR, expediente.tipoResolucion)

        expediente.motivoRechazo = "falta una firma"
        guion.olvidaLoDevueltoA(Quien.UNIDAD_TRAMITADORA, expediente)
        assertNull(expediente.tipoResolucion)
        assertNull(expediente.motivoRechazo)
    }

    private fun ensayo(cambios: Cambios) = GuionDePrueba(cambios).let { Ensayo(it, Caminos(it)) }.fallos().joinToString()

    @Test
    fun ensayo_guionCorrecto_ningunFallo() = assertEquals("", ensayo(Cambios(pide = { campo(Expediente::getCiclo) })))

    @Test
    fun ensayo_unaReglaQueNoAguantaElCampoQueComparaVacio() {
        val fallos = ensayo(Cambios(pide = { campo(Expediente::getCursoAcademico, obligatorio = nunca); campo(Expediente::getCiclo).concuerda("no concuerda") { ciclo, expediente -> expediente.cursoAcademico.startsWith(ciclo.name) } }))

        assertTrue("Lo que se comprueba de ciclo en el botón GUARDAR_DATOS" in fallos && "NullPointerException" in fallos, fallos)
    }

    @Test
    fun ensayo_unaReglaQueCuentaConLoQueSoloSePideAVeces() {
        val fallos = ensayo(Cambios(pide = { soloSi(cuando(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.RECHAZAR)) { campo(Expediente::getCursoAcademico) }; campo(Expediente::getCiclo).concuerda("no concuerda") { _, expediente -> expediente.cursoAcademico.isNotBlank() } }))

        assertTrue("Lo que se comprueba de ciclo en el botón GUARDAR_DATOS" in fallos, fallos)
    }

    @Test
    fun ensayo_unAlCrearQueUsaLoQueTodaviaNoSeHaPedido() = assertTrue("alCrear falla" in ensayo(Cambios(alCrear = { it.cursoAcademico = it.ciclo.name })))

    @Test
    fun ensayo_unPreparaQueCambiaLoDecidido() = assertTrue("cambia lo que se ha decidido" in ensayo(Cambios(alAceptar = { prepara { expediente -> expediente.tipoResolucion = null }; emite(it) })))
}

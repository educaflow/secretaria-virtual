package com.educaflow.tramites.marco

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.tramites.marco.bloques.BloqueDeBoton
import com.educaflow.tramites.marco.bloques.BloqueDeCampos
import com.educaflow.tramites.marco.bloques.BloqueDeDocumento
import com.educaflow.tramites.marco.comprobacion.ComprobacionDelGuion
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDeCamposVacios
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.EnsayoDelCodigo
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.Ayuda.Decision
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.prueba.ponAlTutor
import com.educaflow.tramites.marco.prueba.ponAlTutorSiEsUrgente
import com.educaflow.tramites.marco.prueba.quitaAlTutor
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.nunca
import com.educaflow.tramites.marco.vocabulario.siempre
import java.math.BigDecimal
import kotlin.reflect.KFunction1
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Guiones que se quedarían parados porque en algún punto se usa algo que por ese camino nadie ha rellenado. */
class ComprobacionDeCamposVaciosTest {

    /** Hasta que resuelve la jefatura es siempre igual: lo que cambia es lo de después. */
    private abstract class Corto : TramiteConSolicitud<Ayuda>(Ayuda::class.java, States, admitePapel = false, admiteRepresentacion = false) {
        protected val tutor = persona(Ayuda::getTutor, "el tutor", tipo = TipoUsuarioCodigo.PROFESOR)

        protected fun alResolver(accion: BloqueDeBoton<Ayuda>.() -> Destino<Ayuda>) {
            faseDeEntrada(plantilla = "solicitud.xml", pide = { interesado(); campo(Ayuda::getFechaCompra); adjunto(Ayuda::getPresupuesto, obligatorio = nunca) }, alPresentarla = { vaA(States.RESOLUCION) })
            en(States.RESOLUCION, turno = Quien.JEFATURA_ESTUDIOS) { boton("RESOLVER", "Resolver", accion = accion) }
        }

        protected fun informe(circuito: BloqueDeDocumento<Ayuda>.() -> Unit) = documentoInterno(Ayuda::getPdfInforme, "el informe", "informe.xml", circuito)

        protected fun leTocaAlTutor() = en(States.INFORME, turno = tutor) { boton("INFORMAR", "Informar") { cierraSinDocumento(States.DENEGADA, "x") } }
    }

    private fun exigeElFallo(guion: TramiteConSolicitud<Ayuda>, vararg trozos: String) {
        val fallos = ComprobacionDeCamposVacios(guion.guion).fallos()
        assertEquals(1, fallos.size, fallos.toString())
        assertTrue(trozos.all { it in fallos.single() }, fallos.single())
    }

    private fun exigeQueEsteBien(guion: TramiteConSolicitud<Ayuda>) = assertEquals(emptyList<String>(), ComprobacionDeCamposVacios(guion.guion).let { it.fallos() + it.dudas() })

    /** Podría ser correcto: se genera, y el recorrido dice qué hay que comprobar. */
    private fun exigeLaDuda(guion: TramiteConSolicitud<Ayuda>, vararg trozos: String) {
        val caminos = ComprobacionDeCamposVacios(guion.guion)
        assertEquals(emptyList<String>(), caminos.fallos())
        assertTrue(caminos.dudas().any { duda -> trozos.all { it in duda } }, caminos.dudas().toString())
    }

    /** Pone el turno del tutor cuando se concede, y lo elige en [seEligeAl]. */
    private class ConElTutor(seEligeAl: Decision) : Corto() {
        init {
            alResolver {
                pideYDecide(Ayuda::getDecision) { decision ->
                    if (decision == seEligeAl) pide { elige(tutor) }
                    if (decision == Decision.CONCEDER) vaA(States.INFORME) else cierraSinDocumento(States.DENEGADA, "x")
                }
            }
            leTocaAlTutor()
        }
    }

    @Test
    fun personaElegidaEnLaOtraRama() = exigeElFallo(ConElTutor(seEligeAl = Decision.DENEGAR), "RESOLVER", "decision es CONCEDER", "tutor dice a quién le toca en INFORME/PENDIENTE_INFORME")

    @Test
    fun personaElegidaEnSuRama_bien() = exigeQueEsteBien(ConElTutor(seEligeAl = Decision.CONCEDER))

    @Test
    fun segunAlgoQueNoSeHaPedido() = exigeElFallo(object : Corto() {
        init {
            alResolver { segun(Ayuda::getDecision) { cierraSinDocumento(States.DENEGADA, "x") } }
        }
    }, "RESOLVER", "decision es de lo que depende a dónde se va")

    /** Emite como factura lo que se haya adjuntado. */
    private class ConFichero(fichero: KFunction1<Ayuda, com.axelor.meta.db.MetaFile?>, pide: BloqueDeCampos<Ayuda>.() -> Unit) : Corto() {
        init {
            val factura = documentoConRegistroDeSalida(Ayuda::getPdfFactura, "la factura", ficheroSubido = fichero) {
                noLoFirmaNadie("es de la tienda")
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            alResolver {
                pide(pide)
                emite(factura)
            }
        }
    }

    @Test
    fun ficheroOptativoQueLuegoHaceFalta() = exigeLaDuda(ConFichero(Ayuda::getPresupuesto) {}, "RESOLVER", "presupuesto es el fichero de la factura", "es optativo")

    private fun conElTutorQuePone(prepara: (Ayuda) -> Unit) = object : Corto() {
        init {
            alResolver { pide { campo(Ayuda::getUrgente) }; prepara(prepara); vaA(States.INFORME) }
            leTocaAlTutor()
        }
    }

    @Test
    fun personaQueUnPreparaPoneSoloAVeces() = exigeLaDuda(conElTutorQuePone(ponAlTutorSiEsUrgente), "RESOLVER", "tutor dice a quién le toca", "prepara")

    @Test
    fun personaQueUnPreparaPoneSiempre_bien() = exigeQueEsteBien(conElTutorQuePone(ponAlTutor))

    @Test
    fun personaQueUnPreparaVacia() = exigeLaDuda(object : Corto() {
        init {
            alResolver { pide { elige(tutor) }; prepara(quitaAlTutor); vaA(States.INFORME) }
            leTocaAlTutor()
        }
    }, "RESOLVER", "tutor dice a quién le toca", "prepara")

    /** Con 600 justos no firma nadie, y con las palabras no se puede saber. */
    @Test
    fun firmasEnPalabrasQueQuizaDejanUnHueco() = exigeLaDuda(object : Corto() {
        init {
            val resolucion = documentoConRegistroDeSalida(Ayuda::getPdfResolucion, "la resolución", "resolucion.xml") {
                firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.FIRMA_SECRETARIO, soloSi = cuando("menos de 600") { it.importe < BigDecimal(600) })
                firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.FIRMA_DIRECTOR, soloSi = cuando("más de 600") { it.importe > BigDecimal(600) })
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            alResolver { pide { campo(Ayuda::getImporte) }; emite(resolucion) }
        }
    }, "RESOLVER", "no le toca ninguna de sus firmas")

    /** El motivo se pide al conceder y la denegatoria saldría sin él. */
    private class ConPlantillaQueImprimeElMotivo(sePideAl: Decision) : Corto() {
        init {
            val resolucion = documentoConRegistroDeSalida(Ayuda::getPdfResolucion, "la resolución", "con-motivo.xml") {
                firmaConCertificado(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector")
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            alResolver {
                pideYDecide(Ayuda::getDecision) { decision ->
                    if (decision == sePideAl) pide { texto(Ayuda::getMotivoDenegacion) }
                    if (decision == Decision.DEVOLVER) cierraSinDocumento(States.DENEGADA, "x") else emite(resolucion)
                }
            }
        }
    }

    @Test
    fun loQueImprimeUnaPlantillaYPuedeSalirEnBlanco() = exigeLaDuda(ConPlantillaQueImprimeElMotivo(sePideAl = Decision.CONCEDER), "RESOLVER", "motivoDenegacion", "puede salir en blanco")

    @Test
    fun loQueImprimeUnaPlantillaSoloCuandoSeHaPedido_bien() = exigeQueEsteBien(ConPlantillaQueImprimeElMotivo(sePideAl = Decision.DENEGAR))

    @Test
    fun ficheroQueSePideDondeHaceFalta_bien() = exigeQueEsteBien(ConFichero(Ayuda::getFactura) { adjunto(Ayuda::getFactura) })

    @Test
    fun documentoRecibidoQueNoSePide() = exigeElFallo(object : Corto() {
        init {
            val respuesta = documentoDeOtroOrganismo(Ayuda::getRespuesta, "la respuesta") { alCompletarse { vaA(States.CONCEDIDA) } }
            alResolver { emite(respuesta) }
        }
    }, "respuesta es el fichero de la respuesta")

    /** Aquí solo se llega habiendo concedido, y el único botón es para cuando se ha denegado. */
    @Test
    fun botonConUnaCondicionImposible() = exigeElFallo(object : Corto() {
        init {
            alResolver { pideYDecide(Ayuda::getDecision) { if (it == Decision.CONCEDER) vaA(States.ORGANISMO) else cierraSinDocumento(States.DENEGADA, "x") } }
            en(States.ORGANISMO, turno = Quien.UNIDAD_TRAMITADORA) { boton("CERRAR", "Cerrar", soloSi = cuando(Ayuda::getDecision, Decision.DENEGAR)) { cierraSinDocumento(States.DENEGADA, "x") } }
        }
    }, "En PAGO/PENDIENTE_ORGANISMO no se podría pulsar nunca CERRAR", "decision es DENEGAR")

    @Test
    fun firmaDeQuienNoSeHaElegido() = exigeElFallo(object : Corto() {
        init {
            val informe = informe {
                firmaEnBandeja(tutor, recuadroDeFirma = "firmaTutor", estadoDeEspera = States.FIRMA_TUTOR)
                alCompletarse { cierraSinDocumento(States.DENEGADA, "x") }
            }
            alResolver { emite(informe) }
        }
    }, "RESOLVER", "tutor tiene que firmar el informe")

    @Test
    fun motivoDeDevolucionQueNoSePide() = exigeElFallo(object : Corto() {
        init {
            alResolver { pide { elige(tutor) }; devuelveA(States.INFORME, motivo = Ayuda::getMotivoDevolucion) }
            leTocaAlTutor()
        }
    }, "motivoDevolucion explica por qué se devuelve")

    /** Al cambiar de tutor se vacía lo que escribió el anterior, y quien viene después ya no puede contar con ello. */
    @Test
    fun loQueEscribioLaPersonaAnterior_yaNoEsta() = exigeElFallo(object : Corto() {
        init {
            val factura = documentoConRegistroDeSalida(Ayuda::getPdfFactura, "la factura", ficheroSubido = Ayuda::getFactura) {
                noLoFirmaNadie("es de la tienda")
                alCompletarse { vaA(States.CONCEDIDA) }
            }
            alResolver { pide { elige(tutor) }; vaA(States.INFORME) }
            en(States.INFORME, turno = tutor) { boton("INFORMAR", "Informar") { pide { adjunto(Ayuda::getFactura) }; vaA(States.ORGANISMO) } }
            en(States.ORGANISMO, turno = Quien.UNIDAD_TRAMITADORA) {
                boton("CAMBIAR", "Cambiar") { pide { elige(tutor) }; vaA(States.FACTURA) }
                boton("EMITIR", "Emitir") { emite(factura) }
            }
            en(States.FACTURA, turno = Quien.UNIDAD_TRAMITADORA) { boton("EMITIR", "Emitir") { emite(factura) } }
        }
    }, "EMITIR de PAGO/PENDIENTE_FACTURA", "factura es el fichero")

    /** Sin ese dato, el asiento de registro saldría a nombre de nadie. */
    @Test
    fun enPapelOEnRepresentacion_sinPedirDeQuienEs() {
        val deQuien = { papel: Boolean, representacion: Boolean ->
            val guion = object : TramiteConSolicitud<Ayuda>(Ayuda::class.java, States, admitePapel = papel, admiteRepresentacion = representacion) {
                init {
                    faseDeEntrada(plantilla = "solicitud.xml", pide = { adjunto(Ayuda::getPresupuesto) }, alPresentarla = { vaA(States.RESOLUCION) })
                }
            }
            ComprobacionDelGuion.fallos(guion.guion).filter { "no se pide de quién es la solicitud" in it }.size
        }

        assertEquals(listOf(1, 1, 0), listOf(deQuien(true, false), deQuien(false, true), deQuien(false, false)))
    }

    /** Con todo relleno se cumple, pero la factura llega después: nadie podría pulsarlo nunca. */
    @Test
    fun condicionEnPalabrasSobreLoQueTodaviaNoHay() {
        val guion = object : Corto() {
            init {
                alResolver { cierraSinDocumento(States.DENEGADA, "x") }
                en(States.INFORME, turno = Quien.UNIDAD_TRAMITADORA) { boton("INFORMAR", "Informar") { cierraSinDocumento(States.DENEGADA, "x") } }
                masBotonesEn(States.RESOLUCION) { boton("CERRAR", "Cerrar", loPulsa = Quien.UNIDAD_TRAMITADORA, soloSi = cuando("ya hay factura") { it.factura != null }) { cierraSinDocumento(States.DENEGADA, "x") } }
            }
        }
        val fallos = EnsayoDelCodigo(guion.guion, ComprobacionDeCamposVacios(guion.guion)).fallos().filter { "CERRAR" in it }
        assertTrue(fallos.size == 1 && "usa algo que ahí todavía está vacío" in fallos.single(), fallos.toString())
    }
}

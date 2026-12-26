package com.educaflow.tramites.marco.prueba

import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.TipoExpedienteStates
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.TramiteConSolicitud
import com.educaflow.tramites.marco.bloques.BloqueDeCampos
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.bloques.BloqueDeDestino
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.cuandoNo
import com.educaflow.tramites.marco.vocabulario.hoy
import com.educaflow.tramites.marco.vocabulario.nunca
import com.educaflow.tramites.marco.prueba.Ayuda.Decision
import com.educaflow.tramites.marco.prueba.Ayuda.Forma
import java.math.BigDecimal
import java.util.Optional

/** Bucle: pedir documentación las veces que haga falta. */
internal class PedirDocumentacionLasVecesQueHagaFalta : Inventado() {
    init {
        val (res, fir, apo) = estados("RES", "FIR", "APO")
        val a = fin("CONCEDIDA")
        val d = fin("DENEGADA")
        val r = resol(fir) {
            segun(Ayuda::getDecision) {
                when (it) { Decision.CONCEDER -> vaA(a); Decision.DENEGAR -> vaA(d); Decision.DEVOLVER -> aquiNoSeLlega() }
            }
        }
        val f = documentoConRegistroDeEntrada(Ayuda::getPdfFactura, "la factura", ficheroSubido = Ayuda::getFactura) {
            noLoFirmaNadie("x")
            alCompletarse { vaA(res) }
        }
        sol({ vaA(res) })
        en(res, Quien.JEFATURA_ESTUDIOS) {
            boton("RESOLVER", "R") {
                pideYDecide(Ayuda::getDecision) {
                    when (it) {
                        Decision.CONCEDER -> emite(r)
                        Decision.DENEGAR -> { pide { texto(Ayuda::getMotivoDenegacion) }; emite(r) }
                        Decision.DEVOLVER -> { pide { texto(Ayuda::getMotivoDevolucion) }; devuelveA(apo, Ayuda::getMotivoDevolucion) }
                    }
                }
            }
        }
        en(apo, Quien.SOLICITANTE) {
            boton("APORTAR", "A") { pide { adjunto(Ayuda::getFactura) }; emite(f) }
            boton("SEGUIR", "S", loPulsa = oficina) { vaA(res) }
        }
    }
}

/** El tutor solo si es urgente, y se le pide solo entonces. */
internal class PersonaQueSoloHaceFaltaAVeces : Inventado() {
    init {
        val (inf, ftu, res, fir) = estados("INF", "FTU", "RES", "FIR")
        val a = fin("RESUELTA")
        val r = resol(fir) { vaA(a) }
        val i = documentoInterno(Ayuda::getPdfInforme, "el informe", "informe.xml") {
            firmaQuienPulsaElBoton("firmaTutor", ftu, "FI")
            alCompletarse { vaA(res) }
        }
        sol({ vaA(ver) }) { campo(Ayuda::getUrgente) }
        en(ver, oficina) {
            boton("VERIFICAR", "V") {
                pide { soloSi(cuando(Ayuda::getUrgente)) { elige(tutor) } }
                si(cuando(Ayuda::getUrgente), vaA(inf), vaA(res))
            }
        }
        en(inf, tutor) { boton("INFORMAR", "I") { pide { texto(Ayuda::getOpinion) }; emite(i) }; sePuedeReasignar() }
        en(res, Quien.DIRECTOR) { boton("RESOLVER", "R") { emite(r) } }
    }
}

/** El tutor se pide de una manera o de otra, siempre una. */
internal class PersonaQueSePideDeUnaManeraODeOtra : Inventado() {
    init {
        val inf = estado("INF")
        val a = fin("CERRADA")
        sol({ vaA(ver) }) { campo(Ayuda::getUrgente) }
        en(ver, oficina) {
            boton("VERIFICAR", "V") {
                pide {
                    soloSi(cuando(Ayuda::getUrgente)) { texto(Ayuda::getMotivoUrgencia); elige(tutor) }
                    soloSi(cuandoNo(Ayuda::getUrgente)) { elige(tutor) }
                }
                vaA(inf)
            }
        }
        en(inf, tutor) { boton("INFORMAR", "I") { cierraSinDocumento(a, "x") }; sePuedeReasignar() }
    }
}

/** Fichero optativo: se registra solo si lo ha adjuntado. */
internal class FicheroOptativoQueSeRegistraSiLoAdjunta : Inventado() {
    init {
        val res = estado("RES")
        val a = fin("CERRADA")
        val f = documentoConRegistroDeEntrada(Ayuda::getPdfFactura, "la factura", ficheroSubido = Ayuda::getFactura) {
            noLoFirmaNadie("x")
            alCompletarse { vaA(res) }
        }
        sol({ vaA(ver) })
        en(ver, Quien.SOLICITANTE) {
            boton("ALEGAR", "A") {
                pide { texto(Ayuda::getOpinion); adjunto(Ayuda::getFactura, obligatorio = nunca) }
                si(cuando("ha adjuntado la factura") { it.factura != null }, emite(f), vaA(res))
            }
            boton("SEGUIR", "S", loPulsa = oficina) { vaA(res) }
        }
        en(res, oficina) { boton("RESOLVER", "R") { cierraSinDocumento(a, "x") } }
    }
}

/** El fichero anterior, con una casilla en vez de en palabras. */
internal class FicheroQueSeRegistraSegunUnaCasilla : Inventado() {
    init {
        val res = estado("RES")
        val a = fin("CERRADA")
        val f = documentoConRegistroDeEntrada(Ayuda::getPdfFactura, "la factura", ficheroSubido = Ayuda::getFactura) {
            noLoFirmaNadie("x")
            alCompletarse { vaA(res) }
        }
        sol({ vaA(ver) })
        en(ver, Quien.SOLICITANTE) {
            boton("ALEGAR", "A") {
                pide {
                    texto(Ayuda::getOpinion)
                    campo(Ayuda::getUrgente)
                    soloSi(cuando(Ayuda::getUrgente)) { adjunto(Ayuda::getFactura) }
                }
                si(cuando(Ayuda::getUrgente), emite(f), vaA(res))
            }
            boton("SEGUIR", "S", loPulsa = oficina) { vaA(res) }
        }
        en(res, oficina) { boton("RESOLVER", "R") { cierraSinDocumento(a, "x") } }
    }
}

/** Informe optativo y se puede devolver «si hay informe» (en palabras). */
internal class InformeOptativoQueSePuedeDevolverSiLoHay : Inventado() {
    init {
        val (inf, ftu, res) = estados("INF", "FTU", "RES")
        val a = fin("CERRADA")
        val i = documentoInterno(Ayuda::getPdfInforme, "el informe", "informe.xml") {
            firmaQuienPulsaElBoton("firmaTutor", ftu, "FI")
            alCompletarse { vaA(res) }
        }
        sol({ vaA(res) })
        en(res, Quien.DIRECTOR) {
            boton("PEDIR_INFORME", "P") { pide { elige(tutor) }; vaA(inf) }
            boton("DEVOLVER", "D", soloSi = cuando("hay informe") { it.pdfInformeFirmado != null }) {
                pide { texto(Ayuda::getMotivoDevolucion) }
                devuelveA(inf, Ayuda::getMotivoDevolucion)
            }
            boton("RESOLVER", "R") { cierraSinDocumento(a, "x") }
        }
        en(inf, tutor) { boton("INFORMAR", "I") { pide { texto(Ayuda::getOpinion) }; emite(i) }; sePuedeReasignar() }
    }
}

/** El anterior, con una casilla que marca un prepara. */
internal class InformeOptativoApuntadoEnUnaCasillaPorUnPrepara : Inventado() {
    init {
        val (inf, ftu, res) = estados("INF", "FTU", "RES")
        val a = fin("CERRADA")
        val i = documentoInterno(Ayuda::getPdfInforme, "el informe", "informe.xml") {
            firmaQuienPulsaElBoton("firmaTutor", ftu, "FI")
            alCompletarse { vaA(res) }
        }
        sol({ vaA(res) })
        en(res, Quien.DIRECTOR) {
            boton("PEDIR_INFORME", "P") { pide { elige(tutor) }; prepara { it.urgente = true }; vaA(inf) }
            boton("DEVOLVER", "D", soloSi = cuando(Ayuda::getUrgente)) {
                pide { texto(Ayuda::getMotivoDevolucion) }
                devuelveA(inf, Ayuda::getMotivoDevolucion)
            }
            boton("RESOLVER", "R") { cierraSinDocumento(a, "x") }
        }
        en(inf, tutor) { boton("INFORMAR", "I") { pide { texto(Ayuda::getOpinion) }; emite(i) }; sePuedeReasignar() }
    }
}

/** Jefatura propone y el director confirma o devuelve. */
internal class UnoProponeYOtroConfirmaODevuelve : Inventado() {
    init {
        val (pro, dir, fir) = estados("PRO", "DIR", "FIR")
        val a = fin("CONCEDIDA")
        val d = fin("DENEGADA")
        val r = resol(fir) {
            segun(Ayuda::getDecision) {
                when (it) { Decision.CONCEDER -> vaA(a); Decision.DENEGAR -> vaA(d); Decision.DEVOLVER -> aquiNoSeLlega() }
            }
        }
        sol({ vaA(pro) })
        en(pro, oficina) {
            boton("PROPONER", "R") { pide { campo(Ayuda::getForma); texto(Ayuda::getOpinion) }; vaA(dir) }
        }
        en(dir, Quien.DIRECTOR) {
            boton("RESOLVER", "R") {
                pideYDecide(Ayuda::getDecision) {
                    when (it) {
                        Decision.CONCEDER, Decision.DENEGAR -> emite(r)
                        Decision.DEVOLVER -> { pide { texto(Ayuda::getMotivoDevolucion) }; devuelveA(pro, Ayuda::getMotivoDevolucion) }
                    }
                }
            }
        }
    }
}

/** Recurso: denegada, se puede recurrir una vez y se vuelve a resolver. */
internal class RecurrirUnaVez : Inventado() {
    init {
        val (res, fir, rec) = estados("RES", "FIR", "REC")
        val a = fin("CONCEDIDA")
        val d = fin("DENEGADA")
        val r = resol(fir) {
            segun(Ayuda::getDecision) {
                when (it) {
                    Decision.CONCEDER -> vaA(a)
                    Decision.DENEGAR -> si(cuando(Ayuda::getUrgente), vaA(d), vaA(rec))
                    Decision.DEVOLVER -> aquiNoSeLlega()
                }
            }
        }
        sol({ vaA(res) })
        en(res, Quien.DIRECTOR) {
            boton("RESOLVER", "R") {
                pideYDecide(Ayuda::getDecision) {
                    when (it) {
                        Decision.CONCEDER -> emite(r)
                        Decision.DENEGAR -> emite(r)
                        Decision.DEVOLVER -> cierraSinDocumento(d, "x")
                    }
                }
            }
        }
        en(rec, Quien.SOLICITANTE) {
            boton("RECURRIR", "A") { pide { texto(Ayuda::getOpinion) }; prepara { it.urgente = true }; vaA(res) }
            boton("FIRME", "S", loPulsa = oficina) { cierraSinDocumento(d, "no ha recurrido") }
        }
    }
}

/** Firma una u otra según el importe, en palabras y complementarias. */
internal class FirmaUnoUOtroSegunElImporte : Inventado() {
    init {
        val (res, f1, f2) = estados("RES", "F1", "F2")
        val a = fin("RESUELTA")
        val r = documentoConRegistroDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", "resolucion.xml") {
            firmaEnBandeja(CargoCodigo.SECRETARIO, "firmaSecretario", f1, cuando("hasta 600") { it.importe <= BigDecimal(600) })
            firmaEnBandeja(CargoCodigo.DIRECTOR, "firmaDirector", f2, cuando("más de 600") { it.importe > BigDecimal(600) })
            alCompletarse { vaA(a) }
        }
        sol({ vaA(res) })
        en(res, oficina) {
            boton("RESOLVER", "R") { pide { campo(Ayuda::getImporte, MinValue(BigDecimal.ONE)) }; emite(r) }
        }
    }
}

/** El interesado propone tutor si quiere; si no, lo elige la oficina antes de seguir. */
internal class ElInteresadoProponeTutorSiQuiere : Inventado() {
    init {
        val (inf, ele) = estados("INF", "ELE")
        val a = fin("CERRADA")
        sol({ si(cuando(Ayuda::getUrgente), vaA(inf), vaA(ele)) }) {
            campo(Ayuda::getUrgente)
            soloSi(cuando(Ayuda::getUrgente)) { elige(tutor) }
        }
        en(ele, oficina) { boton("ELEGIR", "V") { pide { elige(tutor) }; vaA(inf) } }
        en(inf, tutor) { boton("INFORMAR", "I") { cierraSinDocumento(a, "x") }; sePuedeReasignar() }
    }
}

/** Dos ramas que se juntan y se separan otra vez por el mismo campo. */
internal class DosRamasQueSeJuntanYSeSeparanOtraVez : Inventado() {
    init {
        val (inf, jun, res) = estados("INF", "JUN", "RES")
        val a = fin("CERRADA")
        sol({ vaA(ver) }) { campo(Ayuda::getForma) }
        en(ver, oficina) {
            boton("VERIFICAR", "V") {
                pide { soloSi(cuando(Ayuda::getForma, Forma.EFECTIVO)) { elige(tutor) } }
                vaA(jun)
            }
        }
        en(jun, oficina) {
            boton("SEGUIR", "V") {
                pide { texto(Ayuda::getOpinion) }
                prepara { it.fechaConcesion = hoy() }
                segun(Ayuda::getForma) { if (it == Forma.EFECTIVO) vaA(inf) else vaA(res) }
            }
        }
        en(inf, tutor) { boton("INFORMAR", "I") { vaA(res) }; sePuedeReasignar() }
        en(res, oficina) { boton("RESOLVER", "R") { cierraSinDocumento(a, "x") } }
    }
}

/** Un prepara copia la decisión: el segun de después depende de ella. */
internal class DecisionQueCalculaUnPrepara : Inventado() {
    init {
        val (res, sig) = estados("RES", "SIG")
        val a = fin("CONCEDIDA")
        val d = fin("DENEGADA")
        sol({ vaA(res) }) { campo(Ayuda::getUrgente) }
        en(res, oficina) {
            boton("RESOLVER", "R") {
                prepara { it.decision = if (it.urgente == true) Decision.CONCEDER else Decision.DENEGAR }
                vaA(sig)
            }
        }
        en(sig, Quien.DIRECTOR) {
            boton("CONFIRMAR", "C") {
                segun(Ayuda::getDecision) {
                    when (it) {
                        Decision.CONCEDER -> cierraSinDocumento(a, "x")
                        Decision.DENEGAR -> cierraSinDocumento(d, "x")
                        Decision.DEVOLVER -> aquiNoSeLlega()
                    }
                }
            }
        }
    }
}

/** Cerrar por plazo desde la fecha que guardó un prepara. */
internal class PlazoDesdeLaFechaQueGuardoUnPrepara : Inventado() {
    init {
        val esp = estado("ESP")
        val a = fin("CERRADA")
        val d = fin("CADUCADA")
        sol({ vaA(ver) })
        en(ver, oficina) { boton("REQUERIR", "R") { prepara { it.fechaConcesion = hoy() }; vaA(esp) } }
        en(esp, Quien.SOLICITANTE) {
            boton("ACEPTAR", "A") { cierraSinDocumento(a, "x") }
            boton("VENCER", "V", loPulsa = oficina, soloSi = cuando("han pasado diez días") { hoy() > it.fechaConcesion.plusDays(10) }) {
                cierraSinDocumento(d, "x")
            }
        }
    }
}

/** Contrato que firma primero el centro y luego el interesado, en dos documentos. */
internal class FirmaElCentroYDespuesElInteresado : Inventado() {
    init {
        val (fir, ace, fin2) = estados("FIR", "ACE", "FAC")
        val a = fin("PRESTADO")
        val d = fin("CADUCADO")
        val c = documentoConRegistroDeSalida(ExpedienteResoluble::getPdfResolucion, "el contrato", "resolucion.xml") {
            firmaEnBandeja(CargoCodigo.DIRECTOR, "firmaDirector", fir)
            alCompletarse { vaA(ace) }
        }
        val ac = documentoConRegistroDeEntrada(Ayuda::getPdfCertificado, "la aceptación", "solicitud.xml") {
            firmaQuienPulsaElBoton("firmaSolicitante", fin2, "FA")
            alCompletarse { vaA(a) }
        }
        sol({ vaA(ver) })
        en(ver, oficina) { boton("PREPARAR", "P") { emite(c) } }
        en(ace, Quien.SOLICITANTE) {
            boton("ACEPTAR", "A") { emite(ac) }
            boton("CADUCAR", "V", loPulsa = oficina) { cierraSinDocumento(d, "x") }
        }
    }
}

/** Mucho bucle: 8 estados con decisiones y vueltas a cualquiera. */
internal class MuchasVueltas : Inventado() {
    init {
        val e = estados("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8")
        val a = fin("CERRADA")
        sol({ vaA(e[0]) }) { campo(Ayuda::getForma); campo(Ayuda::getUrgente) }
        val campos = listOf<BloqueDeCampos<Ayuda>.() -> Unit>({ texto(Ayuda::getOpinion) }, { texto(Ayuda::getMotivoUrgencia) }, { texto(Ayuda::getMotivoDenegacion) }, { adjunto(Ayuda::getFactura) }, { adjunto(Ayuda::getRespuesta) }, { campo(Ayuda::getImporte) }, { campo(Ayuda::getFechaCompra) }, { campo(Ayuda::getFechaConcesion) })
        e.forEachIndexed { i, x ->
            en(x, oficina) {
                boton("DECIDIR", "D") {
                    pideYDecide(Ayuda::getDecision) {
                        when (it) {
                            Decision.CONCEDER -> { pide(campos[i]); vaA(e[(i + 1) % 8]) }
                            Decision.DENEGAR -> { pide { campo(Ayuda::getUrgente) }; vaA(e[(i + 3) % 8]) }
                            Decision.DEVOLVER -> vaA(e[(i + 6) % 8])
                        }
                    }
                }
                boton("CERRAR", "C") { cierraSinDocumento(a, "x") }
            }
        }
    }
}

/** Tiene los estados que se le van pidiendo, y en cada uno los eventos y el perfil que diga el guion: aquí no se prueba el XML. */
internal abstract class Inventado(val losEstados: Estados = Estados()) : TramiteConSolicitud<Ayuda>(Ayuda::class.java, losEstados, admitePapel = true, admiteRepresentacion = false) {
    protected val ver by lazy { losEstados.nuevo("VERIFICACION", "PENDIENTE_VERIFICACION") }
    protected val tutor by lazy { persona(Ayuda::getTutor, "el tutor", tipo = TipoUsuarioCodigo.PROFESOR) }
    protected val oficina = Quien.UNIDAD_TRAMITADORA

    protected fun estado(codigo: String) = losEstados.nuevo("X", codigo)

    protected fun estados(vararg codigos: String) = codigos.map(::estado)

    protected fun fin(codigo: String) = losEstados.nuevo("CIERRE", codigo, esFinal = true)

    protected fun sol(alPresentarla: BloqueDeDestino<Ayuda>.() -> Destino<Ayuda>, pide: BloqueDeCampos<Ayuda>.() -> Unit = {}) = faseDeEntrada("solicitud.xml", puedeQuedarseAbiertoPorque = "aquí no se prueba", pide = { interesado(); campo(Ayuda::getFechaCompra); pide() }, alPresentarla = alPresentarla)

    protected fun resol(estadoDeEspera: State, despues: BloqueDeDestino<Ayuda>.() -> Destino<Ayuda>) = documentoConRegistroDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", "resolucion.xml") {
        firmaEnBandeja(CargoCodigo.DIRECTOR, "firmaDirector", estadoDeEspera)
        alCompletarse(despues)
    }
}

private class LaFase(private val codigo: String) : Phase {
    val suyos = mutableListOf<State>()

    override fun getCode() = codigo

    override fun getName() = codigo

    override fun getStates() = suyos
}

internal class Estados : TipoExpedienteStates {
    private val fases = mutableListOf<LaFase>()

    init {
        listOf("PENDIENTE_DOCUMENTO_ESCANEADO", "ENTRADA_DATOS", "PENDIENTE_PRESENTACION").forEach { nuevo("ENTRADA", it) }
    }

    fun nuevo(fase: String, codigo: String, esFinal: Boolean = false): State {
        val suFase = fases.find { it.code == fase } ?: LaFase(fase).also { fases += it }
        return UnEstado(suFase, codigo, esFinal).also { suFase.suyos += it }
    }

    override fun getPhase(phaseCode: String): Optional<Phase> = Optional.ofNullable(fases.find { it.code == phaseCode })

    override fun getState(phaseCode: String, stateCode: String): Optional<State> = Optional.ofNullable(states.find { it.phase.code == phaseCode && it.code == stateCode })

    override fun getPhases(): List<Phase> = fases

    override fun getStates(): List<State> = fases.flatMap { it.suyos }
}

internal class UnEstado(private val fase: Phase, private val codigo: String, private val esFinal: Boolean) : State {
    var guion: Guion<*>? = null
    private val escrito get() = guion?.estados?.get(this)

    override fun getPhase() = fase

    override fun getCode() = codigo

    override fun getName() = codigo

    override fun getProfile(): Profile? = if (esFinal) null else escrito?.perfilDelXml()

    override fun getEvents(): Set<String> = escrito?.botones.orEmpty().map { it.evento }.toSet()

    override fun getSystemEvents(): Set<String> = escrito?.botones.orEmpty().filter { it.loDisparaElSistema }.map { it.evento }.toSet()

    override fun isFinal() = esFinal
}

// Lo que un trámite escribiría en su `prepara`. Está aquí porque de los que están en el paquete del marco no se mira qué hacen.
internal val ponAlTutorSiEsUrgente: (Ayuda) -> Unit = { if (it.urgente == true) it.tutor = it.usuarioRegistrador }
internal val ponAlTutor: (Ayuda) -> Unit = { it.tutor = it.usuarioRegistrador }
internal val quitaAlTutor: (Ayuda) -> Unit = { it.tutor = null }

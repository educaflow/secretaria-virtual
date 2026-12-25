package com.educaflow.tramites.marco

import com.axelor.auth.db.User
import com.axelor.inject.Beans
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import java.time.LocalDateTime
import kotlin.reflect.KFunction1

/** Un botón que alguien acaba de pulsar, o una firma que acaba de llegar ([quien] es null). Cumple el destino que dice el guion. */
internal class Actuacion<T : ExpedienteResoluble>(private val guion: Guion<T>, val expediente: T, private val original: T, private val eventContext: EventContext, private val quien: Quien<T>?) {

    private val oficina = Beans.get(Oficina::class.java)

    fun haz(boton: Boton<T>) {
        boton.vaciaLoQueNoSeHaPedido(expediente)
        boton.personasQueElige().forEach { elige(it, boton) }
        boton.prepara(expediente)
        boton.destino.cumple(this)
    }

    /** Quien deja de ser la persona elegida deja de ver el expediente y lo suyo se vacía; la nueva empieza a verlo. Con una decisión que no la pide no hay nueva. */
    private fun elige(persona: PersonaElegida<T>, boton: Boton<T>) {
        val anterior = persona.campo(original)
        if (anterior?.id == persona.campo(expediente)?.id) {
            return
        }
        if (anterior != null) {
            olvidaA(anterior, persona, boton)
        }
        oficina.daElAcceso(persona, expediente)
    }

    /** La misma persona puede tener otro papel en el expediente: entonces sigue viéndolo. */
    private fun olvidaA(anterior: User, persona: PersonaElegida<T>, boton: Boton<T>) {
        if (guion.personas.none { it.campo(expediente)?.id == anterior.id }) {
            oficina.quitaElAcceso(anterior, persona, expediente)
        }
        val recienPedido = boton.preguntas.map { it.nombre }.toSet()
        (guion.loQueEscribe(persona) - recienPedido).forEach { expediente.vacia(it) }
        guion.documentos.filter { guion.loHaEmitidoSinFirmar(persona, it, expediente) }.forEach { it.descarta(expediente) }
    }

    /****************************************************************************/
    /******************************** De estado *********************************/
    /****************************************************************************/

    fun pasaA(estado: State, aviso: Aviso? = null) {
        aviso?.let { oficina.avisa(it, expediente) }
        llegaA(estado, avisandoDelTurno = true)
    }

    fun devuelveA(estado: State, porque: KFunction1<T, String?>) {
        oficina.explicaLaDevolucion(checkNotNull(guion.turnoDe(estado)), porque(expediente).orEmpty(), expediente)
        llegaA(estado, avisandoDelTurno = false)
    }

    fun borra() = quitaLosEncargos()

    fun vuelveAlOrigen(documento: Documento<T>) {
        documento.descarta(expediente)
        llegaA(guion.origenDe(documento, expediente), avisandoDelTurno = true)
    }

    private fun llegaA(estado: State, avisandoDelTurno: Boolean) {
        val turno = guion.turnoDe(estado)
        eventContext.updateState(estado)
        expediente.perfilEstado = guion.perfilDe(estado)
        if (turno !== quien) {
            cambiaDeManos(turno, avisandoDelTurno)
        } else if (esOtraPersona(turno)) {
            avisaDelTurno(turno)
        }
        if (estado.isFinal) {
            quitaLosEncargos()
        }
    }

    /** El propio tutor ha elegido a otro tutor. */
    private fun esOtraPersona(turno: Quien<T>?) = turno is PersonaElegida<T> && turno.campo(expediente)?.id != turno.campo(original)?.id

    private fun cambiaDeManos(turno: Quien<T>?, avisando: Boolean) {
        quien?.let { guion.olvidaLoDevueltoA(it, expediente) }
        if (avisando) {
            avisaDelTurno(turno)
        }
    }

    /** Al cerrarse, quien solo intervino deja de verlo. */
    private fun quitaLosEncargos() = guion.personas.forEach { persona -> persona.campo(expediente)?.let { oficina.quitaElAcceso(it, persona, expediente) } }

    private fun avisaDelTurno(turno: Quien<T>?) {
        if (turno != null && turno.estaFueraDeLaOficina && estaEnLaOficina(turno) == false) {
            oficina.avisaDelTurno(turno, expediente)
        }
    }

    /** En papel, a quien le toca es a quien lo registró en la oficina. */
    private fun estaEnLaOficina(turno: Quien<T>) = turno === Quien.SOLICITANTE && guion.esEnPapel(expediente)

    /****************************************************************************/
    /****************************** De documentos *******************************/
    /****************************************************************************/

    fun emite(documento: Documento<T>) {
        val firmas = firmasDe(documento)
        firmas.filterIsInstance<Firma.EnBandeja<T>>().forEach { oficina.firmante(it, expediente) } // Si falta alguno, que se sepa antes de que firme el primero.
        val escaneado = escaneadoDe(documento)
        val papel = documento.dibuja(expediente)
        if (escaneado == null) {
            documento.descarta(expediente)
            reparte(papel, documento, firmas)
        } else {
            guardaElBorrador(papel, documento)
            completa(Papel(escaneado), documento, escaneado.createdOn)
        }
    }

    private fun firmasDe(documento: Documento<T>): List<Firma<T>> {
        val firmas = documento.lasQueTocan(expediente)
        return if (firmas.isNotEmpty() || documento.sinFirma != null) firmas else noSePuedeSeguir(expediente, "no le toca a nadie firmar %s", documento.comoSeLlama)
    }

    /** Solo el de la solicitud en papel: de los demás, lo que hubiera es de la vez anterior. */
    private fun escaneadoDe(documento: Documento<T>) = if (guion.loFirmaAMano(documento, expediente) && guion.seAdjuntaAntesDeEmitirlo(documento)) documento.campos.lee(expediente, documento.campos.firmado) else null

    fun reparte(papel: Papel, documento: Documento<T>, quedan: List<Firma<T>>) {
        if (quedan.isEmpty()) {
            completa(papel, documento, if (documento.sinFirma == null) fechaDeLaFirma(papel, documento) else null)
        } else {
            quedan.first().recibe(papel, documento, quedan.drop(1), this)
        }
    }

    fun firmadoConCertificado(papel: Papel, firma: Firma.ConCertificado<T>) = Papel(oficina.firmaConElCertificadoDelCentro(papel.pdf, firma.cargo, firma.hueco, expediente))

    fun esperaLaBandeja(papel: Papel, documento: Documento<T>, firma: Firma.EnBandeja<T>) {
        guardaElBorrador(papel, documento)
        oficina.poneAFirmar(papel.fichero, documento, firma, guion.avisoDeFirmaDe(checkNotNull(firma.espera)), expediente)
        pasaA(firma.espera)
    }

    fun esperaEnPantalla(papel: Papel, documento: Documento<T>, firma: Firma.DeQuienLoEmite<T>) {
        guardaElBorrador(papel, documento)
        pasaA(checkNotNull(firma.espera))
    }

    fun recogeLaFirma(documento: Documento<T>, firma: Firma<T>) {
        val quedan = documento.firmas.dropWhile { it !== firma }.drop(1).filter { it.soloSi.seCumple(expediente) }
        if (guion.loFirmaAMano(documento, expediente)) {
            val escaneado = firmado(documento)
            return completa(Papel(escaneado), documento, escaneado.createdOn)
        }
        val papel = Papel(loQueHaFirmado(documento, firma))
        documento.campos.escribe(expediente, documento.campos.firmado, null)
        reparte(papel, documento, quedan)
    }

    /** Lo que llega de la bandeja es de la tarea de firma, no del expediente: se queda una copia. En pantalla, o lo firma ahora el servidor o ya ha llegado firmado con AutoFirma. */
    private fun loQueHaFirmado(documento: Documento<T>, firma: Firma<T>) = when (firma) {
        is Firma.DeQuienLoEmite -> oficina.firmaEnElServidor(borrador(documento), firma.hueco, expediente) ?: firmado(documento)
        else -> oficina.copia(firmado(documento))
    }

    private fun borrador(documento: Documento<T>) = checkNotNull(documento.campos.lee(expediente, documento.campos.borrador)) { "No está ${documento.comoSeLlama} que hay que firmar en el expediente ${expediente.numeroExpediente}" }

    private fun firmado(documento: Documento<T>) = checkNotNull(documento.campos.lee(expediente, documento.campos.firmado)) { "No ha llegado firmado ${documento.comoSeLlama} del expediente ${expediente.numeroExpediente}" }

    /** Falla si el PDF no lleva ninguna firma: es lo último que se mira antes de registrarlo. */
    private fun fechaDeLaFirma(papel: Papel, documento: Documento<T>): LocalDateTime = checkNotNull(oficina.fechaUltimaFirma(papel.pdf)) { "No se puede dar por completo ${documento.comoSeLlama} del expediente ${expediente.numeroExpediente}: no lleva ninguna firma" }

    private fun guardaElBorrador(papel: Papel, documento: Documento<T>) = documento.campos.escribe(expediente, documento.campos.borrador, papel.fichero, LocalDateTime.now(Convert.defaultZoneId))

    /** Firmado: se guarda, se registra, se avisa y se va a donde diga `alCompletarse`, siempre en ese orden. */
    private fun completa(papel: Papel, documento: Documento<T>, firmadoEl: LocalDateTime?) {
        guardaElCompleto(papel, documento, firmadoEl)
        oficina.registra(papel.fichero, documento, guion.loFirmaAMano(documento, expediente), expediente, eventContext)
        checkNotNull(documento.alCompletarse).cumple(this)
    }

    private fun guardaElCompleto(papel: Papel, documento: Documento<T>, firmadoEl: LocalDateTime?) {
        if (documento.sinFirma != null) {
            return guardaElBorrador(papel, documento)
        }
        documento.campos.escribe(expediente, documento.campos.firmado, papel.fichero, firmadoEl)
        if (documento.clase != Clase.ENTRADA) {
            documento.campos.escribe(expediente, documento.campos.borrador, null) // De lo que hace el centro solo vale lo firmado.
        }
    }
}

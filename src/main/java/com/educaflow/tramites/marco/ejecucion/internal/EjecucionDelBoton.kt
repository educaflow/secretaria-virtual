package com.educaflow.tramites.marco.ejecucion.internal

import com.axelor.auth.db.User
import com.axelor.inject.Beans
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.ejecucion.HistorialDelExpediente
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.quienesLoEmiten
import com.educaflow.tramites.marco.guion.vacia
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import kotlin.reflect.KFunction1

/** Un botón que alguien acaba de pulsar, o una firma que acaba de llegar ([quien] es null). Cumple el destino que dice el guion. */
internal class EjecucionDelBoton<T : ExpedienteResoluble>(private val guion: Guion<T>, private val expediente: T, private val original: T, private val eventContext: EventContext, private val quien: Quien<T>?) {

    private val oficina = Beans.get(FirmasRegistroYAvisos::class.java)
    private val emision = EmisionDeDocumentos(guion, expediente, eventContext, oficina)

    fun ejecuta(boton: Boton<T>) {
        boton.vaciaLoQueNoSeHaPedido(expediente)
        boton.personasQueElige().forEach { cambiaLaPersonaElegida(it, boton) }
        boton.haceSusCalculos(expediente)
        acabaEn(boton.destino)
    }

    private fun acabaEn(destino: Destino<T>): Unit = when (destino) {
        is Destino.VaA -> pasaA(destino.estado, destino.aviso)
        is Destino.CierraSinDocumento -> pasaA(destino.estado, destino.aviso)
        is Destino.DevuelveA -> devuelveA(destino.estado, destino.motivo)
        is Destino.Borra -> quitaLosAccesos() // El expediente lo borra el motor, después.
        is Destino.VuelveAtras -> vuelveAtras(destino.documento)
        is Destino.Emite -> acabaEn(emision.emiteYDiceAdondeVa(destino.documento))
        is Destino.FirmaRecibida -> acabaEn(emision.recogeLaFirmaYDiceAdondeVa(destino.documento, destino.firma))
        is Destino.Segun -> acabaEn(destino.ramas[destino.campo(expediente)] ?: noSePuedeSeguir(expediente, "falta por decidir %s", destino.nombreCampo))
        is Destino.Si -> acabaEn(if (destino.condicion.seCumple(expediente)) destino.entonces else destino.siNo)
        is Destino.AquiNoSeLlega -> noSePuedeSeguir(expediente, "se ha llegado a algo que no estaba previsto")
    }

    /** Quien deja de ser la persona elegida deja de ver el expediente y lo suyo se vacía; la nueva empieza a verlo. Con una decisión que no la pide no hay nueva. */
    private fun cambiaLaPersonaElegida(persona: PersonaElegida<T>, boton: Boton<T>) {
        val anterior = persona.campo(original)
        if (anterior?.id == persona.campo(expediente)?.id) {
            return
        }
        if (anterior != null) {
            quitaAlAnterior(anterior, persona, boton)
        }
        oficina.daElAcceso(persona, expediente)
    }

    /** La misma persona puede tener otro papel en el expediente: entonces sigue viéndolo. */
    private fun quitaAlAnterior(anterior: User, persona: PersonaElegida<T>, boton: Boton<T>) {
        if (guion.personas.none { it.campo(expediente)?.id == anterior.id }) {
            oficina.quitaElAcceso(anterior, persona, expediente)
        }
        val recienPedido = boton.camposPedidos.map { it.nombre }.toSet()
        (guion.camposQueSoloRellena(persona) - recienPedido).forEach { expediente.vacia(it) }
        guion.documentos.filter { loHaEmitidoSinFirmar(persona, it) }.forEach { it.descarta(expediente) }
    }

    /** Un borrador que esa persona ha dejado a medias. */
    private fun loHaEmitidoSinFirmar(persona: PersonaElegida<T>, documento: Documento<T>): Boolean = documento.esperaFirma(expediente) && quienesLoEmiten(guion.estados.values, documento) == listOf(persona)

    /****************************************************************************/
    /******************************** De estado *********************************/
    /****************************************************************************/

    private fun pasaA(estado: State, aviso: Aviso?) {
        aviso?.let { oficina.avisa(it, expediente) }
        llegaA(estado, avisandoDelTurno = true)
    }

    private fun devuelveA(estado: State, motivo: KFunction1<T, String?>) {
        oficina.explicaLaDevolucion(checkNotNull(guion.turnoDe(estado)), motivo(expediente).orEmpty(), expediente)
        llegaA(estado, avisandoDelTurno = false)
    }

    private fun vuelveAtras(documento: Documento<T>) {
        documento.descarta(expediente)
        llegaA(HistorialDelExpediente(guion).aDondeVuelve(documento, expediente), avisandoDelTurno = true)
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
            quitaLosAccesos()
        }
    }

    /** El propio tutor ha elegido a otro tutor. */
    private fun esOtraPersona(turno: Quien<T>?) = turno is PersonaElegida<T> && turno.campo(expediente)?.id != turno.campo(original)?.id

    private fun cambiaDeManos(turno: Quien<T>?, avisando: Boolean) {
        quien?.let { guion.borraElMotivoDeLaDevolucion(it, expediente) }
        if (avisando) {
            avisaDelTurno(turno)
        }
    }

    /** Al cerrarse, quien solo intervino deja de verlo. */
    fun quitaLosAccesos() = guion.personas.forEach { persona -> persona.campo(expediente)?.let { oficina.quitaElAcceso(it, persona, expediente) } }

    private fun avisaDelTurno(turno: Quien<T>?) {
        if (turno != null && turno.estaFueraDeLaOficina && estaEnLaOficina(turno) == false) {
            oficina.avisaDelTurno(turno, expediente)
        }
    }

    /** En papel, a quien le toca es a quien lo registró en la oficina. */
    private fun estaEnLaOficina(turno: Quien<T>) = turno === Quien.SOLICITANTE && guion.vaEnPapel(expediente)
}

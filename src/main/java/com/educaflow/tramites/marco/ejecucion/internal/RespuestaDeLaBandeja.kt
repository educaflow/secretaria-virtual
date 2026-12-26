package com.educaflow.tramites.marco.ejecucion.internal

import com.axelor.db.JpaRepository
import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.i18n.I18n
import com.axelor.inject.Beans
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma
import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.tramitador.service.TramitadorService
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil
import com.educaflow.tramites.marco.guion.FIRMAR
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.RECHAZAR_FIRMA
import com.educaflow.tramites.shared.callback.ReferenciaEstadoExpediente

/** Alguien ha firmado o rechazado en su bandeja: se dispara en el motor el evento de sistema que le corresponde, como si fuera un botón. */
internal class RespuestaDeLaBandeja<T : ExpedienteResoluble>(private val guion: Guion<T>, private val tareaFirma: TareaFirma, private val referencia: ReferenciaEstadoExpediente) {

    private val expediente: T = checkNotNull(JpaRepository.of(guion.modelo).find(referencia.idExpediente)) { "No existe el expediente id=${referencia.idExpediente} de la tarea de firma id=${tareaFirma.id}" }
    private val estado = ExpedienteUtil.getState(expediente)

    /** Null si el expediente ya no está esperando ninguna firma: el motor rechazará el evento por el uidEstado. */
    private val documento = guion.estados[estado]?.documentoQueSeFirma()

    fun disparaElEvento() = when (tareaFirma.estadoTareaFirma) {
        EstadoTareaFirma.FIRMADO -> firman()
        EstadoTareaFirma.RECHAZADO -> rechazan()
        else -> error("La tarea de firma id=${tareaFirma.id} no está ni firmada ni rechazada: ${tareaFirma.estadoTareaFirma}")
    }

    private fun firman() {
        val firmado = tareaFirma.documentosFirma.first().documentoFirmado
        disparaElEvento(FIRMAR, documento?.let { mapOf(it.campos.firmado to mapOf("id" to firmado.id)) }.orEmpty())
    }

    private fun rechazan() {
        val motivo = tareaFirma.motivoRechazo.orEmpty().ifBlank { I18n.get("no ha indicado el motivo") }
        ExpedienteNotasUtil.addNote(expediente, I18n.get("Rechazo firmar %s: %s").format(I18n.get(documento?.comoSeLlama ?: "el documento"), motivo))
        disparaElEvento(RECHAZAR_FIRMA, emptyMap())
    }

    /** El EventContext lleva el uidEstado de cuando se puso a firmar, como la pantalla, para que el motor la rechace si el expediente ya ha seguido adelante. */
    private fun disparaElEvento(evento: String, datos: Map<String, Any>) {
        val eventContext = EventContext(expediente, estado.profile, referencia.uidEstado, Beans.get(ModelServiceFactory::class.java))
        try {
            Beans.get(TramitadorService::class.java).triggerEvent(expediente, evento, datos, eventContext)
        } catch (ex: BusinessException) {
            throw IllegalStateException("No se ha podido disparar el evento $evento del expediente ${expediente.numeroExpediente}: ${ex.businessMessages}", ex)
        }
    }
}

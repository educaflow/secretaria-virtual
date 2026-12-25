package com.educaflow.tramites.marco.prueba

import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.TipoExpedienteStates
import java.util.Optional

/** Los estados del trámite de prueba, como los generaría su TipoExpedienteInstance.xml. */
object States : TipoExpedienteStates {

    private val fases = mutableListOf<Fase>()

    private class Fase(private val codigo: String) : Phase {
        val estados = mutableListOf<State>()

        init {
            fases += this
        }

        override fun getCode() = codigo

        override fun getName() = codigo

        override fun getStates() = estados

        fun estado(codigo: String, perfil: Profile?, vararg eventos: String): State = Estado(this, codigo, perfil, eventos.toSet(), false).also { estados += it }

        fun final(codigo: String): State = Estado(this, codigo, null, emptySet(), true).also { estados += it }
    }

    private class Estado(private val fase: Phase, private val codigo: String, private val perfil: Profile?, private val eventos: Set<String>, private val esFinal: Boolean) : State {

        override fun getPhase() = fase

        override fun getCode() = codigo

        override fun getName() = codigo

        override fun getProfile() = perfil

        override fun getEvents() = eventos

        override fun getSystemEvents() = eventos.intersect(setOf("FIRMAR", "RECHAZAR_FIRMA"))

        override fun isFinal() = esFinal
    }

    private val entrada = Fase("ENTRADA")
    val ESCANEADO = entrada.estado("PENDIENTE_DOCUMENTO_ESCANEADO", Profile.TRAMITADOR, "DELETE", "CONTINUAR", "CERRAR_SIN_CORREGIR")
    val DATOS = entrada.estado("ENTRADA_DATOS", null, "DELETE", "BACK", "GUARDAR_DATOS", "CERRAR_SIN_CORREGIR")
    val PRESENTACION = entrada.estado("PENDIENTE_PRESENTACION", null, "BACK", "PRESENTAR", "CERRAR_SIN_CORREGIR")

    private val verificacion = Fase("VERIFICACION")
    val VERIFICACION = verificacion.estado("PENDIENTE_VERIFICACION", Profile.TRAMITADOR, "VERIFICAR")

    private val informe = Fase("INFORME")
    val INFORME = informe.estado("PENDIENTE_INFORME", null, "INFORMAR", "CEDER", "REASIGNAR")
    val FIRMA_TUTOR = informe.estado("PENDIENTE_FIRMA_TUTOR", null, "BACK", "FIRMAR_INFORME", "RETOMAR", "CAMBIAR_TUTOR")
    val FIRMA_INSTRUCTOR = informe.estado("PENDIENTE_FIRMA_INSTRUCTOR", null, "FIRMAR", "RECHAZAR_FIRMA")

    private val resolucion = Fase("RESOLUCION")
    val RESOLUCION = resolucion.estado("PENDIENTE_RESOLUCION", Profile.AUDITOR, "RESOLVER")
    val FIRMA_JEFATURA = resolucion.estado("PENDIENTE_FIRMA_JEFATURA", Profile.AUDITOR, "BACK", "FIRMAR_RESOLUCION")
    val FIRMA_SECRETARIO = resolucion.estado("PENDIENTE_FIRMA_SECRETARIO", null, "FIRMAR", "RECHAZAR_FIRMA")
    val FIRMA_DIRECTOR = resolucion.estado("PENDIENTE_FIRMA_DIRECTOR", null, "FIRMAR", "RECHAZAR_FIRMA")

    private val pago = Fase("PAGO")
    val FACTURA = pago.estado("PENDIENTE_FACTURA", null, "APORTAR_FACTURA", "CERRAR_POR_PLAZO")
    val ORGANISMO = pago.estado("PENDIENTE_ORGANISMO", Profile.TRAMITADOR, "INCORPORAR_RESPUESTA")

    private val cierre = Fase("CIERRE")
    val CONCEDIDA = cierre.final("CONCEDIDA")
    val DENEGADA = cierre.final("DENEGADA")
    val SIN_CORREGIR = cierre.final("SIN_CORREGIR")
    val SIN_FACTURA = cierre.final("SIN_FACTURA")

    override fun getPhase(phaseCode: String): Optional<Phase> = Optional.ofNullable(fases.find { it.code == phaseCode })

    override fun getState(phaseCode: String, stateCode: String): Optional<State> = Optional.ofNullable(states.find { it.phase.code == phaseCode && it.code == stateCode })

    override fun getPhases(): List<Phase> = fases

    override fun getStates(): List<State> = fases.flatMap { it.estados }
}

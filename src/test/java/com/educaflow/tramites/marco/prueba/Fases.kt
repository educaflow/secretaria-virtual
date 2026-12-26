package com.educaflow.tramites.marco.prueba

import com.educaflow.base.infrastructure.validation.engine.BeanValidationRules
import com.educaflow.subsystem.expedientes.db.Expediente
import com.educaflow.subsystem.expedientes.db.TipoExpediente
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.PhaseEventManager
import com.educaflow.subsystem.tramitador.tramitacion.internal.ExpedienteLocator
import com.educaflow.subsystem.tramitador.tramitacion.validation.BeanValidationRulesForStateAndEvent
import com.educaflow.subsystem.tramitador.tramitacion.validation.StateEventValidator
import com.educaflow.tramites.marco.ejecucion.EjecucionDelTramite
import com.educaflow.tramites.marco.TramiteConSolicitud
import com.google.inject.Injector

// Lo que en un trámite de la aplicación escribe GeneradorDeTramites, aquí a mano: así el servidor se prueba aunque el generador se estropee.

/** El guion que se está tramitando. Todos usan los mismos estados y eventos, los de [States]. */
internal var enCurso: TramiteConSolicitud<Ayuda> = Tramite

internal class Alta : InitialEventManager<Ayuda> {
    override fun triggerInitialEvent(contexto: InitialEventContext<Ayuda>) = EjecucionDelTramite(enCurso.guion).empieza(contexto)
}

internal open class Fase(private val codigo: String) : PhaseEventManager<Ayuda>(Ayuda::class.java) {

    override fun triggerEvent(evento: String, expediente: Ayuda, original: Ayuda, eventContext: EventContext) = enCurso.atiende(codigo, evento, expediente, original, eventContext)

    override fun onEnterState(expediente: Ayuda, eventContext: EventContext) = Unit
}

/** El motor busca un método por estado y evento, y de sus reglas saca qué campos admite del navegador. */
@Suppress("unused")
internal class Validador : StateEventValidator {

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventContinuar(): BeanValidationRules = enCurso.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "CONTINUAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteDocumentoEscaneadoInEventCerrarSinCorregir(): BeanValidationRules = enCurso.reglas("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO", "CERRAR_SIN_CORREGIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventCerrarSinCorregir(): BeanValidationRules = enCurso.reglas("ENTRADA", "ENTRADA_DATOS", "CERRAR_SIN_CORREGIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventCerrarSinCorregir(): BeanValidationRules = enCurso.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "CERRAR_SIN_CORREGIR")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventBack(): BeanValidationRules = enCurso.reglas("ENTRADA", "ENTRADA_DATOS", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStateEntradaDatosInEventGuardarDatos(): BeanValidationRules = enCurso.reglas("ENTRADA", "ENTRADA_DATOS", "GUARDAR_DATOS")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventBack(): BeanValidationRules = enCurso.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendientePresentacionInEventPresentar(): BeanValidationRules = enCurso.reglas("ENTRADA", "PENDIENTE_PRESENTACION", "PRESENTAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteVerificacionInEventVerificar(): BeanValidationRules = enCurso.reglas("VERIFICACION", "PENDIENTE_VERIFICACION", "VERIFICAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventInformar(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_INFORME", "INFORMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventCeder(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_INFORME", "CEDER")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteInformeInEventReasignar(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_INFORME", "REASIGNAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaTutorInEventBack(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_FIRMA_TUTOR", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaTutorInEventFirmarInforme(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_FIRMA_TUTOR", "FIRMAR_INFORME")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaTutorInEventRetomar(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_FIRMA_TUTOR", "RETOMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaTutorInEventCambiarTutor(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_FIRMA_TUTOR", "CAMBIAR_TUTOR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInstructorInEventFirmar(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_FIRMA_INSTRUCTOR", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaInstructorInEventRechazarFirma(): BeanValidationRules = enCurso.reglas("INFORME", "PENDIENTE_FIRMA_INSTRUCTOR", "RECHAZAR_FIRMA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteResolucionInEventResolver(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_RESOLUCION", "RESOLVER")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaJefaturaInEventBack(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_FIRMA_JEFATURA", "BACK")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaJefaturaInEventFirmarResolucion(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_FIRMA_JEFATURA", "FIRMAR_RESOLUCION")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaSecretarioInEventFirmar(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_FIRMA_SECRETARIO", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaSecretarioInEventRechazarFirma(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_FIRMA_SECRETARIO", "RECHAZAR_FIRMA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDirectorInEventFirmar(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_FIRMA_DIRECTOR", "FIRMAR")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFirmaDirectorInEventRechazarFirma(): BeanValidationRules = enCurso.reglas("RESOLUCION", "PENDIENTE_FIRMA_DIRECTOR", "RECHAZAR_FIRMA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFacturaInEventAportarFactura(): BeanValidationRules = enCurso.reglas("PAGO", "PENDIENTE_FACTURA", "APORTAR_FACTURA")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteFacturaInEventCerrarPorPlazo(): BeanValidationRules = enCurso.reglas("PAGO", "PENDIENTE_FACTURA", "CERRAR_POR_PLAZO")

    @BeanValidationRulesForStateAndEvent
    fun getForStatePendienteOrganismoInEventIncorporarRespuesta(): BeanValidationRules = enCurso.reglas("PAGO", "PENDIENTE_ORGANISMO", "INCORPORAR_RESPUESTA")
}

/** Para que el motor encuentre lo de arriba sin una clase de cada tipo por fase. */
@Suppress("UNCHECKED_CAST")
internal class Localizador(injector: Injector) : ExpedienteLocator(injector) {

    override fun getTipoExpedienteStates(tipoExpediente: TipoExpediente) = States

    override fun getPhaseEventManager(tipoExpediente: TipoExpediente, phaseCode: String) = Fase(phaseCode)

    override fun getStateEventValidator(tipoExpediente: TipoExpediente, phaseCode: String) = Validador()

    override fun getInitialEventManager(tipoExpediente: TipoExpediente) = Alta()

    override fun getModelClass(tipoExpediente: TipoExpediente): Class<out Expediente> = Ayuda::class.java
}

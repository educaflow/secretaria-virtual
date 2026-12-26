package com.educaflow.tramites.marco.ejecucion

import com.axelor.i18n.I18n
import com.educaflow.base.infrastructure.validation.engine.BeanValidationRules
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext
import com.educaflow.tramites.marco.comprobacion.ComprobacionDelGuion
import com.educaflow.tramites.marco.ejecucion.internal.EjecucionDelBoton
import com.educaflow.tramites.marco.ejecucion.internal.PermisoParaPulsar
import com.educaflow.tramites.marco.ejecucion.internal.RespuestaDeLaBandeja
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.shared.callback.ReferenciaEstadoExpediente

/** Lo que pasa con un expediente de verdad: se da de alta, alguien pulsa un botón o llega una firma. Es la puerta por la que entran las clases generadas. */
internal class EjecucionDelTramite<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    @Throws(BusinessException::class)
    fun alta(contexto: InitialEventContext<T>) {
        ComprobacionDelGuion.exigeQueEsteBien(guion)
        empieza(contexto)
    }

    /** El alta sin comprobar que el trámite esté bien escrito. */
    @Throws(BusinessException::class)
    fun empieza(contexto: InitialEventContext<T>) {
        val expediente = contexto.expediente
        exigeQueSePuedaEmpezarAsi(expediente)
        guion.ponLosValoresIniciales(expediente)
        val estado = guion.estadoInicial(expediente)
        contexto.updateState(estado)
        expediente.perfilEstado = guion.perfilDe(estado)
    }

    private fun exigeQueSePuedaEmpezarAsi(expediente: T) {
        if (guion.admitePapel == false && expediente.presentadoEnPapel == true) {
            throw BusinessException(I18n.get("Este trámite solo se puede presentar por la web, no en papel"))
        }
        if (guion.admiteRepresentacion == false && expediente.presentadoEnRepresentacion == true) {
            throw BusinessException(I18n.get("Este trámite no se puede presentar en representación de otra persona"))
        }
    }

    @Throws(BusinessException::class)
    fun atiende(fase: String, evento: String, expediente: T, original: T, eventContext: EventContext) {
        val boton = estado(fase, checkNotNull(original.codeState)).botonDelEvento(evento)
        val permiso = PermisoParaPulsar(guion)
        try {
            permiso.exige(boton, expediente, original)
            permiso.exigeQueSigaValiendo(boton, expediente)
            EjecucionDelBoton(guion, expediente, original, eventContext, boton.loPulsa).ejecuta(boton)
        } finally {
            expediente.claveCertificado = null
        }
    }

    /** Lo llama el subsistema de firmas a través de la clase de la fase que espera la firma. */
    fun recibeLaFirma(tareaFirma: TareaFirma, callBackData: Any) = RespuestaDeLaBandeja(guion, tareaFirma, callBackData as ReferenciaEstadoExpediente).disparaElEvento()

    fun reglas(fase: String, estado: String, evento: String) = BeanValidationRules(estado(fase, estado).botonDelEvento(evento).reglas())

    private fun estado(fase: String, estado: String) = guion.estados.getValue(guion.states.getState(fase, estado).orElseThrow())
}

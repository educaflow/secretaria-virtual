package com.educaflow.tramites.marco.ejecucion

import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.inject.Beans
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.security.service.PerfilesUsuarioService
import com.educaflow.subsystem.tramitador.service.TramitadorService
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil
import com.educaflow.tramites.marco.ejecucion.internal.PermisoParaPulsar
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.ES_DEL_CENTRO
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.LE_TOCA

/** Lo contesta el mismo código que lo exige al pulsar, así que la pantalla no puede ofrecer otra cosa. */
internal class BotonesDisponibles<T : ExpedienteResoluble>(private val guion: Guion<T>, private val expediente: T) {

    private val permiso = PermisoParaPulsar(guion)
    private val estado = guion.estados[ExpedienteUtil.getState(expediente)]
    private val posibles: List<Boton<T>> = estado?.botonesQuePulsaAlguien().orEmpty()

    val botones: List<Boton<T>> by lazy { posibles.filter { dejaElMotor(it) && sinQueja { permiso.exige(it, expediente, expediente) } } }

    fun camposDePantalla(): Map<String, Boolean> = posibles.associate { it.campoDePantalla to (it in botones) } + mapOf(LE_TOCA to leToca(), ES_DEL_CENTRO to esDelCentro())

    /** Los que están en un panel del trámite, que no sabe cuándo son obligatorios. */
    fun obligatorios(): List<String> = botones.flatMap { it.camposPedidos }.filter { it.esObligatorioSinCondiciones() }.map { it.nombre }.distinct()

    private fun leToca() = estado?.turno?.let { sinQueja { it.exigeSerlo(expediente, expediente) } } == true

    /** Quien solo lo ha creado no es del centro, aunque en papel lo haya creado la oficina: esa tiene además su perfil. */
    private fun esDelCentro() = SecurityUtil.isAdmin(SecurityUtil.getUser()) || Beans.get(PerfilesUsuarioService::class.java).getPerfilesSobreExpediente(expediente, SecurityUtil.getUser()).any { it != Profile.CREADOR }

    private fun dejaElMotor(boton: Boton<T>) = Beans.get(TramitadorService::class.java).validateTriggerEvent(expediente, boton.evento, emptyMap(), EventContext(expediente, expediente.perfilEstado, expediente.uidEstado, Beans.get(ModelServiceFactory::class.java))).isEmpty

    private fun sinQueja(comprobacion: () -> Unit) = try {
        comprobacion()
        true
    } catch (ex: BusinessException) {
        false
    }
}

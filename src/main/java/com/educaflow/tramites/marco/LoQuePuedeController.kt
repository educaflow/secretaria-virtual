package com.educaflow.tramites.marco

import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.inject.Beans
import com.axelor.meta.CallMethod
import com.axelor.rpc.ActionRequest
import com.axelor.rpc.ActionResponse
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.security.service.PerfilesUsuarioService
import com.educaflow.subsystem.tramitador.service.TramitadorService
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil

internal const val LE_TOCA = "leToca"
internal const val ES_DEL_CENTRO = "esDelCentro"

/** Al abrir una pantalla le dice qué puede hacer quien la mira. El `_profile` no sirve para saberlo: se abre con uno solo, y la misma persona puede ser jefe de estudios y a la vez quien lo pidió. */
class LoQuePuedeController {

    @CallMethod
    fun loQuePuede(request: ActionRequest, response: ActionResponse) {
        val expediente = ExpedienteUtil.getExpedienteFromIdExpediente((request.context["id"] as Number).toLong()) as ExpedienteResoluble
        val loQuePuede = LoQuePuede(Guion.de(expediente), expediente)
        loQuePuede.enPantalla().forEach { (campo, valor) -> response.setValue(campo, valor) }
        loQuePuede.obligatorios().forEach { response.setAttr(it, "required", true) }
    }
}

/** Lo contesta el mismo código que lo exige al pulsar, así que la pantalla no puede ofrecer otra cosa. */
internal class LoQuePuede<T : ExpedienteResoluble>(private val guion: Guion<T>, private val expediente: T) {

    private val estado = guion.estados[ExpedienteUtil.getState(expediente)]
    private val posibles: List<Boton<T>> = estado?.deAlguien().orEmpty()

    val botones: List<Boton<T>> by lazy { posibles.filter { dejaElMotor(it) && sinQueja { guion.exigeQuePueda(it, expediente, expediente) } } }

    fun enPantalla(): Map<String, Boolean> = posibles.associate { it.puede to (it in botones) } + mapOf(LE_TOCA to leToca(), ES_DEL_CENTRO to esDelCentro())

    /** Los que están en un panel del trámite, que no sabe cuándo son obligatorios. */
    fun obligatorios(): List<String> = botones.flatMap { it.preguntas }.filter { it.hayQueRellenarloSiempre() }.map { it.nombre }.distinct()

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

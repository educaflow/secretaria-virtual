package com.educaflow.tramites.marco

import com.axelor.meta.CallMethod
import com.axelor.rpc.ActionRequest
import com.axelor.rpc.ActionResponse
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil
import com.educaflow.tramites.marco.ejecucion.BotonesDisponibles
import com.educaflow.tramites.marco.guion.Guion

/** Al abrir una pantalla le dice qué puede hacer quien la mira. El `_profile` no sirve para saberlo: se abre con uno solo, y la misma persona puede ser jefe de estudios y a la vez quien lo pidió. */
class BotonesDisponiblesController {

    @CallMethod
    fun botonesDisponibles(request: ActionRequest, response: ActionResponse) {
        val expediente = ExpedienteUtil.getExpedienteFromIdExpediente((request.context["id"] as Number).toLong()) as ExpedienteResoluble
        val loQuePuede = BotonesDisponibles(guionDe(expediente), expediente)
        loQuePuede.camposDePantalla().forEach { (campo, valor) -> response.setValue(campo, valor) }
        loQuePuede.obligatorios().forEach { response.setAttr(it, "required", true) }
    }
}

/** El trámite está en el mismo paquete que el `States` de su versión. */
@Suppress("UNCHECKED_CAST")
internal fun <T : ExpedienteResoluble> guionDe(expediente: T): Guion<T> {
    val paquete = ExpedienteUtil.getTipoExpedienteStates(expediente.tipoExpediente).javaClass.packageName
    return (Class.forName("$paquete.Tramite").kotlin.objectInstance as TramiteConSolicitud<T>).guion
}

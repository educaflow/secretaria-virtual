package com.educaflow.tramites.marco.vocabulario

import com.educaflow.subsystem.common.db.CargoCodigo
import kotlin.reflect.KFunction1

/**
 * Un correo y un SMS, además de los que el marco manda solo. Detrás del [texto] va lo que se haya escrito en el campo [motivo]: el motivo del rechazo.
 *
 * Es para quien presentó la solicitud (en papel, para el interesado, que no puede abrir el expediente) o, si se dice [paraElCargo], para quienes tengan ese cargo en el centro.
 */
class Aviso(val asunto: String, val texto: String, motivo: KFunction1<*, String?>? = null, internal val paraElCargo: CargoCodigo? = null) {
    internal val campoDelMotivo = motivo?.nombreDelCampo()
}

package com.educaflow.tramites.marco

import com.axelor.auth.db.User
import com.axelor.i18n.I18n
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Centro
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.tramites.shared.controlacceso.ControlAccesoExpediente
import kotlin.reflect.KFunction1

/** A quién le toca actuar en un estado o quién puede pulsar un botón. [perfil] es el `profile` del estado en el XML. */
sealed class Quien<in T : ExpedienteResoluble>(internal val enFrase: String, internal val perfil: Profile) {

    /** El [original] es el expediente como estaba antes de pulsar: nadie se da permiso a sí mismo cambiando un campo. */
    @Throws(BusinessException::class)
    internal abstract fun exigeSerlo(expediente: T, original: T)

    /** A quién se escribe para avisarle. */
    internal open fun datos(expediente: T): Persona = expediente.personaSolicitante

    /** Quien está fuera de la oficina no mira la aplicación cada día: cuando le llega el turno se le avisa. */
    internal open val estaFueraDeLaOficina = true

    /** Quien no lo es solo ve lo suyo y los documentos: ni las decisiones intermedias ni los informes. */
    internal open val esDelCentro = true

    private object Solicitante : Quien<ExpedienteResoluble>("quien presenta la solicitud", Profile.CREADOR) {
        override val esDelCentro = false

        override fun exigeSerlo(expediente: ExpedienteResoluble, original: ExpedienteResoluble) = ControlAccesoExpediente.exigeSerElCreador(expediente, "Solo puede actuar en sus propias solicitudes")
    }

    private class DeLaOficina(enFrase: String, perfil: Profile) : Quien<ExpedienteResoluble>(enFrase, perfil) {
        override val estaFueraDeLaOficina = false

        // Sin exención para el administrador, que el motor deja pasar en cualquier estado.
        override fun exigeSerlo(expediente: ExpedienteResoluble, original: ExpedienteResoluble) {
            ControlAccesoExpediente.exigePertenecerAlCentroDelExpediente(expediente, "Solo puede tramitar expedientes de su propio centro")
            ControlAccesoExpediente.exigeOstentarElPerfil(expediente, perfil, "No le corresponde a usted este paso del expediente")
        }
    }

    /** Quien tiene, en el centro del expediente, un cargo que en la aplicación no trae perfil propio. Se lo da el `<acl>` de la ficha del trámite; el generador dice qué línea hace falta. */
    internal class DeUnCargo(enFrase: String, val cargo: CargoCodigo) : Quien<ExpedienteResoluble>(enFrase, Profile.AUDITOR) {
        override val estaFueraDeLaOficina = false

        override fun exigeSerlo(expediente: ExpedienteResoluble, original: ExpedienteResoluble) {
            if (SecurityUtil.getUser().tieneElCargo(expediente.centro, cargo) == false) {
                throw BusinessException(I18n.get("Este paso del expediente solo lo puede dar %s").format(enFrase))
            }
        }
    }

    companion object {
        /** Quien creó el expediente. En papel es la persona de la oficina que lo registró. */
        val SOLICITANTE: Quien<ExpedienteResoluble> = Solicitante

        /** Los administrativos si el trámite es de alumnos y la jefatura de estudios si es de profesores: sale del `tipoUsuario` del TramiteInstance.xml. */
        val UNIDAD_TRAMITADORA: Quien<ExpedienteResoluble> = DeLaOficina("la unidad tramitadora", Profile.TRAMITADOR)
        val SECRETARIO: Quien<ExpedienteResoluble> = DeLaOficina("el secretario", Profile.SECRETARIO)
        val DIRECTOR: Quien<ExpedienteResoluble> = DeLaOficina("el director", Profile.DIRECTOR)

        /** En los trámites de alumnos: en los de profesores la jefatura ya es la [UNIDAD_TRAMITADORA]. */
        val JEFATURA_ESTUDIOS: Quien<ExpedienteResoluble> = DeUnCargo("la jefatura de estudios", CargoCodigo.JEFE_ESTUDIOS)
        val VICEDIRECTOR: Quien<ExpedienteResoluble> = DeUnCargo("el vicedirector", CargoCodigo.VICEDIRECTOR)
        val VICESECRETARIO: Quien<ExpedienteResoluble> = DeUnCargo("el vicesecretario", CargoCodigo.VICESECRETARIO)
    }
}

/** Una persona concreta que alguien elige con `elige(…)`: actúa ella y nadie más que tenga su mismo perfil. */
class PersonaElegida<T : ExpedienteResoluble> internal constructor(
    internal val campo: KFunction1<T, User?>,
    enFrase: String,
    internal val tipo: TipoUsuarioCodigo?,
    internal val cargo: CargoCodigo?,
) : Quien<T>(enFrase, Profile.COLABORADOR) {

    internal val nombreCampo = campo.nombreDelCampo()

    override fun datos(expediente: T) = (campo(expediente) ?: noSePuedeSeguir(expediente, "falta por elegir %s", enFrase)).copiaSusDatosEn(Persona())

    override fun exigeSerlo(expediente: T, original: T) {
        if (campo(original)?.id != SecurityUtil.getUser().id) {
            throw BusinessException(I18n.get("Este paso del expediente solo lo puede dar %s").format(enFrase))
        }
    }

    /** Sin elegir lo rechaza el obligatorio, no esto. */
    internal fun sirve(expediente: T): Boolean {
        val elegido = campo(expediente) ?: return true
        return elegido.perteneceAlCentro(expediente.centro) && tieneElTipo(elegido, expediente) && tieneElCargo(elegido, expediente)
    }

    private fun tieneElTipo(usuario: User, expediente: T) = tipo == null || usuario.tieneTipoUsuario(expediente.centro, tipo)

    private fun tieneElCargo(usuario: User, expediente: T) = cargo == null || usuario.tieneElCargo(expediente.centro, cargo)

    /** Lo mismo que [sirve], para que la pantalla solo ofrezca a quien vale. */
    internal val filtroEnPantalla: String
        get() {
            val conSuTipo = tipo?.let { "EXISTS (SELECT 1 FROM CentroUsuarioTipoUsuario t WHERE t.centroUsuario = cu AND t.tipoUsuario.codigo = '$it')" }
            val conSuCargo = cargo?.let { "EXISTS (SELECT 1 FROM CentroUsuarioCargo c WHERE c.centroUsuario = cu AND c.cargo.code = '$it')" }
            val condiciones = listOfNotNull("cu.centro = :centro", conSuTipo, conSuCargo).joinToString(" AND ")
            return "self.id IN (SELECT cu.usuario.id FROM CentroUsuario cu WHERE $condiciones)"
        }
}

/** «al secretario», «a la jefatura de estudios». */
internal fun String.conLaA() = if (startsWith("el ")) "al ${removePrefix("el ")}" else "a $this"

internal val CargoCodigo.enFrase get() = if (this == CargoCodigo.JEFE_ESTUDIOS) "la jefatura de estudios" else "el ${name.lowercase()}"

private fun User.tieneElCargo(centro: Centro, cargo: CargoCodigo) = getCentroUsuario(centro)?.centroUsuarioCargo.orEmpty().any { it.cargo.code == cargo }

internal fun User.copiaSusDatosEn(persona: Persona): Persona = persona.also {
    it.nombre = nombre
    it.apellidos = apellidos
    it.dni = dni
    it.email = email
    it.telefono = telefono
}

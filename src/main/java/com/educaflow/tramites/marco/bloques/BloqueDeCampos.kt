package com.educaflow.tramites.marco.bloques

import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.infrastructure.validation.rules.Dni
import com.educaflow.base.infrastructure.validation.rules.FileMaxSize
import com.educaflow.base.infrastructure.validation.rules.FileType
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MinLength
import com.educaflow.base.infrastructure.validation.rules.Phone
import com.educaflow.base.infrastructure.validation.rules.PostalCode
import com.educaflow.base.infrastructure.validation.rules.Required
import com.educaflow.base.infrastructure.validation.rules.SizeUnit
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.ejecucion.HistorialDelExpediente
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.ReglaPropia
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.LETRAS_QUE_CABEN
import com.educaflow.tramites.marco.vocabulario.PDF
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Plazo
import com.educaflow.tramites.marco.vocabulario.ReglasDePersonas
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.esUnTextoCorto
import com.educaflow.tramites.marco.vocabulario.siempre
import com.educaflow.tramites.marco.vocabulario.todas
import java.time.LocalDate
import kotlin.reflect.KFunction1

@DslMarker
annotation class Bloque

/** Lo que pide un botón. Todo campo es obligatorio mientras no se diga otra cosa, y lo que no se pide el servidor no lo acepta. */
@Bloque
open class BloqueDeCampos<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, private val camposPedidos: MutableList<CampoPedido<T>>, private val condiciones: List<Condicion<T>>) {

    /** Un texto corto sin `MaxLength` lleva el que cabe en la base de datos. Para lo que no digan las [reglas] está [CampoConReglas.cumple]. */
    fun <V> campo(campo: KFunction1<T, V>, vararg reglas: ValidationRule, obligatorio: Condicion<T> = siempre): CampoConReglas<T, V> {
        reglas.filterIsInstance<Plazo>().forEach { plazo -> plazo.cuandoSePresenta = { HistorialDelExpediente(guion).fechaDePresentacion(comoExpediente(it)) } }
        val tope = listOf(MaxLength(LETRAS_QUE_CABEN)).filter { campo.esUnTextoCorto() && reglas.none { it is MaxLength } }
        return CampoConReglas(CampoPedido(campo, condiciones.todas(), obligatorio, reglas.toList() + tope).also { camposPedidos += it })
    }

    @Suppress("UNCHECKED_CAST")
    private fun comoExpediente(bean: Any) = bean as T

    /** Hoy, o el día en que se presentó por primera vez si se ha devuelto para corregir. Es lo que hay que usar en un `cumple` que mire un plazo. */
    fun fechaDePresentacion(expediente: T): LocalDate = HistorialDelExpediente(guion).fechaDePresentacion(expediente)

    /** Un texto que alguien redacta: el motivo, el informe, los hechos… */
    fun texto(campo: KFunction1<T, String?>, minimo: Int = 10, maximo: Int = 1000, obligatorio: Condicion<T> = siempre): CampoConReglas<T, String?> {
        val longitud = if (minimo > 0) arrayOf(MinLength(minimo), MaxLength(maximo)) else arrayOf(MaxLength(maximo))
        return campo(campo, *longitud, obligatorio = obligatorio)
    }

    fun adjunto(campo: KFunction1<T, MetaFile?>, tipos: List<String> = PDF, maximoMB: Int = 10, obligatorio: Condicion<T> = siempre) = campo(campo, FileType(tipos), FileMaxSize(maximoMB, SizeUnit.MB), obligatorio = obligatorio)

    /** Quien pulsa el botón elige a la persona: se comprueba que sirve, se le da acceso al expediente y se le quita a la que hubiera antes. */
    fun elige(persona: PersonaElegida<T>) {
        val vale = comprobacion<T>("Esa persona no puede ser ${persona.enFrase} de este expediente", persona::sirve)
        camposPedidos += CampoPedido(persona.campo, condiciones.todas(), siempre, listOf(vale), persona)
    }

    /** Lo de dentro solo se pide si se cumple la condición; si no se cumple, **se vacía**. Se mira con lo que se acaba de teclear. Para que solo deje de ser obligatorio está `obligatorio = cuando(…)`. */
    fun soloSi(condicion: Condicion<T>, pide: BloqueDeCampos<T>.() -> Unit) = BloqueDeCampos(guion, camposPedidos, condiciones + condicion).pide()

    /** Los datos de la persona interesada. Apellidos, nombre y DNI se piden siempre; aquí se dice qué más. */
    fun interesado(masDatos: BloqueDePersona.() -> Unit = {}) {
        val datos = BloqueDePersona().apply {
            campo(Persona::getApellidos, MaxLength(150))
            campo(Persona::getNombre, MaxLength(100))
            campo(Persona::getDni, Dni())
            masDatos()
        }
        val esOtra = comprobacion<T>("La persona interesada no puede tener el mismo DNI que quien presenta la solicitud: si la presenta para sí misma, cree el expediente eligiendo «Para la persona que lo presenta»", ReglasDePersonas::interesadoDistintoDelSolicitante)
        camposPedidos += CampoPedido(ExpedienteResoluble::getPersonaInteresada, siempre, siempre, listOf(esOtra) + datos.reglas)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <E> comprobacion(mensaje: String, vale: (E) -> Boolean) = ReglaPropia(mensaje) { _, expediente -> vale(expediente as E) }

    /** Lo que se puede rellenar en el panel común `solicitanteinteresada.persona-interesada`, entero: además de lo de siempre, teléfono, dirección, municipio y código postal, y el correo si quiere. */
    fun interesadoConSuContacto() = interesado {
        opcional(Persona::getEmail, MaxLength(255))
        campo(Persona::getTelefono, Phone())
        campo(Persona::getDireccion, MinLength(5), MaxLength(150))
        campo(Persona::getMunicipio)
        campo(Persona::getCp, PostalCode())
    }

    /** Solo se teclea en papel y en representación: en los demás modos el Tramitador lo restaura, y esto solo le abre la puerta. */
    internal fun solicitante(contacto: BloqueDePersona.() -> Unit) {
        val datos = BloqueDePersona().apply {
            opcional(Persona::getApellidos, MaxLength(150))
            opcional(Persona::getNombre, MaxLength(100))
            opcional(Persona::getDni)
            contacto()
        }
        val seSabeQuienEs = comprobacion<T>("Indique los apellidos, el nombre y un DNI o NIE válido de la persona que presenta la solicitud", ReglasDePersonas::tieneIdentificadoAlSolicitante)
        camposPedidos += CampoPedido(ExpedienteResoluble::getPersonaSolicitante, siempre, siempre, listOf(seSabeQuienEs) + datos.reglas)
    }
}

/** Para añadir a un campo una comprobación propia del trámite. El compilador exige que la función reciba lo que tiene que recibir. */
class CampoConReglas<T : ExpedienteResoluble, V> internal constructor(private val campoPedido: CampoPedido<T>) {

    /** [vale] recibe el valor del campo: `campo(E::getImporte).cumple("Solo puede tener dos decimales") { importe -> … }`. */
    fun cumple(mensaje: String, vale: (V & Any) -> Boolean) = cumple(mensaje) { valor, _ -> vale(valor) }

    /** Lo mismo cuando depende de otros campos o hay que consultar algo: recibe además el expediente. */
    fun cumple(mensaje: String, vale: (V & Any, T) -> Boolean): CampoConReglas<T, V> {
        @Suppress("UNCHECKED_CAST")
        campoPedido.reglas += ReglaPropia(mensaje) { valor, expediente -> vale(valor as (V & Any), expediente as T) }
        return this
    }
}

@Bloque
class BloqueDePersona internal constructor() {

    internal val reglas = mutableListOf<FieldValidationRules>()

    fun campo(campo: KFunction1<Persona, *>, vararg masReglas: ValidationRule) {
        reglas += FieldValidationRules(campo, listOf(Required()) + masReglas)
    }

    fun opcional(campo: KFunction1<Persona, *>, vararg masReglas: ValidationRule) {
        reglas += FieldValidationRules(campo, masReglas.toList())
    }
}

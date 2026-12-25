package com.educaflow.tramites.marco

import com.axelor.db.mapper.Mapper
import com.axelor.db.mapper.PropertyType
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.metafile.MetaFileHelper
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.infrastructure.validation.rules.Dni
import com.educaflow.base.infrastructure.validation.rules.FileMaxSize
import com.educaflow.base.infrastructure.validation.rules.FileType
import com.educaflow.base.infrastructure.validation.rules.IfLambda
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MinLength
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.base.infrastructure.validation.rules.Phone
import com.educaflow.base.infrastructure.validation.rules.PostalCode
import com.educaflow.base.infrastructure.validation.rules.Required
import com.educaflow.base.infrastructure.validation.rules.SizeUnit
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import java.time.LocalDate
import kotlin.reflect.KFunction
import kotlin.reflect.KFunction1
import kotlin.reflect.jvm.javaMethod

@DslMarker
annotation class Lenguaje

val PDF = listOf(MetaFileHelper.PDF_MIME_TYPE)
val PDF_O_FOTO = PDF + listOf("image/png", "image/jpeg", "image/gif")

/** Un campo que pide un botón. De aquí salen la regla del servidor, qué puede escribir el cliente, qué se vacía y cómo se pinta. */
internal class Pregunta<T : ExpedienteResoluble>(val campo: KFunction<*>, val seHace: Condicion<T>, val obligatorio: Condicion<T>, reglas: List<ValidationRule>, val persona: PersonaElegida<T>? = null) {

    /** Dónde está escrito en el Tramite.kt. */
    val linea = lineaDelTramite()

    val reglas = reglas.toMutableList()

    val nombre = campo.nombreDelCampo()

    /** Las de los datos de una persona van dentro de su campo y siempre se hacen. */
    val datosDeLaPersona = reglas.filterIsInstance<FieldValidationRules>()

    fun regla(): FieldValidationRules {
        val todas = exigencia() + reglas
        return FieldValidationRules(campo, if (seHace === siempre) todas else listOf(IfLambda(seHace.seCumple, todas)))
    }

    private fun exigencia(): List<ValidationRule> = when {
        nadaQueExigir() -> emptyList()
        obligatorio === siempre -> listOf(requerido())
        else -> listOf(IfLambda(obligatorio.seCumple, listOf(requerido())))
    }

    private fun requerido() = if (admiteElCero()) RequeridoAunqueSeaCero() else Required()

    /** El `Required` del proyecto rechaza el 0: se admite si se dice con `MinValue(0)`. */
    fun admiteElCero() = reglas.any { regla -> regla is MinValue<*> && (regla.min as? Number)?.let { it.toDouble() <= 0 } == true }

    /** No depende de lo que se haya contestado en otro campo. */
    fun hayQueRellenarloSiempre() = obligatorio === siempre && seHace === siempre && nadaQueExigir() == false

    /** Siempre que se pide, hay que contestar. */
    fun esObligatorio() = obligatorio === siempre && esUnaCasilla() == false

    /** Una casilla sin marcar ya es una respuesta, y lo de una persona lo exige cada uno de sus datos. */
    private fun nadaQueExigir() = esUnaCasilla() || datosDeLaPersona.isNotEmpty() || obligatorio === nunca

    fun esUnaCasilla() = campo.esUnaCasilla()
}

/** Lo que pide un botón. Todo campo es obligatorio mientras no se diga otra cosa, y lo que no se pide el servidor no lo acepta. */
@Lenguaje
open class Pide<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, private val preguntas: MutableList<Pregunta<T>>, private val condiciones: List<Condicion<T>>) {

    /** Un texto corto sin `MaxLength` lleva el que cabe en la base de datos. Para lo que no digan las [reglas] están [Comprobable.cumple] y [Comprobable.concuerda]. */
    fun <V> campo(campo: KFunction1<T, V>, vararg reglas: ValidationRule, obligatorio: Condicion<T> = siempre): Comprobable<T, V> {
        reglas.filterIsInstance<Plazo>().forEach { plazo -> plazo.cuandoSePresenta = { guion.fechaDePresentacion(comoExpediente(it)) } }
        val tope = listOf(MaxLength(LETRAS_QUE_CABEN)).filter { campo.esUnTextoCorto() && reglas.none { it is MaxLength } }
        return Comprobable(Pregunta(campo, condiciones.todas(), obligatorio, reglas.toList() + tope).also { preguntas += it })
    }

    @Suppress("UNCHECKED_CAST")
    private fun comoExpediente(bean: Any) = bean as T

    /** Hoy, o el día en que se presentó por primera vez si se ha devuelto para corregir. Es lo que hay que usar en un `concuerda` que mire un plazo. */
    fun fechaDePresentacion(expediente: T): LocalDate = guion.fechaDePresentacion(expediente)

    /** Un texto que alguien redacta: el motivo, el informe, los hechos… */
    fun texto(campo: KFunction1<T, String?>, minimo: Int = 10, maximo: Int = 1000, obligatorio: Condicion<T> = siempre): Comprobable<T, String?> {
        val longitud = if (minimo > 0) arrayOf(MinLength(minimo), MaxLength(maximo)) else arrayOf(MaxLength(maximo))
        return campo(campo, *longitud, obligatorio = obligatorio)
    }

    fun adjunto(campo: KFunction1<T, MetaFile?>, tipos: List<String> = PDF, maximoMB: Int = 10, obligatorio: Condicion<T> = siempre) = campo(campo, FileType(tipos), FileMaxSize(maximoMB, SizeUnit.MB), obligatorio = obligatorio)

    /** Quien pulsa el botón elige a la persona: se comprueba que sirve, se le da acceso al expediente y se le quita a la que hubiera antes. */
    fun elige(persona: PersonaElegida<T>) {
        val vale = comprobacion<T>("Esa persona no puede ser ${persona.enFrase} de este expediente", persona::sirve)
        preguntas += Pregunta(persona.campo, condiciones.todas(), siempre, listOf(vale), persona)
    }

    /** Lo de dentro solo se pide si se cumple la condición; si no se cumple, **se vacía**. Para que solo deje de ser obligatorio está `obligatorio = cuando(…)`. */
    fun soloSi(condicion: Condicion<T>, pide: Pide<T>.() -> Unit) = Pide(guion, preguntas, condiciones + condicion).pide()

    /** Los datos de la persona interesada. Apellidos, nombre y DNI se piden siempre; aquí se dice qué más. */
    fun interesado(masDatos: DatosDePersona.() -> Unit = {}) {
        val datos = DatosDePersona().apply {
            campo(Persona::getApellidos, MaxLength(150))
            campo(Persona::getNombre, MaxLength(100))
            campo(Persona::getDni, Dni())
            masDatos()
        }
        val esOtra = comprobacion<T>("La persona interesada no puede tener el mismo DNI que quien presenta la solicitud: si la presenta para sí misma, cree el expediente eligiendo «Para la persona que lo presenta»", ReglasDePersonas::interesadoDistintoDelSolicitante)
        preguntas += Pregunta(ExpedienteResoluble::getPersonaInteresada, siempre, siempre, listOf(esOtra) + datos.reglas)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <E> comprobacion(mensaje: String, vale: (E) -> Boolean) = Comprobacion(mensaje) { _, expediente -> vale(expediente as E) }

    /** Lo que se puede rellenar en el panel común `solicitanteinteresada.persona-interesada`, entero: además de lo de siempre, teléfono, dirección, municipio y código postal, y el correo si quiere. */
    fun interesadoConSuContacto() = interesado {
        opcional(Persona::getEmail, MaxLength(255))
        campo(Persona::getTelefono, Phone())
        campo(Persona::getDireccion, MinLength(5), MaxLength(150))
        campo(Persona::getMunicipio)
        campo(Persona::getCp, PostalCode())
    }

    /** Solo se teclea en papel y en representación: en los demás modos el Tramitador lo restaura, y esto solo le abre la puerta. */
    internal fun solicitante(contacto: DatosDePersona.() -> Unit) {
        val datos = DatosDePersona().apply {
            opcional(Persona::getApellidos, MaxLength(150))
            opcional(Persona::getNombre, MaxLength(100))
            opcional(Persona::getDni)
            contacto()
        }
        val seSabeQuienEs = comprobacion<T>("Indique los apellidos, el nombre y un DNI o NIE válido de la persona que presenta la solicitud", ReglasDePersonas::tieneIdentificadoAlSolicitante)
        preguntas += Pregunta(ExpedienteResoluble::getPersonaSolicitante, siempre, siempre, listOf(seSabeQuienEs) + datos.reglas)
    }
}

/** Para añadir a un campo una comprobación propia del trámite. El compilador exige que la función reciba lo que tiene que recibir. */
class Comprobable<T : ExpedienteResoluble, V> internal constructor(private val pregunta: Pregunta<T>) {

    /** [vale] recibe el valor del campo: `campo(E::getImporte).cumple("Solo puede tener dos decimales") { importe -> … }`. */
    fun cumple(mensaje: String, vale: (V & Any) -> Boolean) = concuerda(mensaje) { valor, _ -> vale(valor) }

    /** Lo mismo cuando depende de otros campos o hay que consultar algo: recibe además el expediente. */
    fun concuerda(mensaje: String, vale: (V & Any, T) -> Boolean): Comprobable<T, V> {
        @Suppress("UNCHECKED_CAST")
        pregunta.reglas += Comprobacion(mensaje) { valor, expediente -> vale(valor as (V & Any), expediente as T) }
        return this
    }
}

@Lenguaje
class DatosDePersona internal constructor() {

    internal val reglas = mutableListOf<FieldValidationRules>()

    fun campo(campo: KFunction1<Persona, *>, vararg masReglas: ValidationRule) {
        reglas += FieldValidationRules(campo, listOf(Required()) + masReglas)
    }

    fun opcional(campo: KFunction1<Persona, *>, vararg masReglas: ValidationRule) {
        reglas += FieldValidationRules(campo, masReglas.toList())
    }
}

/** Lo que admite una columna de texto sin `large="true"`. */
internal const val LETRAS_QUE_CABEN = 255

internal fun KFunction<*>.esUnTextoCorto() = tipoJava() == String::class.java && Mapper.of(getter().declaringClass).getProperty(nombreDelCampo())?.type != PropertyType.TEXT

internal fun KFunction<*>.esUnaCasilla() = tipoJava() in setOf(java.lang.Boolean::class.java, java.lang.Boolean.TYPE)

internal fun KFunction<*>.tipoJava(): Class<*> = getter().returnType

private fun KFunction<*>.getter() = checkNotNull(javaMethod) { "$this no es un getter del expediente" }

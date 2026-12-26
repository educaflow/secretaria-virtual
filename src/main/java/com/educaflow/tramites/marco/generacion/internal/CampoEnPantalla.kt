package com.educaflow.tramites.marco.generacion.internal

import com.axelor.auth.db.User
import com.axelor.db.mapper.Mapper
import com.axelor.db.mapper.Property
import com.axelor.db.mapper.PropertyType
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.rules.FileType
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.comprobacion.alcompilar.orientacion
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.esUnaCasilla

/** Escribe un `<field>` a partir del campo de la entidad ya compilada y de lo que el guion dice de él. */
internal class CampoEnPantalla<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val propiedades = Mapper.of(guion.modelo)

    fun titulo(campo: String) = propiedades.getProperty(campo).title.orEmpty()

    /** Para rellenarlo. Se ve cuando se pide y es obligatorio cuando lo es en el servidor. */
    fun editable(campoPedido: CampoPedido<T>, todas: List<CampoPedido<T>>): String {
        val mismas = todas.filter { it.nombre == campoPedido.nombre }
        val seVe = if (mismas.any { it.sePideSi.esSiempre }) null else mismas.mapNotNull { it.sePideSi.enPantalla }.distinct().joinToString(" || ").ifEmpty { null }
        val atributos = listOf("showIf" to seVe, obligatorio(campoPedido, seVe)) + persona(campoPedido) + ficheros(campoPedido)
        return campo(campoPedido.nombre, propiedad(campoPedido.nombre), atributos)
    }

    private fun obligatorio(campoPedido: CampoPedido<T>, seVe: String?): Pair<String, String?> {
        val exigencia = campoPedido.obligatorio.enPantalla
        return when {
            campoPedido.esUnaCasilla() || campoPedido.obligatorio.esNunca -> "required" to null
            campoPedido.obligatorio.esSiempre == false -> "requiredIf" to listOfNotNull(seVe?.let { "($it)" }, exigencia).joinToString(" && ")
            seVe != null -> "requiredIf" to seVe
            else -> "required" to "true"
        }
    }

    private fun persona(campoPedido: CampoPedido<T>) = campoPedido.persona?.let { listOf("domain" to it.filtroEnPantalla) }.orEmpty()

    private fun ficheros(campoPedido: CampoPedido<T>) = campoPedido.reglas.filterIsInstance<FileType>().map { regla ->
        "x-accept" to regla.fileTypes.joinToString(",") { EXTENSIONES[it] ?: ".${it.substringAfter('/')}" }
    }

    fun deLectura(nombre: String, si: String? = siTieneAlgo(nombre)): String = campo(nombre, propiedad(nombre), listOf("readonly" to "true", "showIf" to si))

    /** Una casilla sin marcar también dice algo. */
    private fun siTieneAlgo(nombre: String) = "$nombre!=null".takeIf { propiedad(nombre).javaType != java.lang.Boolean::class.java }

    fun oculto(nombre: String): String = campo(nombre, propiedad(nombre), listOf("hidden" to "true"))

    private fun propiedad(nombre: String): Property = checkNotNull(propiedades.getProperty(nombre)) { "${guion.modelo.simpleName} no tiene el campo $nombre" }

    private fun campo(nombre: String, propiedad: Property, atributos: List<Pair<String, String?>>): String = "<field name=\"$nombre\"${(forma(propiedad) + atributos).enAtributos()}/>"

    private fun forma(propiedad: Property): List<Pair<String, String?>> = when {
        propiedad.isEnum -> listOf("colSpan" to "12", "widget" to "RadioSelect", "x-direction" to orientacion(propiedad.javaType))
        propiedad.target == MetaFile::class.java -> listOf("colSpan" to "8", "widget" to "binary-link")
        propiedad.target == User::class.java -> listOf("colSpan" to "8", "canNew" to "false", "canEdit" to "false", "grid-view" to "subsysCommon.Ref@Usuario-grid", "form-view" to "subsysCommon.Ref@Usuario-form")
        propiedad.target != null -> error("El campo ${propiedad.name} es una referencia a ${propiedad.target.simpleName}: póngalo en un panel de views.xml, que sabe con qué grid se elige, y nómbrelo en panelesDeDatos(…)")
        else -> listOf("colSpan" to anchura(propiedad))
    }

    private fun anchura(propiedad: Property) = when {
        propiedad.type == PropertyType.TEXT -> "12"
        propiedad.javaType == String::class.java -> "6"
        else -> "4"
    }

    private companion object {
        val EXTENSIONES = mapOf("image/jpeg" to ".jpg,.jpeg")
    }
}

/** Los que valen null no se escriben. */
internal fun List<Pair<String, String?>>.enAtributos() = filter { it.second != null }.joinToString("") { (clave, valor) -> " $clave=\"${valor!!.enXml()}\"" }

internal fun String.enXml() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

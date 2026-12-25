package com.educaflow.tramites.marco

import com.axelor.db.annotations.EnumWidget
import com.axelor.db.mapper.Mapper
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import kotlin.reflect.KFunction

/** El recorrido.txt: el trámite entero contado para compararlo con su descripción sin abrir el guion. Lo que hace el código propio del trámite no se puede contar, así que se dice que lo hay. */
internal class EnFrases<T : ExpedienteResoluble>(private val guion: Guion<T>, private val recorrido: Recorrido<T>, private val quienTramita: String, private val dudas: List<String>) {

    private val propiedades = Mapper.of(guion.modelo)

    fun todo(): String {
        val documentos = guion.documentos.flatMap(::documento)
        val estados = guion.states.states.mapNotNull { guion.estados[it] }.flatMap(::estado)
        return (quienEmpieza() + listOf("", "DOCUMENTOS") + documentos + listOf("", "ESTADOS") + estados + sinPedir() + sinAsegurar()).joinToString("\n")
    }

    private fun quienEmpieza(): List<String> {
        val como = if (guion.enPapel) "por la web o en papel" else "solo por la web"
        val paraQuien = if (guion.enRepresentacion) "también en nombre de otra persona" else "solo para sí mismo"
        return listOfNotNull(
            "QUIÉN EMPIEZA",
            "- lo pide el interesado, $como, $paraQuien.",
            "- en papel los avisos van al correo de quien entregó la solicitud, que no puede abrir el expediente.".takeIf { guion.enPapel },
            "- la unidad tramitadora son: $quienTramita.",
            "- al crearlo se calcula algo: está en el alCrear de Tramite.kt.".takeIf { guion.calculaAlCrear },
        )
    }

    /** Lo que el generador ha visto y no puede decidir él. */
    private fun sinAsegurar() = if (dudas.isEmpty()) emptyList() else listOf("", "LO QUE HAY QUE COMPROBAR A MANO (el generador no entiende las condiciones escritas con palabras ni lo que calcula un prepara)") + dudas.map { "- OJO: $it." }

    /** Los que se han quedado sin pedir por olvido se ven aquí. */
    private fun sinPedir(): List<String> {
        val deTodos = Mapper.of(ExpedienteResoluble::class.java).properties.map { it.name }.toSet()
        val losPdf = guion.documentos.flatMap { it.campos.todos }.toSet()
        val propios = (propiedades.properties.map { it.name } - deTodos - losPdf).filterNot { it.startsWith("fechaHoraPdf") }
        val olvidados = propios - guion.preguntas.map { it.nombre }.toSet()
        return if (olvidados.isEmpty()) emptyList() else listOf("", "CAMPOS QUE NO PIDE NINGÚN BOTÓN (los tiene que escribir un prepara o un alCrear)", "- ${olvidados.sorted().joinToString(", ")}.")
    }

    /****************************************************************************/
    /******************************** Documentos ********************************/
    /****************************************************************************/

    private fun documento(documento: Documento<T>): List<String> = listOfNotNull(
        "- ${documento.comoSeLlama}",
        "    de dónde sale: ${deDondeSale(documento)}",
        "    firma: ${quienLoFirma(documento)}",
        "    registro y aviso: ${documento.clase.enFrase}${documento.sinAviso?.let { ", pero no se le manda al interesado porque $it" }.orEmpty()}",
        documento.anexos.takeIf { it.isNotEmpty() }?.joinToString(", ", "    anexos: ") { it.nombreDelCampo().conTitulo() },
    )

    private fun deDondeSale(documento: Documento<T>): String {
        val sale = documento.plantilla?.let { "se dibuja con ${it.substringAfterLast('/')}" } ?: "es el fichero de ${documento.ficheroQueNecesita!!.nombreDelCampo().conTitulo()}"
        val detras = documento.detras?.let { ", y detrás, dentro del mismo PDF, ${it.nombreDelCampo()} (en papel, como anexo)" }
        return sale + detras.orEmpty()
    }

    private fun quienLoFirma(documento: Documento<T>) = documento.sinFirma?.let { "nadie, porque $it" } ?: documento.firmas.joinToString("; después, ") { "${it.enFrase}${it.soloSi.enLaFrase()}" }

    /****************************************************************************/
    /********************************* Estados **********************************/
    /****************************************************************************/

    private fun estado(estado: Estado<T>): List<String> = listOf("- ${estado.nombre} «${estado.state.name}»: ${leToca(estado)}.") + loQueSeLee(estado) + listOfNotNull(aLaVista(estado), quizaNoPuedaHacerNada(estado), soloEnSusManos(estado)) + estado.botones.flatMap { boton(it, estado) }

    private fun leToca(estado: Estado<T>) = when {
        estado.turno != null -> "le toca a ${estado.turno.enFrase}".replace(" a el ", " al ")
        estado.state.isFinal -> "el expediente está cerrado"
        else -> "se espera una firma"
    }

    private fun loQueSeLee(estado: Estado<T>): List<String> {
        val textos = estado.textos
        val enPapel = textos.aQuienLeTocaEnPapel?.takeIf { guion.enPapel && it != textos.aQuienLeToca }
        val quienesLeen = if (estado.turno == null) "se lee" else "los demás leen"
        return listOfNotNull(textos.aQuienLeToca?.let { "    se le dice: «$it»" }, enPapel?.let { "    en papel se le dice: «$it»" }, textos.aLosDemas?.let { "    $quienesLeen: «$it»" })
    }

    private fun aLaVista(estado: Estado<T>): String? {
        val documento = estado.textos.documentoALaVista?.let { if (estado.soloLoVeElCentro(it)) "${it.comoSeLlama} (solo para el centro)" else it.comoSeLlama }
        val todo = listOfNotNull(documento) + estado.textos.muestra.map { it.nombreDelCampo().conTitulo() }
        return if (todo.isEmpty()) null else todo.joinToString(", ", "    a la vista: ")
    }

    /** Todos los botones de quien tiene el turno llevan un `soloSi`, y no es seguro que entre todos cubran todos los casos. */
    private fun quizaNoPuedaHacerNada(estado: Estado<T>): String? {
        val suyos = estado.botones.filter { estado.turno != null && it.quien === estado.turno }
        val siempreTieneAlguno = suyos.isEmpty() || emptyMap<String, Set<Any?>>().aseguraAlguna(suyos.map { it.soloSi.partes })
        return "    OJO: ${estado.turno?.enFrase} solo puede hacer algo si ${suyos.joinToString(", o si ") { it.soloSi.enFrase }}: compruebe que no hay más casos".takeIf { siempreTieneAlguno == false }
    }

    /** Un estado del que quizá no se salga nunca: hay que decidir si vale así. */
    private fun soloEnSusManos(estado: Estado<T>): String? {
        val porque = estado.nadieMasPuede ?: return soloConCondiciones(estado)
        return when {
            estado.state !in guion.sinPresentar -> "    OJO: si no hace nada, el expediente se queda aquí para siempre. Se acepta porque $porque"
            recorrido.seDevuelveLaSolicitud -> "    OJO: si se devuelve la solicitud y no se corrige, se queda aquí para siempre. Se acepta porque $porque"
            else -> null
        }
    }

    private fun soloConCondiciones(estado: Estado<T>): String? {
        if (estado.state.isFinal || estado.turno?.estaFueraDeLaOficina != true) return null
        val condiciones = recorrido.salidasDeLaOficina(estado).map(::quePone).ifEmpty { return null }
        return "    OJO: si no hace nada, la oficina solo puede sacar el expediente de aquí si ${condiciones.joinToString(", o si ") { it.joinToString(" y ") }}".takeIf { condiciones.none { it.isEmpty() } }
    }

    /** Las condiciones del trámite: que la solicitud ya se haya presentado la pone el marco. */
    private fun quePone(boton: Boton<T>) = boton.soloSi.partes.filter { it !== siempre && it !== guion.yaSeRegistro }.map { it.enFrase }

    private fun boton(boton: Boton<T>, estado: Estado<T>): List<String> {
        val quien = boton.quien?.takeIf { it !== estado.turno }?.let { ", lo pulsa ${it.enFrase}" }.orEmpty()
        val elMismo = if (boton.loQueFirmaEnPantalla != null && boton.quien?.esDelCentro == true) ", solo quien lo ha escrito" else ""
        val confirma = boton.confirma?.let { "        pregunta antes: «$it»" }
        val calcula = "        calcula algo: está en su prepara de Tramite.kt".takeIf { boton.calculaAlgo }
        val pide = boton.preguntas.map { "        pide ${pregunta(it)}" }
        val acaba = recorrido.pasos.filter { it.boton === boton }.map(::enQueAcaba).distinct()
        return listOf("    ${boton.evento} «${boton.titulo}»$quien$elMismo${boton.soloSi.enLaFrase()}:") + listOfNotNull(confirma) + pide + listOfNotNull(calcula) + acaba
    }

    private fun enQueAcaba(paso: Paso<T>): String {
        val casos = if (paso.enQueCasos.isEmpty()) "" else paso.enQueCasos.joinToString(" y ", "si ", ": ")
        val completados = paso.completados.map { "se completa ${it.comoSeLlama}" }
        val aMedias = (paso.ultimo as? Destino.Emite)?.documento?.takeIf { it !in paso.completados }?.let { "se genera ${it.comoSeLlama}" }
        val llega = paso.hasta?.let { "pasa a ${it.phase.code}/${it.code}${motivo(paso.ultimo)}" } ?: "se borra el expediente"
        return "        $casos-> ${(completados + listOfNotNull(aMedias, llega)).joinToString(", ")}"
    }

    private fun motivo(ultimo: Destino<T>) = when (ultimo) {
        is Destino.VaA -> ultimo.aviso.enFrase()
        is Destino.Devuelve -> ", devuelto con la explicación de ${ultimo.porque.nombreDelCampo()}"
        is Destino.AlOrigen -> ", de donde salió"
        is Destino.CierraSinDocumento -> ", SIN NINGÚN DOCUMENTO porque ${ultimo.porque}${ultimo.aviso.enFrase().ifEmpty { ", y sin avisar a nadie" }}"
        else -> ""
    }

    private fun Aviso?.enFrase(): String {
        val aviso = this ?: return ""
        val conElMotivo = aviso.motivo?.let { ", y detrás ${it.conTitulo()}, que lo escribe ${quienesEscriben(it)}" }.orEmpty()
        return ", avisando a ${aviso.aQuien()}: «${aviso.asunto}. ${aviso.texto}»$conElMotivo"
    }

    private fun Aviso.aQuien() = a?.let { "quienes son ${it.enFrase}" } ?: "quien presentó la solicitud"

    private fun quienesEscriben(campo: String) = guion.botones.filter { boton -> boton.preguntas.any { it.nombre == campo } }.mapNotNull { it.quien?.enFrase }.distinct().joinToString(" o ").ifEmpty { "un prepara" }

    /****************************************************************************/
    /********************************** Campos **********************************/
    /****************************************************************************/

    private fun pregunta(pregunta: Pregunta<T>): String {
        val comoEs = if (pregunta.datosDeLaPersona.isEmpty()) listOfNotNull(exigencia(pregunta), valores(pregunta.campo)) else datosDeLaPersona(pregunta)
        val quienPuedeSer = pregunta.persona?.let { "solo se ofrece a usuarios del centro${it.tipo?.let { tipo -> " de tipo $tipo" }.orEmpty()}${it.cargo?.let { cargo -> " con el cargo $cargo" }.orEmpty()}" }
        val sinTope = "sin límite de letras".takeIf { pregunta.campo.tipoJava() == String::class.java && pregunta.reglas.none { it::class.simpleName in CON_SU_LONGITUD } }
        return "${pregunta.nombre.conTitulo()}${pregunta.seHace.enLaFrase()}: ${(comoEs + listOfNotNull(quienPuedeSer) + reglas(pregunta.reglas) + listOfNotNull(sinTope)).joinToString("; ")}"
    }

    private fun exigencia(pregunta: Pregunta<T>) = when {
        pregunta.esUnaCasilla() -> "casilla"
        pregunta.obligatorio === nunca -> "optativo"
        pregunta.obligatorio === siempre -> "obligatorio"
        else -> "obligatorio solo si ${pregunta.obligatorio}"
    }

    private fun datosDeLaPersona(pregunta: Pregunta<T>) = pregunta.datosDeLaPersona.map { dato ->
        val reglas = reglas(dato.validationRules).ifEmpty { listOf("optativo") }
        "${dato.getFieldName()} (${reglas.joinToString(", ")})"
    }

    private fun valores(campo: KFunction<*>): String? {
        val tipo = campo.tipoJava().takeIf { it.isEnum } ?: return null
        return tipo.enumConstants.joinToString(" o ", "se elige ") { "$it «${tipo.getField((it as Enum<*>).name).getAnnotation(EnumWidget::class.java)?.title.orEmpty()}»" }
    }

    private fun reglas(reglas: List<ValidationRule>) = reglas.filterNot { it::class.simpleName == "FieldValidationRules" }.map { regla(it) }

    /** Con el nombre de la regla y lo que lleva dentro basta; las que no se entienden así están en [EN_CASTELLANO]. */
    private fun regla(regla: ValidationRule): String {
        if (regla is Comprobacion) {
            return regla.toString()
        }
        val dentro = regla.javaClass.declaredFields.filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) }.map { campo ->
            campo.isAccessible = true
            campo.get(regla)
        }
        val nombre = regla.javaClass.simpleName
        return (EN_CASTELLANO[nombre] ?: "$nombre %s").format(dentro.joinToString(" ", transform = ::valor)).trim()
    }

    private fun valor(valor: Any?): String = when (valor) {
        is KFunction<*> -> valor.nombreDelCampo()
        is Collection<*> -> valor.joinToString(", ", transform = ::valor)
        is String -> valor.substringAfterLast('/')
        else -> valor.toString()
    }

    private fun String.conTitulo() = "$this${propiedades.getProperty(this)?.title?.takeIf { it.isNotBlank() }?.let { " «$it»" }.orEmpty()}"

    private fun Condicion<*>.enLaFrase() = if (this === siempre) "" else ", solo si $enFrase"

    private companion object {
        val CON_SU_LONGITUD = setOf("MaxLength", "Iban", "Dni", "Nia", "Nuss", "Phone", "PostalCode", "Pattern")
        val EN_CASTELLANO = mapOf(
            "Required" to "obligatorio",
            "MinLength" to "al menos %s letras",
            "MaxLength" to "hasta %s letras",
            "MinValue" to "como mínimo %s",
            "MaxValue" to "como máximo %s",
            "GreaterThan" to "mayor que %s",
            "GreaterThanOrEqual" to "mayor o igual que %s",
            "LessThan" to "menor que %s",
            "LessThanOrEqual" to "menor o igual que %s",
            "EqualTo" to "igual que %s",
            "NotEqualTo" to "distinto de %s",
            "FileType" to "de tipo %s",
            "FileMaxSize" to "de hasta %s",
            "PastOrToday" to "hoy o antes",
            "Past" to "antes de hoy",
            "NoHaceMasDe" to "de hace %s días como mucho",
            "DentroDeAlMenos" to "dentro de %s días como mínimo",
            "NoAllUpperCase" to "no todo en mayúsculas",
            "Dni" to "DNI o NIE válido",
            "Nia" to "NIA válido",
            "Iban" to "IBAN válido",
            "Phone" to "teléfono válido",
            "PostalCode" to "código postal válido",
        )
    }
}

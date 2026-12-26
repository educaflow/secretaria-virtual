package com.educaflow.tramites.marco.comprobacion.alcompilar.internal

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.enFrase
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.readLines
import kotlin.io.path.readText

/** Lo que hay que mirar en los ficheros escritos a mano porque no está en el guion compilado: la ficha del trámite y lo que rechazaría un test de convenciones del proyecto. */
internal class ComprobacionDeFichaYCodigo<T : ExpedienteResoluble>(private val guion: Guion<T>, private val carpeta: Path) {

    private val ficha = generateSequence(carpeta) { it.parent }.map { it.resolve("TramiteInstance.xml") }.first { it.exists() }

    fun fallos(): List<String> = fallosDeLaRepresentacion() + fallosDelAcl() + fallosDelCodigo()

    private fun fallosDeLaRepresentacion(): List<String> {
        val permitida = ficha.readText().contains("<permitidoPresentarEnRepresentacion>true<")
        return listOfNotNull("TramiteInstance.xml dice que permitidoPresentarEnRepresentacion es $permitida y Tramite.kt que admiteRepresentacion es ${guion.admiteRepresentacion}".takeIf { permitida != guion.admiteRepresentacion })
    }

    /** Lo que dice el `<acl>`: a qué perfil añade cada cargo. */
    private val cargosDelAcl: Map<String, List<String>> = run {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ficha.toFile())
        elementos(xml.getElementsByTagName("ace")).groupBy({ it.getAttribute("perfil") }, ::cargosDe).mapValues { it.value.flatten() }
    }

    private fun cargosDe(ace: Element) = elementos(ace.getElementsByTagName("usuario")).map { it.getAttribute("cargo") }.filter { it.isNotEmpty() }

    private fun elementos(nodos: NodeList) = (0 until nodos.length).map { nodos.item(it) as Element }

    private fun fallosDelAcl(): List<String> {
        val conCargo = guion.estados.values.flatMap { it.quienes() }.filterIsInstance<Quien.DeUnCargo>().distinct()
        val sinPerfil = conCargo.filter { it.cargo.name !in cargosDelAcl["AUDITOR"].orEmpty() }
        return sinPerfil.map(::noPodriaEntrar) + cargosDelAcl["TRAMITADOR"].orEmpty().map(::tramitarianLosDos)
    }

    private fun noPodriaEntrar(quien: Quien.DeUnCargo) = "En TramiteInstance.xml falta, dentro de <acl>, <ace perfil=\"AUDITOR\"><usuario cargo=\"${quien.cargo}\"/></ace>: sin eso ${quien.enFrase} no puede entrar en sus pasos"

    /** El `<acl>` añade el perfil de tramitar a un cargo, pero no se lo quita a los demás. */
    private fun tramitarianLosDos(cargo: String): String {
        val quePasa = "En TramiteInstance.xml el <acl> hace que $cargo también sea TRAMITADOR, pero no se lo quita a quien ya lo es, ${losDeSiempre()}: cualquiera de los dos podría dar el paso"
        return "$quePasa. Quite esa línea y diga quién es en cada estado o botón: Quien.UNIDAD_TRAMITADORA, Quien.JEFATURA_ESTUDIOS…"
    }

    /** Lo da AceProfileTipoUsuarioTramite.xml según a quién va dirigido el trámite. */
    private fun losDeSiempre() = if (ficha.readText().contains("<tipoUsuario>PROFESOR<")) "la jefatura de estudios" else "los administrativos del centro"

    fun quienTramita() = losDeSiempre()

    private fun fallosDelCodigo(): List<String> {
        val ficheros = Files.walk(carpeta).use { todos -> todos.filter { it.extension in setOf("kt", "java") }.sorted().toList() }
        return ficheros.flatMap { fichero -> fichero.readLines().flatMapIndexed { linea, texto -> loProhibidoEn(texto).map { "${fichero.fileName}:${linea + 1}: $it" } } }
    }

    private fun loProhibidoEn(texto: String) = PROHIBIDO.filterKeys { it.containsMatchIn(texto) }.values

    private companion object {
        val PROHIBIDO = mapOf(
            Regex("""\b(LocalDate|Year|YearMonth|MonthDay)\.now\(""") to "el día de hoy es hoy(); en lo que se comprueba de un campo, fechaDePresentacion(expediente)",
            Regex("""\b(LocalDateTime|LocalTime|ZonedDateTime|OffsetDateTime|OffsetTime)\.now\(\)|systemDefault\(\)|TimeZone\.getDefault\(\)|Calendar\.getInstance\(\)""") to "la hora es la de Convert.defaultZoneId, no la de la máquina: now(Convert.defaultZoneId)",
            Regex("""\bAuthUtils\b""") to "el usuario se pide con SecurityUtil.getUser()",
        )
    }
}

package com.educaflow.tramites.marco.comprobacion.alcompilar

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.CampoPedido
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory

/** Los paneles que se pueden nombrar en `panelesDeDatos(…)`: los del views.xml de la raíz de la versión y, como `carpeta.panel`, los de tramites/shared. */
internal class PanelesEscritosAMano(private val viewsDeLaRaiz: Path) {

    private val deLaRaiz = paneles(viewsDeLaRaiz)

    fun existe(panel: String) = panel(panel) != null

    /** Está en este fichero, no en los comunes. */
    fun esDelTramite(panel: String) = panel in deLaRaiz

    fun todosLosCampos(nombres: List<String>): Set<String> = nombres.flatMap { campos(it).keys }.toSet()

    /** Los que se pueden leer; con [siempre], los que no dependen de ninguna condición. */
    fun aLaVista(nombres: List<String>, siempre: Boolean = false): Set<String> = nombres.flatMap { nombre -> campos(nombre).filterValues { veces -> veces.any { it.getAttribute("hidden") != "true" && (siempre == false || it.seVeSiempre()) } }.keys }.toSet()

    /** Las que tiene que pintar el marco porque no están en ninguno de esos paneles. */
    fun <T : ExpedienteResoluble> sinPanel(camposPedidos: List<CampoPedido<T>>, nombres: List<String>): List<CampoPedido<T>> {
        val pintados = todosLosCampos(nombres) + "pdfSolicitudFirmada"
        return camposPedidos.filter { it.datosDeLaPersona.isEmpty() && it.nombre !in pintados }
    }

    /** Los que se podrían teclear: ni de lectura ni ocultos. Los que llevan punto Axelor los pinta siempre de solo lectura. */
    fun editables(panel: String): Set<String> = campos(panel).filterValues { veces -> veces.any { it.seTeclea() } }.keys

    /** Todas las veces que se puede teclear un campo en un panel: puede estar repetido, cada una con su condición. */
    fun dondeSeTeclea(campo: String, panel: String): List<Element> = campos(panel)[campo].orEmpty().filter { it.seTeclea() }

    private fun Element.seTeclea() = getAttribute("readonly") != "true" && getAttribute("hidden") != "true" && '.' !in getAttribute("name")

    private fun panel(nombre: String): Element? = if ('.' in nombre) compartidos(nombre.substringBefore('.'))[nombre.substringAfter('.')] else deLaRaiz[nombre]

    private fun compartidos(carpeta: String): Map<String, Element> {
        val tramites = generateSequence(viewsDeLaRaiz.toAbsolutePath()) { it.parent }.first { it.endsWith("tramites") }
        return paneles(tramites.resolve("shared/$carpeta/common-template-views.xml"))
    }

    private fun paneles(fichero: Path): Map<String, Element> {
        if (Files.exists(fichero) == false) {
            return emptyMap()
        }
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(fichero.toFile())
        return xml.getElementsByTagName("panel").elementos().filter { it.hasAttribute("name") }.associateBy { it.getAttribute("name") }
    }

    private fun campos(panel: String): Map<String, List<Element>> {
        val todos = panel(panel)?.getElementsByTagName("field")?.elementos().orEmpty()
        return todos.filter { it.getElementsByTagName("editor").length == 0 }.groupBy(::nombreCompleto)
    }

    /** Los que van dentro de un `<editor>` llevan delante el campo al que pertenecen. */
    private fun nombreCompleto(campo: Element): String {
        val editor = campo.antepasados().find { it.tagName == "editor" }
        val duenyo = editor?.let { (it.parentNode as Element).getAttribute("name") }
        return listOfNotNull(duenyo, campo.getAttribute("name")).joinToString(".")
    }

    private fun NodeList.elementos() = (0 until length).map { item(it) as Element }
}

internal fun Element.seVeSiempre() = (listOf(this) + antepasados()).none { it.hasAttribute("showIf") || it.hasAttribute("hideIf") }

private fun Element.antepasados() = generateSequence(parentNode as? Element) { it.parentNode as? Element }

internal fun orientacion(enumerado: Class<*>) = if (enumerado.enumConstants.size > 4) "vertical" else "horizontal"

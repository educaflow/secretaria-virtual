package com.educaflow.tramites.marco

import com.axelor.db.mapper.Mapper
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory

/** Los paneles que se pueden nombrar en `datos(…)`: los del views.xml de la raíz de la versión y, como `carpeta.panel`, los de tramites/shared. */
internal class PanelesDeLaRaiz(private val viewsDeLaRaiz: Path) {

    private val deLaRaiz = paneles(viewsDeLaRaiz)

    fun existe(panel: String) = panel(panel) != null

    /** Está en este fichero, no en los comunes. */
    fun esDelTramite(panel: String) = panel in deLaRaiz

    fun todosLosCampos(nombres: List<String>): Set<String> = nombres.flatMap { campos(it).keys }.toSet()

    /** Los que se pueden leer; con [siempre], los que no dependen de ninguna condición. */
    fun aLaVista(nombres: List<String>, siempre: Boolean = false): Set<String> = nombres.flatMap { nombre -> campos(nombre).filterValues { veces -> veces.any { it.getAttribute("hidden") != "true" && (siempre == false || it.seVeSiempre()) } }.keys }.toSet()

    /** Las que tiene que pintar el marco porque no están en ninguno de esos paneles. */
    fun <T : ExpedienteResoluble> sinPanel(preguntas: List<Pregunta<T>>, nombres: List<String>): List<Pregunta<T>> {
        val pintados = todosLosCampos(nombres) + "pdfSolicitudFirmada"
        return preguntas.filter { it.datosDeLaPersona.isEmpty() && it.nombre !in pintados }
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

private fun Element.seVeSiempre() = (listOf(this) + antepasados()).none { it.hasAttribute("showIf") || it.hasAttribute("hideIf") }

private fun Element.antepasados() = generateSequence(parentNode as? Element) { it.parentNode as? Element }

/** Que en las pantallas se pueda rellenar lo que se pide, y solo eso, y que exijan lo mismo que el servidor. */
internal class RepasoDePaneles<T : ExpedienteResoluble>(private val guion: Guion<T>, private val paneles: PanelesDeLaRaiz) {

    private val campos = Campos(guion)
    private val porCampo = guion.preguntas.filter { it.datosDeLaPersona.isEmpty() }.groupBy { it.nombre }

    /** Los datos de las personas, como `personaInteresada.dni`. */
    private val deLasPersonas = guion.preguntas.flatMap { pregunta -> pregunta.datosDeLaPersona.map { "${pregunta.nombre}.${it.getFieldName()}" } }.toSet()

    fun fallos(): List<String> = noExisten() + noSePiden() + noSeVen() + guion.paneles.flatMap(::enumeradosMalPintados) + guion.paneles.flatMap(::exigenOtraCosa) + sinCondicionEnPantalla()

    private fun noExisten() = guion.paneles.filterNot { paneles.existe(it) }.map { "datos(…) nombra el panel «$it», que no está en el views.xml de la raíz ni en tramites/shared" }

    private fun noSePiden() = guion.paneles.flatMap { panel ->
        val sobran = paneles.editables(panel) - guion.preguntas.map { it.nombre }.toSet() - deLasPersonas
        sobran.map { "En el panel «$panel» se puede rellenar $it, que no lo pide ningún botón: el servidor lo descartaría en silencio. Pídalo o póngale readonly=\"true\"" }
    }

    private fun noSeVen(): List<String> {
        val delInteresado = deLasPersonas.filter { it.startsWith("personaInteresada.") }
        return (delInteresado - paneles.todosLosCampos(guion.paneles)).map { "Se pide $it y ningún panel de datos(…) lo enseña: nadie podría rellenarlo" }
    }

    /** Los enumerados que se teclean en un panel del trámite y no llevan el widget de la casa. */
    private fun enumeradosMalPintados(panel: String): List<String> {
        val losDelTramite = if (paneles.esDelTramite(panel)) paneles.editables(panel) else emptySet()
        val malPintados = losDelTramite.mapNotNull { nombre -> paneles.dondeSeTeclea(nombre, panel).firstNotNullOfOrNull { campos.falloDelEnumerado(nombre, it.getAttribute("widget"), it.getAttribute("x-direction")) } }
        return malPintados.map { "views.xml, panel «$panel»: $it" }
    }

    /****************************************************************************/
    /******************** Lo mismo en la pantalla y en el servidor **************/
    /****************************************************************************/

    private fun exigenOtraCosa(panel: String): List<String> = porCampo.flatMap { (nombre, veces) ->
        val fallos = paneles.dondeSeTeclea(nombre, panel).mapNotNull { exigeOtraCosa(it, veces) }
        fallos.distinct().map { "En el panel «$panel», $nombre $it" }
    }

    private fun exigeOtraCosa(campo: Element, veces: List<Pregunta<T>>): String? {
        val aVeces = veces.find { it.obligatorio !== siempre && it.obligatorio !== nunca }
        return when {
            campo.seVeSiempre() && veces.none { it.seHace === siempre } -> "se ve siempre y solo se pide si ${veces.first().seHace}: lo que se teclee en otro caso se perdería. Póngale showIf con esa condición"
            aVeces != null && campo.hasAttribute("requiredIf") == false -> "es obligatorio solo si ${aVeces.obligatorio}: póngale requiredIf con esa condición"
            veces.all { it.obligatorio === nunca } && campo.getAttribute("required") == "true" -> "es optativo en el guion y obligatorio en la pantalla: quítele required"
            else -> null
        }
    }

    /** Lo que pinta el marco lleva la condición del guion, y de una escrita con palabras no la puede sacar. */
    private fun sinCondicionEnPantalla(): List<String> {
        val pintadas = paneles.sinPanel(guion.preguntas, guion.paneles)
        val enPalabras = pintadas.flatMap { pregunta -> listOf(pregunta.seHace, pregunta.obligatorio).filter { it.enPantalla == null }.map { pregunta.nombre to it } }
        return enPalabras.distinct().map { (nombre, condicion) -> "$nombre depende de «$condicion», y la pantalla no sabe evaluar una condición escrita con palabras: ponga ese campo en un panel de views.xml, con esa condición en showIf y en requiredIf, y nómbrelo en datos(…)" }
    }

    /** Lo que se pide siempre y la pantalla no lo marca. No impide nada, porque lo dice el servidor al pulsar. */
    fun avisos(): List<String> = guion.paneles.flatMap { panel -> porCampo.filter { (nombre, veces) -> sinMarcar(nombre, veces, panel) }.keys.map { "en el panel «$panel», $it es obligatorio y la pantalla no lo marca: póngale required=\"true\"" } }

    private fun sinMarcar(nombre: String, veces: List<Pregunta<T>>, panel: String) = veces.any { it.esObligatorio() } && loDiceElModelo(nombre) == false && seTecleaSinMarca(nombre, panel)

    private fun loDiceElModelo(nombre: String) = Mapper.of(guion.modelo).getProperty(nombre)?.isRequired == true

    private fun seTecleaSinMarca(nombre: String, panel: String) = paneles.dondeSeTeclea(nombre, panel).any { it.hasAttribute("required") == false && it.hasAttribute("requiredIf") == false }
}

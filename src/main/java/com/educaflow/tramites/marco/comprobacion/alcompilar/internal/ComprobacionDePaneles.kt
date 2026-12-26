package com.educaflow.tramites.marco.comprobacion.alcompilar.internal

import com.axelor.db.mapper.Mapper
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.comprobacion.alcompilar.PanelesEscritosAMano
import com.educaflow.tramites.marco.comprobacion.alcompilar.orientacion
import com.educaflow.tramites.marco.comprobacion.alcompilar.seVeSiempre
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.Guion
import org.w3c.dom.Element

/** Que en las pantallas se pueda rellenar lo que se pide, y solo eso, y que exijan lo mismo que el servidor. */
internal class ComprobacionDePaneles<T : ExpedienteResoluble>(private val guion: Guion<T>, private val paneles: PanelesEscritosAMano) {

    private val porCampo = guion.camposPedidos.filter { it.datosDeLaPersona.isEmpty() }.groupBy { it.nombre }

    /** Los datos de las personas, como `personaInteresada.dni`. */
    private val deLasPersonas = guion.camposPedidos.flatMap { campoPedido -> campoPedido.datosDeLaPersona.map { "${campoPedido.nombre}.${it.getFieldName()}" } }.toSet()

    fun fallos(): List<String> = noExisten() + noSePiden() + noSeVen() + guion.panelesDeDatos.flatMap(::enumeradosMalPintados) + guion.panelesDeDatos.flatMap(::exigenOtraCosa) + sinCondicionEnPantalla()

    private fun noExisten() = guion.panelesDeDatos.filterNot { paneles.existe(it) }.map { "panelesDeDatos(…) nombra el panel «$it», que no está en el views.xml de la raíz ni en tramites/shared" }

    private fun noSePiden() = guion.panelesDeDatos.flatMap { panel ->
        val sobran = paneles.editables(panel) - guion.camposPedidos.map { it.nombre }.toSet() - deLasPersonas
        sobran.map { "En el panel «$panel» se puede rellenar $it, que no lo pide ningún botón: el servidor lo descartaría en silencio. Pídalo o póngale readonly=\"true\"" }
    }

    private fun noSeVen(): List<String> {
        val delInteresado = deLasPersonas.filter { it.startsWith("personaInteresada.") }
        return (delInteresado - paneles.todosLosCampos(guion.panelesDeDatos)).map { "Se pide $it y ningún panel de panelesDeDatos(…) lo enseña: nadie podría rellenarlo" }
    }

    /** Los enumerados que se teclean en un panel del trámite y no llevan el widget de la casa. */
    private fun enumeradosMalPintados(panel: String): List<String> {
        val losDelTramite = if (paneles.esDelTramite(panel)) paneles.editables(panel) else emptySet()
        val malPintados = losDelTramite.mapNotNull { nombre -> paneles.dondeSeTeclea(nombre, panel).firstNotNullOfOrNull { falloDelEnumerado(nombre, it.getAttribute("widget"), it.getAttribute("x-direction")) } }
        return malPintados.map { "views.xml, panel «$panel»: $it" }
    }

    /** Lo que hoy exige CamposEnumeradosTest de los enumerados que se rellenan en un panel escrito a mano. */
    internal fun falloDelEnumerado(nombre: String, widget: String, direccion: String): String? {
        val tipo = Mapper.of(guion.modelo).getProperty(nombre)?.takeIf { it.isEnum }?.javaType ?: return null
        return "el campo $nombre es un enumerado: tiene que llevar widget=\"RadioSelect\" x-direction=\"${orientacion(tipo)}\"".takeIf { widget != "RadioSelect" || direccion != orientacion(tipo) }
    }

    /****************************************************************************/
    /******************** Lo mismo en la pantalla y en el servidor **************/
    /****************************************************************************/

    private fun exigenOtraCosa(panel: String): List<String> = porCampo.flatMap { (nombre, veces) ->
        val fallos = paneles.dondeSeTeclea(nombre, panel).mapNotNull { exigeOtraCosa(it, veces) }
        fallos.distinct().map { "En el panel «$panel», $nombre $it" }
    }

    private fun exigeOtraCosa(campo: Element, veces: List<CampoPedido<T>>): String? {
        val aVeces = veces.find { it.obligatorio.esSiempre == false && it.obligatorio.esNunca == false }
        return when {
            campo.seVeSiempre() && veces.none { it.sePideSi.esSiempre } -> "se ve siempre y solo se pide si ${veces.first().sePideSi}: lo que se teclee en otro caso se perdería. Póngale showIf con esa condición"
            aVeces != null && campo.hasAttribute("requiredIf") == false -> "es obligatorio solo si ${aVeces.obligatorio}: póngale requiredIf con esa condición"
            veces.all { it.obligatorio.esNunca } && campo.getAttribute("required") == "true" -> "es optativo en el guion y obligatorio en la pantalla: quítele required"
            else -> null
        }
    }

    /** Lo que pinta el marco lleva la condición del guion, y de una escrita con palabras no la puede sacar. */
    private fun sinCondicionEnPantalla(): List<String> {
        val pintadas = paneles.sinPanel(guion.camposPedidos, guion.panelesDeDatos)
        val enPalabras = pintadas.flatMap { campoPedido -> listOf(campoPedido.sePideSi, campoPedido.obligatorio).filter { it.enPantalla == null }.map { campoPedido.nombre to it } }
        return enPalabras.distinct().map { (nombre, condicion) -> "$nombre depende de «$condicion», y la pantalla no sabe evaluar una condición escrita con palabras: ponga ese campo en un panel de views.xml, con esa condición en showIf y en requiredIf, y nómbrelo en panelesDeDatos(…)" }
    }

    /** Lo que se pide siempre y la pantalla no lo marca. No impide nada, porque lo dice el servidor al pulsar. */
    fun advertencias(): List<String> = guion.panelesDeDatos.flatMap { panel -> porCampo.filter { (nombre, veces) -> sinMarcar(nombre, veces, panel) }.keys.map { "en el panel «$panel», $it es obligatorio y la pantalla no lo marca: póngale required=\"true\"" } }

    private fun sinMarcar(nombre: String, veces: List<CampoPedido<T>>, panel: String) = veces.any { it.esObligatorioSiSePide() } && loDiceElModelo(nombre) == false && seTecleaSinMarca(nombre, panel)

    private fun loDiceElModelo(nombre: String) = Mapper.of(guion.modelo).getProperty(nombre)?.isRequired == true

    private fun seTecleaSinMarca(nombre: String, panel: String) = paneles.dondeSeTeclea(nombre, panel).any { it.hasAttribute("required") == false && it.hasAttribute("requiredIf") == false }
}

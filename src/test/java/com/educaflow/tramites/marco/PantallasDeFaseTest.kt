package com.educaflow.tramites.marco

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.tramites.marco.comprobacion.MapaDelTramite
import com.educaflow.tramites.marco.comprobacion.alcompilar.PanelesEscritosAMano
import com.educaflow.tramites.marco.ejecucion.BotonesDisponibles
import com.educaflow.tramites.marco.generacion.internal.PantallasDeFase
import com.educaflow.tramites.marco.generacion.internal.RecorridoEnFrases
import com.educaflow.tramites.marco.guion.ES_DEL_CENTRO
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.LE_TOCA
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.prueba.Tramite
import com.educaflow.tramites.marco.vocabulario.Condicion
import groovy.lang.Binding
import groovy.lang.GroovyShell
import groovy.lang.Script
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.nio.file.Path
import javax.xml.parsers.DocumentBuilderFactory

/** Las pantallas generadas, evaluando sus condiciones como lo haría el navegador. */
class PantallasDeFaseTest {

    /** En todos los trámites, en todos sus estados y mirándolo todo tipo de gente, también quien tiene varios papeles a la vez. */
    @Test
    fun botones_seVeElQueSePuedePulsarYSoloEse() {
        val fallos = MundoDePrueba().use { mundo -> (GeneradorDeTramites.todos + GuionDeMuchos + Tramite.guion + ConRenuncia.deTodos).flatMap { Pantalla(it, mundo).botonesQueNoCuadran() } }

        assertEquals(emptyList<String>(), fallos.distinct().take(20))
    }

    @Test
    fun recorrido_diceLoQueSePinta() {
        val fallos = MundoDePrueba().use { mundo -> (GeneradorDeTramites.todos + GuionDeMuchos + Tramite.guion + ConRenuncia.deTodos).flatMap { Pantalla(it, mundo).loQueDiceElRecorridoYNoSePinta() } }

        assertEquals(emptyList<String>(), fallos.distinct().take(20))
    }

    @Test
    fun de_encuentraElGuionDelExpediente() = MundoDePrueba().use { mundo -> GeneradorDeTramites.todos.forEach { exigeQueSeEncuentre(it, mundo) } }

    private fun <T : ExpedienteResoluble> exigeQueSeEncuentre(guion: Guion<T>, mundo: MundoDePrueba) = assertSame(guion, guionDe(mundo.expediente(guion, guion.estadosIniciales.first(), emptyMap(), registrado = false)))
}

private class Pantalla<T : ExpedienteResoluble>(private val guion: Guion<T>, private val mundo: MundoDePrueba) {

    private val pantallas = PantallasDeFase(guion, guion.modelo.simpleName, PanelesEscritosAMano(Path.of(if (guion.states === States) "src/test/java" else "src/main/java", *guion.states.javaClass.packageName.split('.').toTypedArray(), "views.xml")))
    private val formularios: Map<String, List<Element>> = guion.states.phases.flatMap { fase -> formularios(pantallas.deLaFase(fase)).map { "${fase.code}/${it.getAttribute("state")}" to it } }.groupBy({ it.first }, { it.second })
    private val salidas = MapaDelTramite(guion).salidas
    private val dePapel = if (guion.admitePapel) listOf(false, true) else listOf(false)
    private val recorrido = RecorridoEnFrases(guion, MapaDelTramite(guion), "la oficina", emptyList()).todo()

    fun botonesQueNoCuadran(): List<String> = guion.estados.values.flatMap { estado -> GENTE.flatMap { alguien -> dePapel.flatMap { papel -> listOf(false, true).flatMap { registrado -> botonesQueNoCuadran(estado, alguien, papel, registrado) } } } }

    private fun botonesQueNoCuadran(estado: EstadoDelGuion<T>, alguien: Alguien, papel: Boolean, registrado: Boolean): List<String> {
        mundo.mira(alguien)
        if (sePuedeLlegar(estado, papel) == false) return emptyList()
        val expediente = { deUnEstado(estado, papel, registrado) }
        val sePueden = estado.botonesQuePulsaAlguien().map { it.evento }.filter { mundo.pulsa(guion, it, expediente()) }
        val esperados = sePueden.ifEmpty { listOf("EXIT") }.sorted()
        return formulariosDe(estado).flatMap { formulario ->
            CERTIFICADOS.flatMap { certificado ->
                val pantalla = Abierta(formulario, BotonesDisponibles(guion, expediente()).camposDePantalla() + certificado + ("presentadoEnPapel" to papel))
                val seVen = pantalla.visibles("button").sorted()
                val sePiden = pantalla.visibles("panel").filter { it.startsWith("pide-") }.map { it.removePrefix("pide-") }
                listOfNotNull(
                    "${guion.modelo.simpleName} ${estado.nombre} papel=$papel registrado=$registrado $alguien: se ven $seVen y se pueden $esperados".takeIf { seVen != esperados },
                    "${guion.modelo.simpleName} ${estado.nombre} $alguien: se pide lo de $sePiden y se pueden $sePueden".takeIf { sePiden.any { it !in sePueden } },
                )
            }
        }
    }

    /** A donde se firma algo que en papel no se emite no se llega en papel. De lo que depende de cualquier otra cosa no se sabe, y se mira. */
    private fun sePuedeLlegar(estado: EstadoDelGuion<T>, papel: Boolean): Boolean {
        val elPapel = { condicion: Condicion<T> -> condicion.campos == setOf("presentadoEnPapel") }
        val expediente = mundo.expediente(guion, estado.state, mapOf("presentadoEnPapel" to papel), registrado = true)
        val llegan = salidas.filter { it.estadoDeLlegada === estado.state }
        return estado.documentoQueSeFirma() == null || llegan.isEmpty() || llegan.any { salida -> (salida.boton.soloSi.condicionesUnidas + salida.casos).filter(elPapel).all { it.seCumple(expediente) } }
    }

    private fun deUnEstado(estado: EstadoDelGuion<T>, papel: Boolean, registrado: Boolean): T {
        val expediente = mundo.expediente(guion, estado.state, mapOf("presentadoEnPapel" to papel), registrado)
        estado.documentoQueSeFirma()?.let { documento ->
            expediente.historialEstados.clear()
            val emisor = guion.estadosQueLoEmiten(documento).firstOrNull() ?: return expediente
            mundo.pon(expediente, emisor.state, "ALTA")
            mundo.pon(expediente, estado.state, emisor.botonesQueLoEmiten(documento).first().evento)
        }
        return expediente
    }

    /** Las frases y el documento a la vista de cada estado, para el interesado y para el centro. */
    fun loQueDiceElRecorridoYNoSePinta(): List<String> = guion.estados.values.flatMap { estado ->
        val lineas = recorrido.substringAfter("- ${estado.nombre} «").substringBefore("\n- ").lines()
        val dice = { principio: String -> lineas.filter { it.startsWith("    $principio: «") }.map { it.substringAfter("«").substringBeforeLast("»") } }
        val aLaVista = lineas.find { it.startsWith("    a la vista: ") }.orEmpty()
        formulariosDe(estado).flatMap { formulario ->
            val pinta = { leToca: Boolean, papel: Boolean, delCentro: Boolean -> Abierta(formulario, mapOf(LE_TOCA to leToca, ES_DEL_CENTRO to delCentro, "presentadoEnPapel" to papel), siFalta = "algo") }
            val enPapel = dice("en papel se le dice").ifEmpty { dice("se le dice") }
            val documento = estado.textos.aLaVista
            listOfNotNull(
                "ayuda".takeIf { pinta(true, false, true).textos() != dice("se le dice") },
                "ayuda en papel".takeIf { pinta(true, true, true).textos() != enPapel },
                "losDemasLeen".takeIf { (dice("los demás leen") + dice("se lee")).let { leen -> leen.isNotEmpty() && pinta(false, false, false).textos() != leen } },
                "lo ve el interesado".takeIf { pinta(true, false, false).veElDocumento() != (documento != null && "solo para el centro" !in aLaVista) },
                "lo ve el centro".takeIf { pinta(true, false, true).veElDocumento() != (documento != null && documento.comoSeLlama in aLaVista) },
            ).map { "${guion.modelo.simpleName} ${estado.nombre}: no es verdad lo que dice el recorrido de $it" }
        }
    }

    private fun Abierta.veElDocumento() = visibles("panel").any { it.startsWith("ver-") }

    private fun formulariosDe(estado: EstadoDelGuion<T>) = formularios.getValue(estado.nombre)

    private companion object {
        val PAPELES = listOf(Alguien(creador = true), Alguien(perfiles = setOf(Profile.TRAMITADOR)), Alguien(perfiles = setOf(Profile.SECRETARIO)), Alguien(perfiles = setOf(Profile.DIRECTOR)), Alguien(cargos = setOf(CargoCodigo.JEFE_ESTUDIOS)), Alguien(elegido = true), Alguien(loEmitio = true))
        val GENTE = (PAPELES.flatMap { uno -> PAPELES.map { uno y it } } + PAPELES.map { it y PAPELES[0] y Alguien(loEmitio = true) } + PAPELES.map { it y Alguien(loEmitio = true) y PAPELES[1] } + PAPELES.map { it.copy(delCentro = false) } + PAPELES.map { it.copy(admin = true) } + Alguien() + Alguien(admin = true) + MundoDePrueba.QUIEN_TODO_LO_PUEDE).distinct()
        val CERTIFICADOS = listOf(mapOf("situacionFirma" to "SIN_CERTIFICADO", "firmaEnServidor" to false), mapOf("situacionFirma" to "FICHERO_CON_CLAVE", "firmaEnServidor" to true))
    }
}

/** Un formulario abierto con esos valores. Lo que está dentro de algo que no se ve, no se ve. */
internal class Abierta(private val formulario: Element, private val valores: Map<String, Any?>, private val siFalta: Any? = null) {

    fun visibles(etiqueta: String): List<String> = todos(formulario).filter { it.tagName == etiqueta }.map { it.getAttribute("name") }

    /** Los campos que se pueden rellenar para pulsar ese botón, y si son obligatorios. */
    fun pide(evento: String): Map<String, Boolean> {
        val recuadro = todos(formulario).find { it.getAttribute("name") == "pide-$evento" } ?: return emptyMap()
        val seRellenan = todos(recuadro).filter { it.tagName == "field" && it.getAttribute("readonly") != "true" && it.getAttribute("hidden") != "true" }
        return seRellenan.associate { it.getAttribute("name") to (it.getAttribute("required") == "true" || (it.hasAttribute("requiredIf") && seCumple(it.getAttribute("requiredIf")))) }
    }

    fun campo(nombre: String) = todos(formulario).first { it.tagName == "field" && it.getAttribute("name") == nombre && it.getAttribute("readonly") != "true" }

    fun boton(evento: String) = todos(formulario).first { it.tagName == "button" && it.getAttribute("name") == evento }

    fun textos(): List<String> = todos(formulario).filter { it.tagName == "help" }.map { it.textContent }

    private fun todos(elemento: Element): List<Element> = elemento.hijos().filter { seCumple(it.getAttribute("showIf")) }.flatMap { listOf(it) + todos(it) }

    private fun seCumple(condicion: String) = condicion.isEmpty() || enGroovy(condicion).let { guion ->
        guion.binding = object : Binding() {
            override fun hasVariable(nombre: String) = true

            override fun getVariable(nombre: String): Any? = if (nombre in valores) valores[nombre] else siFalta
        }
        guion.run().let { it == true || (it is String && it.isNotEmpty()) }
    }

    private companion object {
        val yaCompilados = HashMap<String, Script>()

        fun enGroovy(condicion: String) = yaCompilados.getOrPut(condicion) { GroovyShell().parse(condicion) }
    }
}

internal fun formularios(pantallas: String): List<Element> = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(pantallas.byteInputStream()).documentElement.hijos().filter { it.tagName == "form" }

private fun Element.hijos(): List<Element> = (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

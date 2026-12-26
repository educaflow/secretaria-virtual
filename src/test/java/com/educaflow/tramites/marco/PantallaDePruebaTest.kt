package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.comprobacion.ComprobacionDelGuion
import com.educaflow.tramites.marco.comprobacion.MapaDelTramite
import com.educaflow.tramites.marco.comprobacion.alcompilar.PanelesEscritosAMano
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDeCamposVacios
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDePaneles
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.EnsayoDelCodigo
import com.educaflow.tramites.marco.generacion.internal.PantallasDeFase
import com.educaflow.tramites.marco.generacion.internal.RecorridoEnFrases
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.Ayuda.Forma
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.prueba.Tramite
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.siempre
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.nio.file.Path
import kotlin.io.path.readText

/**
 * Lo que se ve en las pantallas del trámite de prueba y lo que cuenta su recorrido.
 *
 * Lo esperado está escrito a mano leyendo prueba/Tramite.kt y **MUST NOT** copiarse de lo que genera el marco. Que la pantalla y el servidor digan lo mismo en los trámites de verdad lo mira [PantallasDeFaseTest].
 */
class PantallaDePruebaTest {

    private val paneles = PanelesEscritosAMano(Path.of("src/test/java/com/educaflow/tramites/marco/prueba/views.xml"))
    private val recorrido = RecorridoEnFrases(Tramite.guion, MapaDelTramite(Tramite.guion), "la oficina", emptyList()).todo().lines().map { it.trim() }

    private fun pantalla(estado: State, vararg valores: Pair<String, Any?>) = Abierta(formularios(PantallasDeFase(Tramite.guion, "Ayuda", paneles).deLaFase(estado.phase)).first { it.getAttribute("state") == estado.code }, mapOf(*valores))

    /** Con él se prueba todo lo demás: no puede tener ninguna pega. */
    @Test
    fun repaso_elTramiteDePruebaNoTieneFallos() {
        val caminos = ComprobacionDeCamposVacios(Tramite.guion)

        assertEquals(emptyList<String>(), ComprobacionDelGuion.fallos(Tramite.guion) + caminos.fallos() + EnsayoDelCodigo(Tramite.guion, caminos).fallos() + ComprobacionDePaneles(Tramite.guion, paneles).fallos())
    }

    /****************************************************************************/
    /***************************** Lo que se rellena ****************************/
    /****************************************************************************/

    private val obligatorio = true
    private val optativo = false

    @Test
    fun solicitud_elMotivoSoloSiEsUrgente() {
        val sinUrgencia = mapOf("urgente" to optativo, "fechaCompra" to obligatorio, "presupuesto" to optativo)

        assertEquals(sinUrgencia, pantalla(States.DATOS, "puedeGuardarDatos" to true, "urgente" to false).pide("GUARDAR_DATOS"))
        assertEquals(sinUrgencia + ("motivoUrgencia" to obligatorio), pantalla(States.DATOS, "puedeGuardarDatos" to true, "urgente" to true).pide("GUARDAR_DATOS"))
        assertEquals(emptyMap<String, Boolean>(), pantalla(States.DATOS, "puedeGuardarDatos" to false, "urgente" to true).pide("GUARDAR_DATOS"))
    }

    @Test
    fun resolucion_loQueTocaSegunLoQueSeDecide() {
        val pide = { decision: String?, forma: String? -> pantalla(States.RESOLUCION, "puedeResolver" to true, "decision" to decision, "forma" to forma).pide("RESOLVER") - "decision" }

        assertEquals(emptyMap<String, Boolean>(), pide(null, null))
        assertEquals(mapOf("importe" to obligatorio, "forma" to obligatorio, "cuenta" to optativo), pide("CONCEDER", "EFECTIVO"))
        assertEquals(mapOf("importe" to obligatorio, "forma" to obligatorio, "cuenta" to obligatorio), pide("CONCEDER", "TRANSFERENCIA"))
        assertEquals(mapOf("motivoDenegacion" to obligatorio), pide("DENEGAR", null))
        assertEquals(mapOf("motivoDevolucion" to obligatorio), pide("DEVOLVER", "TRANSFERENCIA"))
        assertEquals(mapOf("decision" to obligatorio), pantalla(States.RESOLUCION, "puedeResolver" to true).pide("RESOLVER"))
    }

    @Test
    fun verificacion_seEligeAQuienEsDelCentroYProfesor() {
        val correcta = pantalla(States.VERIFICACION, "puedeVerificar" to true, "resultadoVerificacion" to "CORRECTO")

        assertEquals(setOf("resultadoVerificacion", "tutor", "instructor"), correcta.pide("VERIFICAR").keys)
        assertTrue(correcta.campo("tutor").getAttribute("domain").let { "cu.centro = :centro" in it && "'PROFESOR'" in it })
    }

    /****************************************************************************/
    /******************************* Lo que se ve *******************************/
    /****************************************************************************/

    /** El preprocesador pone la cabecera en cada `<include-panels>` que no lleve `header="false"`: con varios en la pantalla, la fase y el estado salían repetidos. */
    @Test
    fun cabecera_saleUnaVezYLaPrimera() {
        val pantallas = Tramite.guion.estados.keys.map { it.phase }.distinct().flatMap { formularios(PantallasDeFase(Tramite.guion, "Ayuda", paneles).deLaFase(it)) }

        assertTrue(pantallas.isNotEmpty())
        pantallas.forEach { formulario ->
            val incluidos = formulario.getElementsByTagName("include-panels").let { lista -> (0 until lista.length).map { lista.item(it) as Element } }
            val cabeceras = incluidos.flatMap { uno -> listOfNotNull("cabecera".takeIf { uno.getAttribute("header") != "false" }) + uno.textContent.lines().map { it.trim() }.filter { it == "subsysExpedientes-template-header-panel" } }

            assertEquals(1, cabeceras.size, formulario.getAttribute("state"))
            assertEquals("subsysExpedientes-template-header-panel", incluidos.first().textContent.trim(), formulario.getAttribute("state"))
            assertEquals(formulario, incluidos.first().parentNode, formulario.getAttribute("state"))
        }
    }

    /** Lo que [BotonesDisponiblesController] contesta al abrir no lo ha cambiado nadie: sin `x-dirty="false"` la pestaña salía con cambios sin guardar nada más abrirla. */
    @Test
    fun alAbrir_noQuedaNadaSinGuardar() {
        val delServidor = { formulario: Element -> formulario.getElementsByTagName("field").let { lista -> (0 until lista.length).map { lista.item(it) as Element } }.filter { campo -> campo.getAttribute("name").let { it.startsWith("puede") || it == "leToca" || it == "esDelCentro" } } }
        val pantallas = Tramite.guion.estados.keys.map { it.phase }.distinct().flatMap { formularios(PantallasDeFase(Tramite.guion, "Ayuda", paneles).deLaFase(it)) }

        assertTrue(pantallas.isNotEmpty())
        pantallas.forEach { formulario ->
            assertTrue(delServidor(formulario).map { it.getAttribute("name") }.containsAll(listOf("leToca", "esDelCentro")), formulario.getAttribute("state"))
            delServidor(formulario).forEach { assertEquals("false", it.getAttribute("x-dirty"), "${formulario.getAttribute("state")}: ${it.getAttribute("name")}") }
        }
    }

    /** Con qué se firma lo rellena el servidor al abrir: sin `x-dirty="false"` las pantallas en las que se firma se abrían con cambios sin guardar. */
    @Test
    fun alAbrirParaFirmar_noQuedaNadaSinGuardar() {
        val comunes = formularios(Path.of("src/main/java/com/educaflow/tramites/shared/firma/common-template-views.xml").readText()).single()
        val situacion = comunes.getElementsByTagName("panel").let { lista -> (0 until lista.length).map { lista.item(it) as Element } }.single { it.getAttribute("name") == "firmaDocumentoSituacion" }
        val rellenados = situacion.getElementsByTagName("field").let { lista -> (0 until lista.length).map { lista.item(it) as Element } }.associate { it.getAttribute("name") to it.getAttribute("x-dirty") }

        assertEquals(mapOf("situacionFirma" to "false", "firmaEnServidor" to "false"), rellenados)
    }

    /** Mientras se rellena, los datos ya salen en el panel de su botón: el de lectura salía además vacío y con el mismo título. */
    @Test
    fun datosDeLaSolicitud_unSoloPanelYNuncaVacio() {
        val rellenando = pantalla(States.DATOS, "puedeGuardarDatos" to true).visibles("panel")
        val mirando = pantalla(States.DATOS, "puedeGuardarDatos" to false)

        assertTrue("pide-GUARDAR_DATOS" in rellenando)
        assertFalse("datos-de-la-solicitud" in rellenando)
        assertTrue("datos-de-la-solicitud" in mirando.visibles("panel"))
        assertTrue("fechaCompra" in mirando.visibles("field"))
        assertTrue("datos-de-la-solicitud" in pantalla(States.VERIFICACION).visibles("panel"))
    }

    /** Lo que se ha decidido y quién lo ha hecho es cosa del centro. */
    @Test
    fun loDeDentro_elInteresadoNoLoVe() {
        val deDentro = listOf("tutor", "instructor", "opinion", "resultadoVerificacion")
        val escrito = (deDentro + "pdfSolicitudFirmada" + "pdfInformeFirmado").associateWith { "algo" }.toList().toTypedArray()

        val delCentro = pantalla(States.RESOLUCION, "esDelCentro" to true, *escrito)
        val interesado = pantalla(States.RESOLUCION, "esDelCentro" to false, *escrito)

        assertTrue(delCentro.visibles("field").containsAll(deDentro))
        assertTrue("ver-pdfInformeFirmado" in delCentro.visibles("panel"))
        assertEquals(emptySet<String>(), interesado.visibles("field").toSet() intersect deDentro.toSet())
        assertFalse("ver-pdfInformeFirmado" in interesado.visibles("panel"))
        assertTrue("pdfSolicitudFirmada" in interesado.visibles("field"))
    }

    /** Hasta que no está firmada puede cambiar. */
    @Test
    fun resolucionSinFirmar_elInteresadoNoLaVe() {
        val laVe = { estado: State, campo: String, delCentro: Boolean -> "ver-$campo" in pantalla(estado, "esDelCentro" to delCentro, campo to "algo").visibles("panel") }

        listOf(States.FIRMA_JEFATURA, States.FIRMA_SECRETARIO, States.FIRMA_DIRECTOR).forEach { firmandose ->
            assertTrue(laVe(firmandose, "pdfResolucion", true), firmandose.code)
            assertFalse(laVe(firmandose, "pdfResolucion", false), firmandose.code)
        }
        assertTrue(laVe(States.FACTURA, "pdfResolucionFirmadaRegistroSalida", false))
    }

    @Test
    fun devolucion_quienTieneQueCorregirLaLee() {
        assertTrue("textoSubsanacion" in pantalla(States.DATOS, "leToca" to true, "textoSubsanacion" to "Falta un papel").visibles("field"))
        assertFalse("textoSubsanacion" in pantalla(States.DATOS, "leToca" to true, "textoSubsanacion" to null).visibles("field"))
        assertTrue("motivoDevolucion" in pantalla(States.INFORME, "leToca" to true, "motivoDevolucion" to "Explíquelo mejor").visibles("field"))
        assertFalse("motivoDevolucion" in pantalla(States.INFORME, "leToca" to false, "motivoDevolucion" to "Explíquelo mejor").visibles("field"))
    }

    @Test
    fun textos_unosParaQuienLeTocaYOtrosParaLosDemas() {
        assertEquals(listOf("Escriba su opinión"), pantalla(States.INFORME, "leToca" to true).textos())
        assertEquals(listOf("El tutor está informando"), pantalla(States.INFORME, "leToca" to false).textos())
    }

    /** Lo que el interesado entrega después de la solicitud: por la web lo firma y en papel se adjunta escaneado. */
    @Test
    fun renuncia_enPapelSeAdjuntaEnVezDeFirmar() {
        val formulario = formularios(PantallasDeFase(ConRenuncia.deTodos.last(), "Ayuda", paneles).deLaFase(States.FIRMA_TUTOR.phase)).first { it.getAttribute("state") == States.FIRMA_TUTOR.code }
        val pantalla = { papel: Boolean -> Abierta(formulario, mapOf("puedeFirmarInforme" to true, "presentadoEnPapel" to papel, "situacionFirma" to "SIN_CERTIFICADO", "firmaEnServidor" to false)) }

        assertTrue("escaneado" in pantalla(true).visibles("panel"))
        assertEquals("Presentar el escaneado", pantalla(true).boton("FIRMAR_INFORME").getAttribute("title"))
        assertFalse("escaneado" in pantalla(false).visibles("panel"))
        assertEquals("Firmar y presentar la alegación", pantalla(false).boton("FIRMAR_INFORME").getAttribute("title"))
    }

    @Test
    fun denegada_elInteresadoLeePorQue() = assertTrue("motivoDenegacion" in pantalla(States.DENEGADA, "esDelCentro" to false, "motivoDenegacion" to "No queda dinero").visibles("field"))

    /****************************************************************************/
    /**************************** Lo que se puede pulsar ************************/
    /****************************************************************************/

    @Test
    fun botones_cadaUnoElSuyoYSiNoSalir() {
        assertEquals(listOf("INFORMAR"), pantalla(States.INFORME, "puedeInformar" to true).visibles("button"))
        assertEquals(listOf("REASIGNAR"), pantalla(States.INFORME, "puedeReasignar" to true).visibles("button"))
        assertEquals(listOf("EXIT"), pantalla(States.INFORME).visibles("button"))
        assertEquals(listOf("EXIT"), pantalla(States.FIRMA_DIRECTOR, "leToca" to true, "esDelCentro" to true).visibles("button"))
    }

    /** Lo que no tiene marcha atrás se pregunta antes. */
    @Test
    fun botones_preguntanAntesDeFirmarYDeCerrar() {
        val pregunta = { estado: State, evento: String -> pantalla(estado, "puede" + evento.lowercase().split('_').joinToString("") { it.replaceFirstChar(Char::uppercase) } to true, "situacionFirma" to "SIN_CERTIFICADO", "firmaEnServidor" to false).boton(evento).getAttribute("prompt") }

        assertEquals("Se cerrará", pregunta(States.FACTURA, "CERRAR_POR_PLAZO"))
        assertTrue("no se podrá modificar" in pregunta(States.FIRMA_JEFATURA, "FIRMAR_RESOLUCION"))
        assertTrue("no podrá recuperarlo" in pregunta(States.DATOS, "DELETE"))
        assertEquals("", pregunta(States.RESOLUCION, "RESOLVER"))
    }

    /****************************************************************************/
    /******************** Lo que lee el jefe de secretaría **********************/
    /****************************************************************************/

    /** De este párrafo, el estado y sus botones. */
    private fun delEstado(estado: State): List<String> = recorrido.dropWhile { it.startsWith("- ${estado.phase.code}/${estado.code} ") == false }.let { listOf(it.first()) + it.drop(1).takeWhile { linea -> linea.startsWith("- ") == false } }

    private fun exigeQueDiga(estado: State, vararg trozos: List<String>) = trozos.forEach { trozo -> assertTrue(delEstado(estado).any { linea -> trozo.all { it in linea } }, "$trozo en ${delEstado(estado)}") }

    @Test
    fun recorrido_diceQuienPulsaCadaCosa() {
        exigeQueDiga(States.INFORME, listOf("le toca al tutor"), listOf("REASIGNAR", "la unidad tramitadora"))
        exigeQueDiga(States.FACTURA, listOf("le toca a quien presenta la solicitud"), listOf("CERRAR_POR_PLAZO", "la unidad tramitadora", "han pasado diez días"))
        exigeQueDiga(States.FIRMA_JEFATURA, listOf("FIRMAR_RESOLUCION", "solo quien lo ha escrito"))
    }

    @Test
    fun recorrido_diceQueEsObligatorio() {
        exigeQueDiga(States.DATOS, listOf("pide fechaCompra", ": obligatorio", "10 días"), listOf("pide presupuesto", ": optativo"), listOf("pide motivoUrgencia", "solo si urgente", ": obligatorio"))
        exigeQueDiga(States.RESOLUCION, listOf("pide importe", "solo si decision es CONCEDER", ": obligatorio;"), listOf("pide cuenta", "obligatorio solo si forma es TRANSFERENCIA"), listOf("pide motivoDenegacion", "solo si decision es DENEGAR"))
    }

    @Test
    fun recorrido_diceEnQueAcaba() {
        exigeQueDiga(States.FIRMA_JEFATURA, listOf("si decision es CONCEDER", "FIRMA_SECRETARIO"), listOf("si decision no es CONCEDER", "FIRMA_DIRECTOR"))
        exigeQueDiga(States.FIRMA_DIRECTOR, listOf("si decision es CONCEDER", "se completa la resolución", "PENDIENTE_FACTURA"), listOf("si decision es DENEGAR", "se completa la resolución", "DENEGADA"))
        exigeQueDiga(States.RESOLUCION, listOf("si decision es DEVOLVER", "PENDIENTE_INFORME", "devuelto con la explicación de motivoDevolucion"))
        exigeQueDiga(States.FACTURA, listOf("SIN_FACTURA", "SIN NINGÚN DOCUMENTO", "no ha traído la factura", "avisando"))
    }

    /** La oficina no puede hacer nada hasta que pasen los diez días, y eso hay que saberlo al revisarlo. */
    @Test
    fun recorrido_avisaDeDondeSePuedeQuedarParado() {
        exigeQueDiga(States.FACTURA, listOf("OJO", "si han pasado diez días"))
        exigeQueDiga(States.DATOS, listOf("CERRAR_SIN_CORREGIR", "lo pulsa la unidad tramitadora"))
        assertFalse(delEstado(States.DATOS).any { "OJO" in it })
        assertFalse(delEstado(States.INFORME).any { "OJO" in it })
    }

    @Test
    fun recorrido_diceQuienPuedeSerLaPersonaElegida() = exigeQueDiga(States.VERIFICACION, listOf("pide tutor", "solo si resultadoVerificacion es CORRECTO", "solo se ofrece a usuarios del centro de tipo PROFESOR"))

    /** Con FORMA distinta de EFECTIVO, el director no tendría ningún botón. */
    @Test
    fun recorrido_avisaSiQuienTieneElTurnoQuizaNoPuedaHacerNada() {
        val dudoso = { soloSi: Condicion<Ayuda> -> OtroGuion { enEl(States.RESOLUCION, Quien.JEFATURA_ESTUDIOS) { boton("RESOLVER", "Resolver", soloSi = soloSi) { cierraSinDocumento(States.DENEGADA, "x", avisando = Aviso("Denegada", "No ha podido ser.", motivo = Ayuda::getMotivoDenegacion, paraElCargo = CargoCodigo.JEFE_ESTUDIOS)) } } } }
        val cuenta = { soloSi: Condicion<Ayuda> -> dudoso(soloSi).guion.let { RecorridoEnFrases(it, MapaDelTramite(it), "la oficina", listOf("ESTA DUDA")).todo() } }

        assertTrue("OJO: la jefatura de estudios solo puede hacer algo si forma es EFECTIVO" in cuenta(cuando(Ayuda::getForma, Forma.EFECTIVO)))
        assertFalse("solo puede hacer algo si" in cuenta(siempre))
        assertTrue("- OJO: ESTA DUDA." in cuenta(siempre).substringAfter("LO QUE HAY QUE COMPROBAR A MANO"))
        assertTrue("avisando a quienes son la jefatura de estudios: «Denegada. No ha podido ser.», y detrás motivoDenegacion" in cuenta(siempre), cuenta(siempre))
    }

    @Test
    fun recorrido_diceQueSeRegistraYQueSeManda() {
        val documento = { nombre: String -> recorrido.dropWhile { it != "- $nombre" }.drop(1).takeWhile { it.startsWith("- ") == false }.joinToString(" ") }

        assertTrue("no se registra" in documento("el informe"))
        assertTrue("se registra de salida y se notifica" in documento("la resolución"))
        assertTrue("no se le manda al interesado porque lo recoge en ventanilla" in documento("el certificado"))
        assertTrue("se registra de entrada" in documento("la factura"))
        assertTrue("SECRETARIO en su bandeja de firmas, solo si decision es CONCEDER" in documento("la resolución"))
    }
}

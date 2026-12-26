package com.educaflow.tramites.marco.generacion.internal

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.tramites.marco.comprobacion.alcompilar.PanelesEscritosAMano
import com.educaflow.tramites.marco.generacion.FicherosGenerados
import com.educaflow.tramites.marco.guion.BACK
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.ES_DEL_CENTRO
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.LE_TOCA
import com.educaflow.tramites.marco.guion.TextosDelEstado
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo

/** Las pantallas de cada estado. Los paneles con los datos los escribe quien hace el trámite en el views.xml de la raíz; lo demás sale del guion. */
internal class PantallasDeFase<T : ExpedienteResoluble>(private val guion: Guion<T>, private val codigo: String, private val panelesDeLaRaiz: PanelesEscritosAMano) {

    private val campos = CampoEnPantalla(guion)

    /** Lo que se teclea en la solicitud y no está en ningún panel: se pinta solo y lo ve todo el mundo. */
    private val datosSinPanel = sinPanel(guion.botones.filter { it.loPulsa === Quien.SOLICITANTE && it.evento == "GUARDAR_DATOS" }.flatMap { it.camposPedidos })

    /** Lo que se va decidiendo por el camino: solo lo ve quien tramita. */
    private val decisiones: List<String> = run {
        val losPdf = guion.documentos.flatMap { it.campos.todos }
        sinPanel(guion.camposPedidos).map { it.nombre }.distinct() - datosSinPanel.map { it.nombre }.toSet() - losPdf.toSet()
    }

    private fun sinPanel(camposPedidos: List<CampoPedido<T>>) = panelesDeLaRaiz.sinPanel(camposPedidos, guion.panelesDeDatos)

    fun deLaFase(fase: Phase): String {
        val estados = fase.states.map { guion.estados[it] ?: EstadoDelGuion(guion, it, null, TextosDelEstado(null, "El expediente está cerrado")) }
        val firmas = estados.filter { firmaEnPantalla(it) != null }
        val cuerpo = estados.flatMap(::formularios) + estados.flatMap(::acciones) + firmas.flatMap(::accionesDeFirma)
        return (listOf(CABECERA, RAIZ, "", "    <!-- ${FicherosGenerados.CABECERA_DE_LO_GENERADO} -->", "") + cuerpo + "</object-views>").joinToString("\n", postfix = "\n")
    }

    /****************************************************************************/
    /******************************* Formularios ********************************/
    /****************************************************************************/

    /** El mismo para todos, y qué puede hacer quien lo mira lo dice [BotonesDisponiblesController] al abrirlo. El motor quiere además uno con el `profile` del estado si lo tiene. */
    private fun formularios(estado: EstadoDelGuion<T>): List<String> {
        val delPerfil = estado.state.profile?.takeIf { estado.botonesQuePulsaAlguien().isNotEmpty() }
        return listOf(delPerfil, null).distinct().flatMap { formulario(estado, it) }
    }

    private fun formulario(estado: EstadoDelGuion<T>, perfil: Profile?): List<String> {
        val nombre = "${estado.state.code}${perfil?.let { "-$it" }.orEmpty()}"
        val paneles = datos(estado) + devuelto(estado) + documentos(estado) + muestra(estado) + decidido(estado) + camposPedidos(estado) + firma(estado)
        val soloPara = perfil?.let { " profile=\"$it\"" }.orEmpty()
        val abre = """    <form state="${estado.state.code}"$soloPara onLoad="${nombreDeAccion(estado, "onLoad")}">"""
        return listOf(abre) + sangra(incluye(CABECERA_DEL_EXPEDIENTE) + paneles + avisos(estado, nombre) + pie(estado), 8) + listOf("    </form>", "")
    }

    private fun esDondeSeAdjuntaElEscaneado(estado: EstadoDelGuion<T>) = estado.state == guion.estadoDelEscaneado

    private fun quePiden(estado: EstadoDelGuion<T>, campo: String) = estado.botonesQuePulsaAlguien().filter { boton -> boton.camposPedidos.any { it.nombre == campo.substringBefore('.') } }

    private fun datos(estado: EstadoDelGuion<T>): List<String> {
        if (esDondeSeAdjuntaElEscaneado(estado)) { // Quien adjunta el escaneado todavía no ha tecleado nada.
            return incluido("presentadoenpapel.solicitud-escaneada-upload", quePiden(estado, "pdfSolicitudFirmada"))
        }
        val losDelTramite = guion.panelesDeDatos.flatMap { panel -> incluido(panel, panelesDeLaRaiz.editables(panel).flatMap { quePiden(estado, it) }) }
        val seTeclean = estado.botones.any { it.evento == "GUARDAR_DATOS" }
        val escaneado = if (guion.admitePapel && seTeclean) incluido("presentadoenpapel.solicitud-escaneada-readonly", emptyList()) else emptyList()
        return solicitante(estado) + losDelTramite + escaneado + interesado() + deLaSolicitud(estado)
    }

    /** Lo que se está rellenando ya sale en el panel de su botón: si es todo, este no se pinta, porque saldría vacío y con el mismo título. */
    private fun deLaSolicitud(estado: EstadoDelGuion<T>): List<String> {
        val cuandoSeVen = datosSinPanel.map { it.nombre }.distinct().associateWith { noPuede(quePiden(estado, it)) }
        val condiciones = cuandoSeVen.values.distinct()
        val seVeAlguno = if (null in condiciones) null else condiciones.singleOrNull() ?: condiciones.joinToString(" || ") { "($it)" }
        return panel("datos-de-la-solicitud", "Datos de la solicitud", cuandoSeVen.map { (campo, si) -> campos.deLectura(campo, si) }, seVeAlguno)
    }

    private fun solicitante(estado: EstadoDelGuion<T>): List<String> {
        if (guion.admiteRepresentacion == false) {
            return emptyList()
        }
        val quePiden = quePiden(estado, "personaSolicitante")
        return incluido(if (quePiden.isEmpty()) "solicitanteinteresada.persona-solicitante-readonly" else "solicitanteinteresada.persona-solicitante", quePiden)
    }

    /** Se puede rellenar si alguno de [losQueLoPiden] lo puede pulsar quien lo mira. */
    private fun incluido(panel: String, losQueLoPiden: List<Boton<T>>): List<String> {
        if (losQueLoPiden.isEmpty()) {
            return incluye("-$panel")
        }
        val abre = """<panel name="rellena-${panel.replace('.', '-')}" colSpan="12" showFrame="false" readonlyIf="${noPuede(losQueLoPiden)!!.enXml()}">"""
        return listOf(abre) + sangra(incluye(panel), 4) + "</panel>"
    }

    /** Sin `header="false"` el preprocesador pone la cabecera del expediente delante de cada uno, y saldría repetida: la pone [formulario] una sola vez. */
    private fun incluye(panel: String) = listOf("""<include-panels header="false">""", "    $panel", "</include-panels>")

    private fun noPuede(botones: List<Boton<T>>): String? = botones.map { "!${it.campoDePantalla}" }.distinct().joinToString(" && ").ifEmpty { null }

    /** Si ningún panel enseña de quién es el expediente, lo pone el marco. */
    private fun interesado(): List<String> {
        val yaEsta = panelesDeLaRaiz.todosLosCampos(guion.panelesDeDatos).any { it.startsWith("personaInteresada") }
        return if (yaEsta) emptyList() else panel("interesado", "Persona interesada", DATOS_DEL_INTERESADO)
    }

    /** Lo que hay que corregir. Solo lo ve quien lo tiene que corregir: lo que se dicen entre sí los de la oficina no es para el interesado. */
    private fun devuelto(estado: EstadoDelGuion<T>): List<String> = guion.motivosDeDevolucion(estado.turno).flatMap { campo ->
        panel("devuelto-$campo", campos.titulo(campo), listOf("""<field name="$campo" showTitle="false" readonly="true" colSpan="12"/>"""), "$campo!=null && $campo!='' && $LE_TOCA")
    }

    private fun muestra(estado: EstadoDelGuion<T>) = panel("muestra", "Resultado", estado.textos.muestra.map { campos.deLectura(it.nombreDelCampo()) })

    private fun decidido(estado: EstadoDelGuion<T>): List<String> {
        val sePiden = estado.botones.flatMap { it.camposPedidos }.map { it.nombre }
        val yaEstan = sePiden.toSet() + guion.motivosDeDevolucion(estado.turno) + estado.textos.muestra.map { it.nombreDelCampo() }
        val quedan = decisiones - yaEstan
        return panel("tramitacion", "Tramitación", quedan.map { campos.deLectura(it) }, "$ES_DEL_CENTRO && (${quedan.joinToString(" || ") { "$it!=null" }})")
    }

    private fun camposPedidos(estado: EstadoDelGuion<T>): List<String> = estado.botonesQuePulsaAlguien().flatMap { boton ->
        val camposPedidos = sinPanel(boton.camposPedidos)
        val visibles = camposPedidos.distinctBy { it.nombre }.map { campos.editable(it, camposPedidos) }
        if (visibles.isEmpty()) emptyList() else panel("pide-${boton.evento}", boton.tituloDelPanel, visibles + deLosQueDependen(camposPedidos), boton.campoDePantalla)
    }

    /** La pantalla solo sabe el valor de los campos que lleva dentro. */
    private fun deLosQueDependen(camposPedidos: List<CampoPedido<T>>): List<String> {
        val nombrados = camposPedidos.flatMap { it.sePideSi.campos + it.obligatorio.campos }.toSet()
        val centro = """<field name="centro" hidden="true"/>""".takeIf { camposPedidos.any { it.persona != null } }
        return (nombrados - camposPedidos.map { it.nombre }.toSet()).map { campos.oculto(it) } + listOfNotNull(centro)
    }

    /****************************************************************************/
    /******************************** Documentos ********************************/
    /****************************************************************************/

    /** El que está a la vista, entero; los demás que ya existan, para descargarlos. */
    private fun documentos(estado: EstadoDelGuion<T>): List<String> {
        val aLaVista = estado.textos.aLaVista
        val campoALaVista = aLaVista?.let { if (estado.documentoQueSeFirma() === it) it.campos.borrador else definitivo(it) }
        val visible = aLaVista?.let { panel("ver-$campoALaVista", campos.titulo(campoALaVista!!), visor(campoALaVista), siSePuedeVer(campoALaVista, estado, it)) }
        return visible.orEmpty() + descargas(estado, estado.botones.flatMap { it.camposPedidos }.map { it.nombre } + listOfNotNull(campoALaVista))
    }

    private fun descargas(estado: EstadoDelGuion<T>, yaEstan: List<String>): List<String> {
        val descargas = guion.documentos.flatMap { documento -> (descargables(documento) - yaEstan.toSet()).map { it to siSePuedeVer(it, estado, documento) } }.distinct()
        val siHayAlguno = descargas.joinToString(" || ") { (_, si) -> if ("&&" in si) "($si)" else si }
        return panel("documentos", "Documentos", descargas.map { (campo, si) -> campos.deLectura(campo, si) }, siHayAlguno)
    }

    private fun siSePuedeVer(campo: String, estado: EstadoDelGuion<T>, documento: Documento<T>) = if (estado.soloLoVeElCentro(documento)) "$campo!=null && $ES_DEL_CENTRO" else "$campo!=null"

    private fun definitivo(documento: Documento<T>) = when {
        documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_SALIDA -> documento.campos.registrado
        documento.porqueNoLoFirmaNadie == null -> documento.campos.firmado
        else -> documento.campos.borrador
    }

    private fun descargables(documento: Documento<T>) = listOfNotNull(definitivo(documento), documento.campos.registrado.takeIf { documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA })

    private fun visor(campo: String) = listOf(
        """<field name="visor${campo.replaceFirstChar(Char::uppercase)}" showTitle="false" readonly="true" colSpan="12">""",
        """    <viewer depends="$campo"><![CDATA[""",
        "        <>",
        """        <Box as="iframe" height="600" border="0" src={`ws/rest/com.axelor.meta.db.MetaFile/${"$"}{$campo.id}/content/download?inline=true&name=${"$"}{$campo.fileName}`} ></Box>""",
        "        </>",
        "        ]]></viewer>",
        "</field>",
    )

    /****************************************************************************/
    /**************************** Avisos, pie y firma ***************************/
    /****************************************************************************/

    /** Lo que dice el servidor lleva `x-dirty="false"`: llega al abrir la pantalla, y sin eso la aplicación creería que quien la mira ha cambiado algo y le avisaría al cerrarla. */
    private fun avisos(estado: EstadoDelGuion<T>, nombre: String): List<String> {
        val aLosDemas = estado.textos.losDemasLeen ?: "El expediente está en: ${estado.state.name}"
        val ayudas = (aQuienLeToca(estado) + (aLosDemas to "!$LE_TOCA")).map { (texto, si) -> """<help variant="info" colSpan="12" showIf="${si.enXml()}">${texto.enXml()}</help>""" }
        val loQueDiceElServidor = (estado.botonesQuePulsaAlguien().map { it.campoDePantalla } + LE_TOCA + ES_DEL_CENTRO).distinct().map { """<field name="$it" type="boolean" showIf="false" readonly="true" x-dirty="false"/>""" }
        val enPapel = """<field name="$EN_PAPEL" hidden="true"/>""".takeIf { guion.admitePapel }
        return panel("aviso-$nombre", null, ayudas + loQueDiceElServidor + listOfNotNull(enPapel))
    }

    /** Lo que se le dice, y cuándo: en papel puede ser otra cosa. */
    private fun aQuienLeToca(estado: EstadoDelGuion<T>): List<Pair<String, String>> {
        val ayuda = estado.textos.ayuda
        val enPapel = estado.textos.ayudaEnPapel
        val textos = if (ayuda == enPapel || guion.admitePapel == false) listOf(ayuda to LE_TOCA) else listOf(ayuda to "$LE_TOCA && !$EN_PAPEL", enPapel to "$LE_TOCA && $EN_PAPEL")
        return textos.mapNotNull { (texto, si) -> texto?.let { it to si } }
    }

    private fun pie(estado: EstadoDelGuion<T>): List<String> {
        val (izquierda, derecha) = estado.botonesQuePulsaAlguien().partition { it.evento == BACK || it.evento == "DELETE" }
        val siNoPuedeNada = noPuede(estado.botonesQuePulsaAlguien())?.let { " showIf=\"${it.enXml()}\"" }.orEmpty()
        val salir = """<button name="EXIT" colSpan="2" title="Salir" onClick="$EVENTO"$siNoPuedeNada/>"""
        return listOf("<footer>") + lado("buttons-left", izquierda.flatMap { botones(it, estado) }) + lado("buttons-right", derecha.flatMap { botones(it, estado) } + salir) + "</footer>"
    }

    private fun lado(nombre: String, botones: List<String>) = if (botones.isEmpty()) listOf("    <$nombre/>") else listOf("    <$nombre>") + botones.map { "        $it" } + "    </$nombre>"

    private fun botones(boton: Boton<T>, estado: EstadoDelGuion<T>): List<String> {
        val tituloEnPapel = boton.tituloEnPapel?.takeIf { guion.admitePapel }
        return when {
            boton.destino is Destino.FirmaRecibida -> botonesDeFirma(boton, estado)
            tituloEnPapel == null -> listOf(boton(boton, boton.titulo, boton.confirma, boton.campoDePantalla))
            else -> listOf(
                boton(boton, boton.titulo, boton.confirma, "${boton.campoDePantalla} && !$EN_PAPEL"),
                boton(boton, tituloEnPapel, boton.confirmaEnPapel, "${boton.campoDePantalla} && $EN_PAPEL"),
            )
        }
    }

    private fun botonesDeFirma(boton: Boton<T>, estado: EstadoDelGuion<T>): List<String> {
        val enPapel = seAdjuntaEscaneado(estado)
        val firmando = if (enPapel) "${boton.campoDePantalla} && !$EN_PAPEL" else boton.campoDePantalla
        val conAutoFirma = boton(boton, boton.titulo, boton.confirma, "$firmando && situacionFirma=='SIN_CERTIFICADO'", "serial:${nombreDeAccion(estado, "firmar")},$EVENTO")
        val enElServidor = boton(boton, boton.titulo, boton.confirma, "$firmando && firmaEnServidor", "serial:$EVENTO,${nombreDeAccion(estado, "olvidar-clave")}")
        val aMano = boton(boton, "Presentar el escaneado", null, "${boton.campoDePantalla} && $EN_PAPEL")
        return listOfNotNull(conAutoFirma, enElServidor, aMano.takeIf { enPapel })
    }

    private fun boton(boton: Boton<T>, titulo: String, confirma: String?, si: String, alPulsar: String = EVENTO): String {
        val anchura = if (titulo.length <= 15) "2" else "3"
        val atributos = listOf("name" to boton.evento, "colSpan" to anchura) + ASPECTO[boton.evento].orEmpty() + listOf("title" to titulo, "showIf" to si, "onClick" to alPulsar, "prompt" to confirma)
        return "<button${atributos.enAtributos()}/>"
    }

    /** El panel de firma va sin guion: con él, la clave del certificado quedaría de solo lectura. */
    private fun firma(estado: EstadoDelGuion<T>): List<String> {
        val boton = quienFirmaEnPantalla(estado) ?: return emptyList()
        val documento = checkNotNull(boton.documentoQueFirmaEnPantalla)
        val conLaClave = incluye("firma.firma-documento")
        val conCertificado = panel("firma", "Firma de ${documento.comoSeLlama}".replace("de el ", "del "), conLaClave, boton.campoDePantalla)
        if (seAdjuntaEscaneado(estado) == false) {
            return conCertificado
        }
        val fichero = """<field name="${documento.campos.firmado}" title="Escaneado y firmado a mano (PDF)" widget="binary-link" x-accept=".pdf" colSpan="8"/>"""
        return conCertificado + panel("escaneado", "Entregado en papel", listOf(fichero), "${boton.campoDePantalla} && $EN_PAPEL")
    }

    private fun quienFirmaEnPantalla(estado: EstadoDelGuion<T>) = estado.botones.find { it.documentoQueFirmaEnPantalla != null }

    private fun firmaEnPantalla(estado: EstadoDelGuion<T>) = estado.botones.mapNotNull { it.destino as? Destino.FirmaRecibida }.find { it.firma is Firma.EnPantalla }

    /** La solicitud en papel se adjunta antes de teclear los datos, así que nunca llega aquí. */
    private fun seAdjuntaEscaneado(estado: EstadoDelGuion<T>) = guion.admitePapel && estado.state !in guion.estadosSinPresentar && firmaEnPantalla(estado)?.documento?.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA

    /****************************************************************************/
    /********************************* Acciones *********************************/
    /****************************************************************************/

    private fun nombreDeAccion(estado: EstadoDelGuion<T>, que: String) = "exp-$codigo-${estado.state.phase.code}-${estado.state.code}-$que-action"

    private fun acciones(estado: EstadoDelGuion<T>): List<String> {
        val personas = estado.botones.flatMap { it.camposPedidos }.mapNotNull { DE_PERSONAS[it.nombre] }
        val llamadas = personas + LO_QUE_PUEDE + listOfNotNull(nombreDeAccion(estado, "situacion-firma").takeIf { firmaEnPantalla(estado) != null })
        val grupo = listOf("""<action-group name="${nombreDeAccion(estado, "onLoad")}">""") + llamadas.map { """    <action name="$it"/>""" } + "</action-group>"
        return sangra(grupo, 4) + ""
    }

    private fun accionesDeFirma(estado: EstadoDelGuion<T>): List<String> {
        val firma = firmaEnPantalla(estado)!!
        val modelo = guion.modelo.name
        return sangra(listOf(
            """<action-record name="${nombreDeAccion(estado, "situacion-firma")}" model="$modelo">""",
            """    <field name="situacionFirma" expr="call:$CERTIFICADOS:getSituacionFirma()"/>""",
            """    <field name="firmaEnServidor" expr="call:$CERTIFICADOS:isFirmaEnServidor()"/>""",
            "</action-record>",
            """<action-method name="${nombreDeAccion(estado, "firmar")}">""",
            """    <call class="com.educaflow.tramites.shared.firma.FirmaClienteController" method='firmarDocumentoEnCampo(id,"${firma.documento.campos.borrador}","${firma.documento.campos.firmado}","${firma.firma.recuadroDeFirma}")'/>""",
            "</action-method>",
            """<action-record name="${nombreDeAccion(estado, "olvidar-clave")}" model="$modelo">""",
            """    <field name="claveCertificado" expr="eval: null"/>""",
            "</action-record>",
        ), 4) + ""
    }

    private fun panel(nombre: String, titulo: String?, contenido: List<String>, si: String? = null): List<String> {
        if (contenido.isEmpty()) {
            return emptyList()
        }
        val conTitulo = titulo?.let { " title=\"${it.enXml()}\"" }.orEmpty()
        val sinMarco = if (titulo == null) " showFrame=\"false\"" else ""
        val seVe = si?.let { " showIf=\"${it.enXml()}\"" }.orEmpty()
        return listOf("""<panel name="$nombre"$conTitulo colSpan="12"$sinMarco$seVe>""") + contenido.map { "    $it" } + "</panel>"
    }

    private fun sangra(lineas: List<String>, espacios: Int) = lineas.map { " ".repeat(espacios) + it }

    private companion object {
        const val CABECERA = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        const val RAIZ = """<object-views xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns="http://axelor.com/xml/ns/object-views" xsi:schemaLocation="http://axelor.com/xml/ns/object-views https://axelor.com/xml/ns/object-views/object-views_8.1.xsd">"""
        const val CABECERA_DEL_EXPEDIENTE = "subsysExpedientes-template-header-panel"
        const val EN_PAPEL = "presentadoEnPapel"
        const val LO_QUE_PUEDE = "tramites-loQuePuede-action"
        val DE_PERSONAS = mapOf("personaSolicitante" to "subsysExpedientes-persona-solicitante-onLoad-action", "personaInteresada" to "subsysExpedientes-persona-interesada-onLoad-action")
        val DATOS_DEL_INTERESADO = listOf(
            """<field name="personaInteresada.apellidos" title="Apellidos" colSpan="5" readonly="true"/>""",
            """<field name="personaInteresada.nombre" title="Nombre" colSpan="4" readonly="true"/>""",
            """<field name="personaInteresada.dni" title="DNI/NIE" colSpan="3" readonly="true"/>""",
        )
        val ASPECTO = mapOf(BACK to listOf("outline" to "true"), "DELETE" to listOf("css" to "btn-danger", "outline" to "true", "icon" to "trash"))
        const val EVENTO = "subsysTramitador-event-action"
        const val CERTIFICADOS = "com.educaflow.subsystem.criptografia.controller.CertificadoDigitalController"
    }
}

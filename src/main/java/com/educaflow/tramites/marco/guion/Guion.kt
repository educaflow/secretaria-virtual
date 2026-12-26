package com.educaflow.tramites.marco.guion

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.TipoExpedienteStates
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import com.educaflow.tramites.marco.vocabulario.siempre
import kotlin.reflect.KFunction1

/**
 * El guion de un tipo de expediente: qué documentos tiene, a quién le toca en cada estado y qué hace cada botón.
 *
 * Cada trámite tiene uno, y lo rellena con las palabras que hereda de [TramiteConSolicitud]. [paquete] es el del `Tramite.kt`: ahí se escribe lo generado.
 *
 * Es un **dato**: al crearse no ejecuta nada del trámite, así que se puede leer entero. De él salen, sin que haya que
 * escribirlos, las clases de fase, los validadores, las pantallas, el diagrama y el recorrido en frases, y sobre él se
 * comprueba que no falta nada. El skill developer-create-expediente dice cómo se escribe.
 */
internal class Guion<T : ExpedienteResoluble>(val paquete: String, val modelo: Class<T>, val states: TipoExpedienteStates, val admitePapel: Boolean, val admiteRepresentacion: Boolean) {

    private val escritos = LinkedHashMap<State, EstadoDelGuion<T>>()
    private val anyadidos = mutableListOf<Pair<State, (EstadoDelGuion<T>) -> Unit>>()
    val documentos = mutableListOf<Documento<T>>()
    val personas = mutableListOf<PersonaElegida<T>>()
    val destinosSinUsar = LinkedHashMap<Destino<T>, String>()
    val panelesDeDatos = mutableListOf<String>()
    var alCrear: (T) -> Unit = {}

    /** Si el trámite ha escrito su `alCrear`. */
    val calculaAlCrear get() = alCrear.javaClass.name.esDeUnTramite()

    /** Donde se adjunta escaneada la solicitud que se entregó en papel, o `null` si el trámite no admite papel. */
    val estadoDelEscaneado: State? = if (admitePapel) checkNotNull(comun("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO")) { "Con admitePapel = true falta el estado PENDIENTE_DOCUMENTO_ESCANEADO en la fase ENTRADA" } else null

    val estadoDeEntradaDeDatos: State = checkNotNull(comun("ENTRADA", "ENTRADA_DATOS")) { "Falta el estado ENTRADA_DATOS en la fase ENTRADA" }

    val estadoDePresentacion: State = checkNotNull(comun("ENTRADA", "PENDIENTE_PRESENTACION")) { "Falta el estado PENDIENTE_PRESENTACION en la fase ENTRADA" }

    /** Todos los estados en los que puede empezar un expediente. */
    val estadosIniciales: List<State> = listOfNotNull(estadoDeEntradaDeDatos, estadoDelEscaneado)

    /** Aquellos en los que quien presenta la solicitud todavía la está preparando, o corrigiendo. */
    val estadosSinPresentar: Set<State> = estadosIniciales.toSet() + estadoDePresentacion

    /** Por qué se acepta que una solicitud devuelta que nadie corrige se quede abierta. */
    var porqueLaDevueltaPuedeQuedarseAbierta: String? = null

    /** Lo que se ha escrito donde no se puede: lo dice el repaso. */
    val erroresAlEscribirlo = mutableListOf<String>()

    /** Todos los estados: los escritos y los que ponen las firmas. Perezoso porque los documentos se escriben antes que los estados. */
    val estados: Map<State, EstadoDelGuion<T>> by lazy {
        val (enEscritos, enOtros) = anyadidos.partition { (estado, _) -> estado in escritos }
        enEscritos.forEach { (estado, botones) -> escritos.getValue(estado).conMas(botones) }
        val deMas = enOtros.map { (estado, botones) -> EstadoDelGuion(this, estado, null, TextosDelEstado()).conMas(botones) }
        documentos.forEach { it.alCompletarse }
        val deFirma = EstadosQueEsperanFirma(this, escritos.values + deMas).todos()
        escritos.keys.filter { it in deFirma }.forEach { erroresAlEscribirlo += "${it.phase.code}/${it.code} lo pone el marco, porque ahí se espera una firma: para añadirle botones es masBotonesEn(…)" }
        deMas.forEach { deFirma[it.state].recibe(it) }
        escritos + deFirma
    }

    private fun EstadoDelGuion<T>.conMas(masBotones: (EstadoDelGuion<T>) -> Unit) = apply {
        siempreQue = if (state in estadosSinPresentar) yaSeRegistro else siempre
        masBotones(this)
    }

    /** Una tarea que ya está en la bandeja de otro no se le puede quitar: si el expediente se fuera a otro sitio, al firmarla fallaría. */
    private fun EstadoDelGuion<T>?.recibe(deMas: EstadoDelGuion<T>) = when {
        this == null -> erroresAlEscribirlo += "En ${deMas.nombre} hay un masBotonesEn(…), que es para los estados que pone el marco: falta decir a quién le toca"
        turno == null -> erroresAlEscribirlo += "${deMas.nombre} espera a que alguien firme en su bandeja, y esa firma no se puede retirar: ahí no puede haber más botones"
        deMas.sinDecirDeQuien().isNotEmpty() -> erroresAlEscribirlo += "En ${deMas.nombre} hay que decir quién pulsa ${deMas.sinDecirDeQuien().joinToString()}: loPulsa = …"
        else -> botones += deMas.botones
    }

    private fun EstadoDelGuion<T>.sinDecirDeQuien() = botones.filter { it.loDisparaElSistema }.map { it.evento }

    /** Cuando se devuelve para subsanar ya hay un asiento de entrada que apunta al expediente. */
    val yaSeRegistro = Condicion<T>("ya se había presentado", null) { it.pdfJustificanteRegistroEntrada != null }

    /****************************************************************************/
    /**************************** Lo que se apunta ******************************/
    /****************************************************************************/

    fun anyadeBotonesEn(estado: State, botones: (EstadoDelGuion<T>) -> Unit) {
        anyadidos += estado to botones
    }

    fun escribe(estado: EstadoDelGuion<T>) {
        if (estado.state in escritos) {
            erroresAlEscribirlo += "${estado.nombre} está escrito dos veces: el segundo borraría al primero. Para añadirle botones es masBotonesEn(…)"
        }
        escritos[estado.state] = estado
    }

    /** Si ya estaba escrito, se queda este sin decir nada. */
    fun escribeElFinal(estado: EstadoDelGuion<T>) {
        escritos[estado.state] = estado
    }

    /****************************************************************************/
    /************************* Lo que pregunta el marco *************************/
    /****************************************************************************/

    /** Un estado de las fases que son iguales en todos los trámites, o `null` si este no lo tiene. */
    fun comun(fase: String, estado: String): State? = states.getState(fase, estado).orElse(null)

    /** Dónde empieza un expediente recién creado. */
    fun estadoInicial(expediente: T): State = if (vaEnPapel(expediente)) checkNotNull(estadoDelEscaneado) else estadoDeEntradaDeDatos

    fun ponLosValoresIniciales(expediente: T) = alCrear(expediente)

    val botones: List<Boton<T>> get() = estados.values.flatMap { it.botones }

    val camposPedidos: List<CampoPedido<T>> get() = botones.flatMap { it.camposPedidos }

    /** Los que ponen las firmas: a ellos solo se llega emitiendo el documento. */
    val estadosDeEspera: Set<State> get() = documentos.flatMap { it.firmas }.mapNotNull { it.estadoDeEspera }.toSet()

    fun marcaUsado(destino: Destino<T>): Destino<T> = destino.also { destinosSinUsar.remove(it) }

    /** Los campos que solo rellena esa persona: si se elige a otra, no son suyos. */
    fun camposQueSoloRellena(persona: PersonaElegida<T>): Set<String> {
        val (suyos, deOtros) = botones.partition { it.loPulsa === persona }
        return suyos.flatMap { it.camposPedidos }.map { it.nombre }.toSet() - deOtros.flatMap { it.camposPedidos }.map { it.nombre }.toSet()
    }

    /** Con varios que pueden pulsar, el XML no dice perfil: sin esto el expediente no saldría en los pendientes de nadie. */
    fun perfilDe(estado: State): Profile? = estado.profile ?: turnoDe(estado)?.perfil

    fun turnoDe(estado: State): Quien<T>? = estados[estado]?.turno

    fun vaEnPapel(expediente: T) = admitePapel && expediente.presentadoEnPapel == true

    val sePresentoEnPapel = Condicion<T>("se presentó en papel", "presentadoEnPapel", setOf("presentadoEnPapel"), "presentadoEnPapel") { vaEnPapel(it) }

    /** En papel nadie firma por el interesado: lo suyo se adjunta escaneado. */
    fun loFirmaAMano(documento: Documento<T>, expediente: T) = vaEnPapel(expediente) && documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA && documento.seFirmaEnPantalla()

    /** La solicitud en papel: su escaneado se adjunta antes de teclear los datos. Los demás, en la pantalla en la que se firman. */
    fun seAdjuntaAntesDeEmitirlo(documento: Documento<T>) = camposPedidos.any { it.nombre == documento.campos.firmado }

    fun estadosQueLoEmiten(documento: Documento<T>): List<EstadoDelGuion<T>> = estados.values.filter { it.botonesQueLoEmiten(documento).isNotEmpty() }

    /** El motivo de la devolución y la decisión que lo pidió dejan de valer en cuanto quien lo tenía que atender pasa el turno. Si no hay motivo es que no se le ha devuelto nada, y lo decidido sigue valiendo. */
    fun borraElMotivoDeLaDevolucion(quien: Quien<T>, expediente: T) {
        val yaNoValen = devolucionesA(quien).filter { it.motivo(expediente) != null }.flatMap { it.camposQueSeVacian }.toSet()
        yaNoValen.forEach { expediente.vacia(it) }
    }

    fun motivosDeDevolucion(quien: Quien<T>?): Set<String> = devolucionesA(quien).map { it.campoDelMotivo }.toSet()

    fun devolucionesA(quien: Quien<T>?): List<Devolucion<T>> = botones.flatMap { boton ->
        val devuelve = boton.destino.destinosPosibles().filterIsInstance<Destino.DevuelveA<T>>()
        devuelve.filter { turnoDe(it.estado) === quien }.map { Devolucion(it.motivo, boton.decisiones) }
    }
}

/** Un `devuelveA` y lo que deja de valer cuando se atiende: el motivo y la decisión que lo pidió. */
internal class Devolucion<T : ExpedienteResoluble>(val motivo: KFunction1<T, String?>, decisiones: List<String>) {
    val campoDelMotivo = motivo.nombreDelCampo()
    val camposQueSeVacian = decisiones + campoDelMotivo
}

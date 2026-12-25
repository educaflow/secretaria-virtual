package com.educaflow.tramites.marco

import com.axelor.auth.db.User
import com.axelor.db.mapper.Mapper
import com.axelor.i18n.I18n
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.engine.BeanValidationRules
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.Convert
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.HistorialEstado
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.TipoExpedienteStates
import com.educaflow.subsystem.tramitador.tramitacion.util.ExpedienteUtil
import com.educaflow.tramites.shared.callback.ReferenciaEstadoExpediente
import java.time.LocalDate
import kotlin.reflect.KFunction
import kotlin.reflect.KFunction1

/**
 * El guion de un tipo de expediente: qué documentos tiene, a quién le toca en cada estado y qué hace cada botón.
 *
 * Se hereda de [GuionConSolicitud], que añade a esta las dos fases que son iguales en todos los trámites.
 *
 * Es un **dato**: al crearse no ejecuta nada del trámite, así que se puede leer entero. De él salen, sin que haya que
 * escribirlos, las clases de fase, los validadores, las pantallas, el diagrama y el recorrido en frases, y sobre él se
 * comprueba que no falta nada. El skill developer-create-expediente dice cómo se escribe.
 */
sealed class Guion<T : ExpedienteResoluble>(internal val modelo: Class<T>, internal val states: TipoExpedienteStates, internal val enPapel: Boolean, internal val enRepresentacion: Boolean) {

    private val escritos = LinkedHashMap<State, Estado<T>>()
    private val anyadidos = mutableListOf<Pair<State, Estado<T>.() -> Unit>>()
    internal val documentos = mutableListOf<Documento<T>>()
    internal val personas = mutableListOf<PersonaElegida<T>>()
    internal val sueltos = LinkedHashMap<Destino<T>, String>()
    internal val paneles = mutableListOf<String>()
    private var alCrear: (T) -> Unit = {}

    /** Si el trámite ha escrito su `alCrear`. */
    internal val calculaAlCrear get() = alCrear.javaClass.name.esDeUnTramite()

    /** Dónde empieza un expediente recién creado. */
    internal abstract fun primero(expediente: T): State

    /** Lo mismo, sin expediente: todos los estados en los que puede empezar. */
    internal abstract fun primeros(): List<State>

    /** Aquellos en los que quien presenta la solicitud todavía la está preparando, o corrigiendo. */
    internal open val sinPresentar: Set<State> = emptySet()

    /** Por qué se acepta que una solicitud devuelta que nadie corrige se quede abierta. */
    internal var nadieMasPuedeCorregirla: String? = null

    /** Lo que se ha escrito donde no se puede: lo dice el repaso. */
    internal val malPuestos = mutableListOf<String>()

    /** Todos los estados: los escritos y los que ponen las firmas. Perezoso porque los documentos se escriben antes que los estados. */
    internal val estados: Map<State, Estado<T>> by lazy {
        val (enEscritos, enOtros) = anyadidos.partition { (estado, _) -> estado in escritos }
        enEscritos.forEach { (estado, botones) -> escritos.getValue(estado).conMas(botones) }
        val deMas = enOtros.map { (estado, botones) -> Estado(this, estado, null, Textos()).conMas(botones) }
        documentos.forEach { it.alCompletarse }
        val deFirma = EstadosDeFirma(this, escritos.values + deMas).todos()
        escritos.keys.filter { it in deFirma }.forEach { malPuestos += "${it.phase.code}/${it.code} lo pone el marco, porque ahí se espera una firma: para añadirle botones es en(…) sin turno" }
        deMas.forEach { deFirma[it.state].recibe(it) }
        escritos + deFirma
    }

    private fun Estado<T>.conMas(masBotones: Estado<T>.() -> Unit) = apply {
        siempreQue = if (state in sinPresentar) yaSeRegistro else siempre
        masBotones()
    }

    /** Una tarea que ya está en la bandeja de otro no se le puede quitar: si el expediente se fuera a otro sitio, al firmarla fallaría. */
    private fun Estado<T>?.recibe(deMas: Estado<T>) = when {
        this == null -> malPuestos += "En ${deMas.nombre} hay un en(…) sin turno, que es para los estados que pone el marco: falta decir a quién le toca"
        turno == null -> malPuestos += "${deMas.nombre} espera a que alguien firme en su bandeja, y esa firma no se puede retirar: ahí no puede haber más botones"
        deMas.sinDecirDeQuien().isNotEmpty() -> malPuestos += "En ${deMas.nombre} hay que decir quién pulsa ${deMas.sinDecirDeQuien().joinToString()}: quien = …"
        else -> botones += deMas.botones
    }

    private fun Estado<T>.sinDecirDeQuien() = botones.filter { it.quien == null }.map { it.evento }

    /** Cuando se devuelve para subsanar ya hay un asiento de entrada que apunta al expediente. */
    internal val yaSeRegistro = Condicion<T>("ya se había presentado", null) { it.pdfJustificanteRegistroEntrada != null }

    /****************************************************************************/
    /**************************** Lo que se escribe *****************************/
    /****************************************************************************/

    /** Lo presenta el interesado: se registra de entrada y recibe el resguardo. Se dibuja con la [plantilla] o es el [fichero] que ha subido. */
    protected fun documentoDeEntrada(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String? = null, fichero: KFunction1<T, MetaFile?>? = null, circuito: Documento<T>.() -> Unit) = documento(Clase.ENTRADA, campo, comoSeLlama, plantilla, fichero, circuito)

    /** Lo emite el centro: se registra de salida y se le notifica al interesado. */
    protected fun documentoDeSalida(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String? = null, fichero: KFunction1<T, MetaFile?>? = null, circuito: Documento<T>.() -> Unit) = documento(Clase.SALIDA, campo, comoSeLlama, plantilla, fichero, circuito)

    /** Llega ya firmado de otro organismo y se le enseña al interesado. [campo] es el fichero que sube quien lo recibe. No se registra: si hay que registrarlo, se hace fuera. */
    protected fun documentoRecibido(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, circuito: Documento<T>.() -> Unit) = documento(Clase.RECIBIDO, campo, comoSeLlama, null, null) {
        noLoFirmaNadie("llega ya firmado")
        circuito()
    }

    /** Se queda en el expediente: un informe, una propuesta. Ni se registra ni se notifica, y no puede cerrar el expediente. */
    protected fun documentoInterno(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String, circuito: Documento<T>.() -> Unit) = documento(Clase.INTERNO, campo, comoSeLlama, plantilla, null, circuito)

    private fun documento(clase: Clase, campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String?, fichero: KFunction1<T, MetaFile?>?, circuito: Documento<T>.() -> Unit): Documento<T> {
        val documento = Documento(this, clase, campo, comoSeLlama, plantilla)
        documento.fichero = fichero
        documento.circuito()
        documentos += documento
        return documento
    }

    /** Alguien que se elige en un botón con `elige(…)` y luego interviene: el tutor que informa. [enFrase] con artículo: «el tutor». */
    protected fun persona(campo: KFunction1<T, User?>, enFrase: String, tipo: TipoUsuarioCodigo? = null, cargo: CargoCodigo? = null) = PersonaElegida(campo, enFrase, tipo, cargo).also { personas += it }

    /** Los paneles del views.xml de la raíz que se ven en todas las pantallas. Se pueden rellenar solo donde un botón pide sus campos. */
    protected fun datos(vararg paneles: String) {
        this.paneles += paneles
    }

    /** Al darlo de alta: valores iniciales del servidor, o `rechaza(…)` si no se puede tramitar. */
    protected fun alCrear(calculo: (T) -> Unit) {
        alCrear = calculo
    }

    protected fun rechaza(mensaje: String): Nothing = throw BusinessException(I18n.get(mensaje))

    /**
     * Un estado en el que alguien tiene que hacer algo. Los que esperan una firma no se escriben: los pone el documento.
     *
     * [ayuda] lo lee quien tiene el [turno] y [mientras], los demás. [aLaVista] es el documento que se ve entero; el resto se puede descargar.
     * [nadieMasPuede]: por qué se acepta que el expediente se quede ahí para siempre si quien tiene el turno no hace nada.
     */
    protected fun en(estado: State, turno: Quien<T>, ayuda: String? = null, mientras: String? = null, aLaVista: Documento<T>? = null, nadieMasPuede: String? = null, botones: Estado<T>.() -> Unit) = escribe(Estado(this, estado, turno, Textos(ayuda, mientras, aLaVista, emptyList()), nadieMasPuede), botones)

    /** Botones de más en un estado que pone el marco: la entrada, la verificación o el que espera a que alguien firme en pantalla. En la entrada solo salen si la solicitud ya se había presentado y se ha devuelto: antes está «Borrar el expediente». */
    protected fun en(estado: State, botones: Estado<T>.() -> Unit) {
        anyadidos += estado to botones
    }

    internal fun escribe(estado: Estado<T>, botones: Estado<T>.() -> Unit) {
        if (estado.state in escritos) {
            malPuestos += "${estado.nombre} está escrito dos veces: el segundo borraría al primero. Para añadirle botones es en(…) sin turno"
        }
        escritos[estado.state] = estado.apply(botones)
    }

    /** Optativo: lo que se lee en un estado final. [muestra] son campos que ha de ver el interesado, como el motivo del rechazo. */
    protected fun final(estado: State, texto: String, aLaVista: Documento<T>? = null, vararg muestra: KFunction1<T, *>) {
        escritos[estado] = Estado(this, estado, null, Textos(null, texto, aLaVista, muestra.toList<KFunction<*>>()))
    }

    /****************************************************************************/
    /************************* Lo que llaman las fases **************************/
    /****************************************************************************/

    @Throws(BusinessException::class)
    fun alta(contexto: InitialEventContext<T>) {
        Tramites.exigeQueEsteBien(this)
        val expediente = contexto.expediente
        exigeQueSePuedaEmpezarAsi(expediente)
        ponLosValoresIniciales(expediente)
        val estado = primero(expediente)
        contexto.updateState(estado)
        expediente.perfilEstado = perfilDe(estado)
    }

    internal fun ponLosValoresIniciales(expediente: T) = alCrear(expediente)

    private fun exigeQueSePuedaEmpezarAsi(expediente: T) {
        if (enPapel == false && expediente.presentadoEnPapel == true) {
            rechaza("Este trámite solo se puede presentar por la web, no en papel")
        }
        if (enRepresentacion == false && expediente.presentadoEnRepresentacion == true) {
            rechaza("Este trámite no se puede presentar en representación de otra persona")
        }
    }

    @Throws(BusinessException::class)
    fun atiende(fase: String, evento: String, expediente: T, original: T, eventContext: EventContext) {
        val boton = estado(fase, checkNotNull(original.codeState)).boton(evento)
        try {
            exigeQuePueda(boton, expediente, original)
            boton.loQueFirmaEnPantalla?.let { elQueLoEmitio(it, expediente).exigeQueSigaValiendo(expediente) }
            Actuacion(this, expediente, original, eventContext, boton.quien).haz(boton)
        } finally {
            expediente.claveCertificado = null
        }
    }

    /** Lo que se exige al pulsar y lo que se mira para enseñar el botón es lo mismo. */
    @Throws(BusinessException::class)
    internal fun exigeQuePueda(boton: Boton<T>, expediente: T, original: T) {
        boton.exigeQueSePueda(expediente, original)
        boton.loQueFirmaEnPantalla?.let { exigeSerQuienLoEmitio(it, expediente) }
    }

    /** El repaso no deja que haya dos en el mismo estado. */
    private fun elQueLoEmitio(documento: Documento<T>, expediente: T) = estados.getValue(dondeSeEmitio(documento, expediente)).losQueEmiten(documento).first()

    /** Lo llama el subsistema de firmas a través de la clase de la fase que espera la firma. */
    fun recibeLaFirma(tareaFirma: TareaFirma, callBackData: Any) = AvisoDeFirma(this, tareaFirma, callBackData as ReferenciaEstadoExpediente).llega()

    fun reglas(fase: String, estado: String, evento: String) = BeanValidationRules(estado(fase, estado).boton(evento).reglas())

    private fun estado(fase: String, estado: String) = estados.getValue(states.getState(fase, estado).orElseThrow())

    /****************************************************************************/
    /************************* Lo que pregunta el marco *************************/
    /****************************************************************************/

    internal val botones: List<Boton<T>> get() = estados.values.flatMap { it.botones }

    internal val preguntas: List<Pregunta<T>> get() = botones.flatMap { it.preguntas }

    /** Los que ponen las firmas: a ellos solo se llega emitiendo el documento. */
    internal val esperas: Set<State> get() = documentos.flatMap { it.firmas }.mapNotNull { it.espera }.toSet()

    internal fun usa(destino: Destino<T>): Destino<T> = destino.also { sueltos.remove(it) }

    /** Los campos que solo rellena esa persona: si se elige a otra, no son suyos. */
    internal fun loQueEscribe(persona: PersonaElegida<T>): Set<String> {
        val (suyos, deOtros) = botones.partition { it.quien === persona }
        return suyos.flatMap { it.preguntas }.map { it.nombre }.toSet() - deOtros.flatMap { it.preguntas }.map { it.nombre }.toSet()
    }

    /** Un borrador que esa persona ha dejado a medias. */
    internal fun loHaEmitidoSinFirmar(persona: PersonaElegida<T>, documento: Documento<T>, expediente: T): Boolean = documento.esperaFirma(expediente) && quienesLoEmiten(estados.values, documento) == listOf(persona)

    /** Con varios que pueden pulsar, el XML no dice perfil: sin esto el expediente no saldría en los pendientes de nadie. */
    internal fun perfilDe(estado: State): Profile? = estado.profile ?: turnoDe(estado)?.perfil

    internal fun turnoDe(estado: State): Quien<T>? = estados[estado]?.turno

    internal fun esEnPapel(expediente: T) = enPapel && expediente.presentadoEnPapel == true

    internal val sePresentoEnPapel = Condicion<T>("se presentó en papel", "presentadoEnPapel", setOf("presentadoEnPapel"), "presentadoEnPapel") { esEnPapel(it) }

    /** En papel nadie firma por el interesado: lo suyo se adjunta escaneado. */
    internal fun loFirmaAMano(documento: Documento<T>, expediente: T) = esEnPapel(expediente) && documento.clase == Clase.ENTRADA && documento.seFirmaEnPantalla()

    /** La solicitud en papel: su escaneado se adjunta antes de teclear los datos. Los demás, en la pantalla en la que se firman. */
    internal fun seAdjuntaAntesDeEmitirlo(documento: Documento<T>) = preguntas.any { it.nombre == documento.campos.firmado }

    internal fun emisores(documento: Documento<T>): List<Estado<T>> = estados.values.filter { it.losQueEmiten(documento).isNotEmpty() }

    internal fun origenDe(documento: Documento<T>, expediente: T): State = documento.alRechazar ?: dondeSeEmitio(documento, expediente)

    private fun dondeSeEmitio(documento: Documento<T>, expediente: T): State {
        val posibles = emisores(documento).map { it.state }
        return posibles.singleOrNull() ?: elUltimoDe(posibles, expediente)
    }

    private fun elUltimoDe(posibles: List<State>, expediente: T): State {
        val porCodigos = posibles.associateBy { it.phase.code to it.code }
        return expediente.historialEstados.reversed().firstNotNullOf { porCodigos[it.codePhase to it.codeState] }
    }

    /** El motivo de la devolución y la decisión que lo pidió dejan de valer en cuanto quien lo tenía que atender pasa el turno. Si no hay motivo es que no se le ha devuelto nada, y lo decidido sigue valiendo. */
    internal fun olvidaLoDevueltoA(quien: Quien<T>, expediente: T) {
        val yaNoValen = devolucionesA(quien).filter { it.porque(expediente) != null }.flatMap { it.loQueSeOlvida }.toSet()
        yaNoValen.forEach { expediente.vacia(it) }
    }

    internal fun motivosDeDevolucion(quien: Quien<T>?): Set<String> = devolucionesA(quien).map { it.motivo }.toSet()

    internal fun devolucionesA(quien: Quien<T>?): List<Devolucion<T>> = botones.flatMap { boton ->
        val devuelve = boton.destino.hojas().filterIsInstance<Destino.Devuelve<T>>()
        devuelve.filter { turnoDe(it.estado) === quien }.map { Devolucion(it.porque, boton.decisiones) }
    }

    /** Entre varios jefes de estudios, el que pulsó el botón que emite el documento: lo que se firma lo ha escrito él. Quien crea el expediente es siempre el mismo y ya lo comprueba su [Quien]. */
    private fun exigeSerQuienLoEmitio(documento: Documento<T>, expediente: T) {
        val loEmiten = emisores(documento).flatMap { it.losQueEmiten(documento) }
        if (loEmiten.any { it.quien !== Quien.SOLICITANTE } && quienPulso(loEmiten, expediente)?.id != SecurityUtil.getUser().id) {
            rechaza("Lo tiene que firmar quien lo ha escrito. Si ahora le toca a usted, vuelva atrás y hágalo de nuevo")
        }
    }

    /** El último que ha traído el expediente a donde está con uno de esos botones. */
    private fun quienPulso(botones: List<Boton<T>>, expediente: T): User? {
        val eventos = botones.map { it.evento }
        return historial(expediente).lastOrNull { it.codeState == expediente.codeState && it.codeEvent in eventos }?.createdBy
    }

    private fun historial(expediente: T) = expediente.historialEstados.orEmpty()

    /** Hoy, o el día en que lo presentó por primera vez si se le ha devuelto para corregirlo: si no, con el plazo vencido no lo podría corregir nunca. */
    internal fun fechaDePresentacion(expediente: T): LocalDate {
        val estado = expediente.codeState?.let { states.getState(expediente.codePhase, it).orElse(null) }
        val seLeHaDevuelto = estado != null && motivosDeDevolucion(turnoDe(estado)).any { Mapper.of(modelo).get(expediente, it) != null }
        return (if (seLeHaDevuelto) primeraVezQueSalioDe(dondeSePrepara(estado!!), expediente) else null) ?: LocalDate.now(Convert.defaultZoneId)
    }

    /** El estado en el que se rellena y el que espera su firma: hasta que no sale de los dos no está presentado. */
    private fun dondeSePrepara(estado: State): Set<State> {
        if (estado in sinPresentar) {
            return sinPresentar
        }
        val origenes = estados[estado]?.documentoQueSeFirma()?.let { emisores(it).map(Estado<T>::state) } ?: listOf(estado)
        val seEmitenAhi = documentos.filter { documento -> emisores(documento).any { it.state in origenes } }
        return (origenes + seEmitenAhi.flatMap { it.firmas }.filterIsInstance<Firma.DeQuienLoEmite<T>>().mapNotNull { it.espera }).toSet()
    }

    private fun primeraVezQueSalioDe(donde: Set<State>, expediente: T): LocalDate? {
        val desdeQueEntro = historial(expediente).asSequence().dropWhile { it.esDe(donde) == false }
        return desdeQueEntro.dropWhile { it.esDe(donde) }.firstOrNull()?.fecha?.toLocalDate()
    }

    private fun HistorialEstado.esDe(estados: Set<State>) = estados.any { it.phase.code == codePhase && it.code == codeState }

    /** La clase que recibe la firma es la de la fase que la espera: su nombre queda guardado en la tarea de firma. */
    internal fun avisoDeFirmaDe(espera: State): Class<out TareaFirmaNotifier> = Class.forName("${states.javaClass.packageName}.${espera.phase.code.lowercase()}.PhaseEventManagerImpl").asSubclass(TareaFirmaNotifier::class.java)

    internal companion object {
        /** El guion está en el mismo paquete que el `States` de su versión. */
        @Suppress("UNCHECKED_CAST")
        fun <T : ExpedienteResoluble> de(expediente: T): Guion<T> {
            val paquete = ExpedienteUtil.getTipoExpedienteStates(expediente.tipoExpediente).javaClass.packageName
            return Class.forName("$paquete.Tramite").kotlin.objectInstance as Guion<T>
        }
    }
}

/** Un `devuelve` y lo que deja de valer cuando se atiende: el motivo y la decisión que lo pidió. */
internal class Devolucion<T : ExpedienteResoluble>(val porque: KFunction1<T, String?>, decisiones: List<String>) {
    val motivo = porque.nombreDelCampo()
    val loQueSeOlvida = decisiones + motivo
}

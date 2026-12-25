package com.educaflow.tramites.marco

import com.axelor.db.mapper.Mapper
import com.axelor.i18n.I18n
import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.engine.ValidatorEngine
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import kotlin.reflect.KFunction

/** Lo que pasa en un estado: a quién le toca y qué botones tiene. */
@Lenguaje
class Estado<T : ExpedienteResoluble> internal constructor(private val guion: Guion<T>, internal val state: State, internal val turno: Quien<T>?, internal val textos: Textos<T>, nadieMasPuede: String? = null) {

    internal val nadieMasPuede = nadieMasPuede ?: guion.nadieMasPuedeCorregirla.takeIf { state in guion.sinPresentar }

    internal val botones = mutableListOf<Boton<T>>()

    internal val nombre = "${state.phase.code}/${state.code}"

    /** Lo que se exige además a los botones que se escriban a partir de ahora. */
    internal var siempreQue: Condicion<T> = siempre

    /**
     * [evento] es el del XML. Lo pulsa quien tiene el turno, salvo que se diga otro [quien]. Con [confirma] se pregunta antes de hacerlo; con [soloSi] solo se ve y se admite si se cumple.
     *
     * [panel] es el título del recuadro con lo que pide, cuando el del botón no sirve («Siguiente»).
     */
    fun boton(evento: String, titulo: String, confirma: String? = null, quien: Quien<T>? = turno, soloSi: Condicion<T> = siempre, panel: String = titulo, accion: Accion<T>.() -> Destino<T>) {
        val hecho = Accion(guion, "el botón $evento de $nombre")
        botones += Boton(evento, quien, titulo, confirma, listOf(siempreQue, soloSi).todas(), hecho, guion.usa(hecho.accion()), panel = panel)
    }

    /** Para cuando la persona elegida que tiene el turno no puede hacerlo: [quien] elige a otra, que lo encuentra igual y recibe el aviso. */
    fun seLePuedeCambiar(quien: Quien<T> = Quien.UNIDAD_TRAMITADORA) {
        val persona = checkNotNull(turno as? PersonaElegida<T>) { "En $nombre no le toca a una persona elegida: no hay a quién cambiar" }
        val elMismo = state
        boton("REASIGNAR", "Cambiar a otra persona", quien = quien) {
            pide { elige(persona) }
            vaA(elMismo)
        }
    }

    internal fun boton(evento: String) = checkNotNull(botones.find { it.evento == evento }) { "El guion no dice qué hace $evento en $nombre" }

    internal fun documentoQueSeFirma(): Documento<T>? = botones.firstNotNullOfOrNull { (it.destino as? Destino.Firmado)?.documento }

    internal fun losQueEmiten(documento: Documento<T>) = botones.filter { boton -> boton.destino.hojas().any { it is Destino.Emite && it.documento === documento } }

    internal fun quienes(): List<Quien<T>> = (listOfNotNull(turno) + botones.mapNotNull { it.quien }).distinct()

    /** Los del sistema los dispara el servidor. */
    internal fun deAlguien() = botones.filter { it.quien != null }

    /** Si actúan personas con perfiles distintos, el XML no lleva `profile` y lo que puede hacer cada una lo dice su [Quien]. */
    internal fun perfilDelXml() = quienes().map { it.perfil }.distinct().singleOrNull()

    /** Los internos, y lo que el centro todavía no ha firmado: puede cambiar y el interesado no tiene por qué verlo. */
    internal fun soloLoVeElCentro(documento: Documento<T>) = documento.clase == Clase.INTERNO || (documento.clase != Clase.ENTRADA && documento === documentoQueSeFirma())
}

/** Lo que se lee en la pantalla de un estado, además de los botones. */
internal class Textos<T : ExpedienteResoluble>(val aQuienLeToca: String? = null, val aLosDemas: String? = null, val documentoALaVista: Documento<T>? = null, val muestra: List<KFunction<*>> = emptyList(), val aQuienLeTocaEnPapel: String? = aQuienLeToca)

/** Un evento del motor atendido en un estado. Los que no tienen [quien] los dispara el servidor al llegar una firma. */
internal class Boton<T : ExpedienteResoluble>(
    val evento: String,
    val quien: Quien<T>?,
    val titulo: String,
    val confirma: String?,
    val soloSi: Condicion<T>,
    accion: Accion<T>,
    val destino: Destino<T>,
    private val reglasDeFirma: List<FieldValidationRules> = emptyList(),
    val panel: String = titulo,
) {

    val linea = lineaDelTramite()

    val preguntas = accion.preguntas.toList()
    val decisiones = accion.decisiones.toList()
    val preparativos = accion.preparativos.toList()

    /** Tiene un `prepara` escrito en el Tramite.kt, aparte de los del marco. */
    val calculaAlgo = accion.preparativos.any { it.esDelTramite }

    /** El campo de la pantalla que dice si quien la mira lo puede pulsar: `puedeResolver`. */
    val puede = "puede${evento.enCamello()}"

    /** El título y la pregunta cuando lo pulsa en papel la oficina, si son otros. */
    var enPapel: Pair<String, String>? = null

    val loQueFirmaEnPantalla get() = (destino as? Destino.Firmado)?.takeIf { it.firma is Firma.DeQuienLoEmite }?.documento

    fun reglas(): List<FieldValidationRules> = preguntas.map { it.regla() } + reglasDeFirma

    fun exigeQueSePueda(expediente: T, original: T) {
        quien?.exigeSerlo(expediente, original)
        exigeElMomento(original)
    }

    private fun exigeElMomento(expediente: T) {
        if (soloSi.seCumple(expediente) == false) {
            throw BusinessException(I18n.get("Ahora no se puede hacer «%s» en este expediente").format(I18n.get(titulo)))
        }
    }

    /** Lo que se comprobó al pulsarlo se vuelve a comprobar: entre emitir un documento y firmarlo pueden pasar días, y un plazo no se puede saltar dejándolo a medias. */
    fun exigeQueSigaValiendo(expediente: T) {
        exigeElMomento(expediente)
        val fallos = ValidatorEngine().validate(expediente, reglas())
        if (fallos.isNotEmpty()) {
            throw BusinessException(fallos)
        }
    }

    /** Quien pulsó decidió una cosa y el PDF y el final tienen que ser de esa: un cálculo no la puede cambiar. */
    fun prepara(expediente: T) {
        val decidido = decididoEn(expediente)
        preparativos.filter { it.seHace.seCumple(expediente) }.forEach { it.calculo(expediente) }
        check(decididoEn(expediente) == decidido) { "Un prepara de $evento cambia lo que se ha decidido al pulsarlo: ${decidido.keys}" }
    }

    private fun decididoEn(expediente: T) = decisiones.associateWith { Mapper.of(expediente.javaClass).get(expediente, it) }

    fun personasQueElige() = preguntas.mapNotNull { it.persona }.distinct()

    /** El mismo campo se puede pedir en dos ramas: solo sobra si no se pide en ninguna. */
    fun vaciaLoQueNoSeHaPedido(expediente: T) {
        val sobran = preguntas.groupBy { it.nombre }.filterValues { veces -> veces.none { it.seHace.seCumple(expediente) } }.keys
        sobran.forEach { expediente.vacia(it) }
    }
}

internal fun ExpedienteResoluble.vacia(campo: String) {
    Mapper.of(javaClass).set(this, campo, null)
}

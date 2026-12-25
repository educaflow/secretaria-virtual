package com.educaflow.tramites.marco

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Escribe, a partir del guion ya compilado, lo que el motor busca por convención: las clases de cada fase, sus pantallas y el diagrama; y el recorrido contado en frases. Nada de ello decide nada. */
internal class Generador<T : ExpedienteResoluble>(private val guion: Guion<T>, private val carpeta: Path) {

    private val paquete = guion.javaClass.packageName
    private val entidad = guion.modelo.simpleName

    /** El código del tipo de expediente es el nombre de su entidad. */
    private val recorrido = Recorrido(guion)
    private val fuentes = Fuentes(guion, carpeta)
    private val caminos = Caminos(guion)
    private val ensayo by lazy { Ensayo(guion, caminos) }
    private val paneles = PanelesDeLaRaiz(carpeta.resolve("views.xml"))
    private val pantallas = Pantallas(guion, entidad, paneles)
    private val repasoDePaneles = RepasoDePaneles(guion, paneles)
    private val repasoDeAvisos = RepasoDeAvisos(guion, paneles)

    /** El código del trámite no se ejecuta hasta que lo demás está bien: con un guion a medias fallaría por eso. */
    fun fallos(): List<String> = (Repaso(guion).fallos() + caminos.fallos() + fuentes.fallos() + repasoDePaneles.fallos() + repasoDeAvisos.fallos()).ifEmpty { ensayo.fallos() }

    fun ficheros(): Map<Path, String> = deLaVersion() + guion.states.phases.flatMap(::deLaFase)

    private fun deLaVersion(): Map<Path, String> {
        val enFrases = EnFrases(guion, recorrido, fuentes.quienTramita(), caminos.dudas() + repasoDeAvisos.dudas()).todo()
        return mapOf(
            carpeta.resolve("InitialEventManagerImpl.java") to altaDelTipo(),
            carpeta.resolve("estados.puml") to "' $AVISO\n${recorrido.diagrama()}",
            carpeta.resolve("recorrido.txt") to "$AVISO Es para compararlo con la descripción del trámite.\n\n$enFrases\n",
        )
    }

    /** Con el código fuente delante se mira además que lo generado esté al día. */
    fun desfasados(): List<String> = fallos().ifEmpty {
        val viejos = ficheros().filterNot { (fichero, texto) -> fichero.exists() && fichero.readText() == texto }.keys
        viejos.map { "${carpeta.relativize(it)} no es lo que dice Tramite.kt. Si no ha tocado Tramite.kt, lo ha cambiado el marco: revise el diff. Si lo ha tocado, ejecute $ORDEN" }
    }

    fun escribe() = ficheros().forEach { (fichero, texto) ->
        Files.createDirectories(fichero.parent)
        fichero.writeText(texto)
    }

    private fun deLaFase(fase: Phase): List<Pair<Path, String>> {
        val carpetaDeLaFase = carpeta.resolve(fase.code.lowercase())
        return listOf(
            carpetaDeLaFase.resolve("PhaseEventManagerImpl.java") to eventos(fase),
            carpetaDeLaFase.resolve("StateEventValidatorImpl.kt") to validador(fase),
            carpetaDeLaFase.resolve("views.xml") to pantallas.deLaFase(fase),
        )
    }

    private fun altaDelTipo() = """
        |package $paquete;
        |
        |import com.educaflow.base.infrastructure.validation.messages.BusinessException;
        |import com.educaflow.subsystem.expedientes.db.$entidad;
        |import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
        |import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;
        |
        |/** $AVISO */
        |public class InitialEventManagerImpl implements InitialEventManager<$entidad> {
        |
        |    @Override
        |    public void triggerInitialEvent(InitialEventContext<$entidad> initialEventContext) throws BusinessException {
        |        Tramite.INSTANCE.alta(initialEventContext);
        |    }
        |
        |}
        |""".trimMargin()

    private fun eventos(fase: Phase): String {
        val esperaFirmas = guion.documentos.flatMap { it.firmas }.any { it is Firma.EnBandeja && it.espera?.phase === fase }
        val botones = estadosDe(fase).flatMap { estado -> estado.botones.map { it.evento } }.distinct()
        val imports = listOfNotNull(
            "com.educaflow.base.infrastructure.validation.messages.BusinessException".takeIf { botones.isNotEmpty() },
            "com.educaflow.subsystem.expedientes.db.$entidad",
            "com.educaflow.subsystem.firmas.db.TareaFirma".takeIf { esperaFirmas },
            "com.educaflow.subsystem.firmas.service.TareaFirmaNotifier".takeIf { esperaFirmas },
            "$MOTOR.eventmanager.EventContext",
            "$MOTOR.eventmanager.OnEnterState",
            "$MOTOR.eventmanager.PhaseEventManager",
            "$MOTOR.eventmanager.WhenEvent".takeIf { botones.isNotEmpty() },
            "$paquete.Tramite".takeIf { botones.isNotEmpty() },
        )
        val metodos = listOf(CONSTRUCTOR.format(entidad)) + botones.map { trigger(fase, it) } + listOfNotNull(RECIBE_LA_FIRMA.takeIf { esperaFirmas }) + fase.states.map(::alEntrar)
        return """
            |package $paquete.${fase.code.lowercase()};
            |
            |${imports.joinToString("\n|") { "import $it;" }}
            |
            |/** $AVISO */
            |public class PhaseEventManagerImpl extends PhaseEventManager<$entidad>${if (esperaFirmas) " implements TareaFirmaNotifier" else ""} {
            |
            |""".trimMargin() + metodos.joinToString("\n") + "\n}\n"
    }

    private fun trigger(fase: Phase, evento: String) = """
        |    @WhenEvent
        |    public void trigger${evento.enCamello()}($entidad expediente, $entidad original, EventContext eventContext) throws BusinessException {
        |        Tramite.INSTANCE.atiende("${fase.code}", "$evento", expediente, original, eventContext);
        |    }
        |""".trimMargin()

    private fun alEntrar(estado: State) = """
        |    @OnEnterState
        |    public void onEnter${estado.code.enCamello()}($entidad expediente, EventContext eventContext) {
        |    }
        |""".trimMargin()

    private fun validador(fase: Phase): String {
        val metodos = estadosDe(fase).flatMap { estado -> estado.botones.filter { it.evento != "DELETE" }.map { reglas(fase, estado.state, it.evento) } }
        val imports = listOf("$MOTOR.validation.BeanValidationRulesForStateAndEvent", "$MOTOR.validation.StateEventValidator", "$paquete.Tramite as ${entidad}Tramite")
        val losQueUsa = if (metodos.isEmpty()) imports.filter { it.endsWith("StateEventValidator") } else imports
        val cuerpo = if (metodos.isEmpty()) "" else " {\n\n${metodos.joinToString("\n")}}"
        return """
            |package $paquete.${fase.code.lowercase()}
            |
            |${losQueUsa.joinToString("\n|") { "import $it" }}
            |
            |/** $AVISO */
            |class StateEventValidatorImpl : StateEventValidator$cuerpo
            |""".trimMargin()
    }

    private fun reglas(fase: Phase, estado: State, evento: String) = """
        |    @BeanValidationRulesForStateAndEvent
        |    fun getForState${estado.code.enCamello()}InEvent${evento.enCamello()}() = ${entidad}Tramite.reglas("${fase.code}", "${estado.code}", "$evento")
        |""".trimMargin()

    private fun estadosDe(fase: Phase) = fase.states.mapNotNull { guion.estados[it] }

    companion object {
        const val AVISO = "Generado a partir de Tramite.kt: MUST NOT editarse a mano."
        const val ORDEN = "./gradlew -q -I src/main/java/com/educaflow/tramites/marco/tramites.gradle generaTramites"
        private val log = LoggerFactory.getLogger(Generador::class.java)
        private const val CONSTRUCTOR = "    public PhaseEventManagerImpl() {\n        super(%s.class);\n    }\n"
        private const val RECIBE_LA_FIRMA = "    @Override\n    public void notify(TareaFirma tareaFirma, Object callBackData) {\n        Tramite.INSTANCE.recibeLaFirma(tareaFirma, callBackData);\n    }\n"
        private const val MOTOR = "com.educaflow.subsystem.tramitador.tramitacion"

        /** Escribe los ficheros de los trámites cuyo paquete contiene el argumento (todos, si no hay). Los que están mal no los toca. */
        @JvmStatic
        fun main(args: Array<String>) {
            val generadores = generadoresDe(args)
            val rotos = Tramites.rotos.filter { roto -> args.all { it in roto } }
            exigeQueHayaAlguno(generadores.size + rotos.size, args)
            exigeQueNoFalle(rotos + generadores.mapNotNull { it.escribeSiEstaBien() })
        }

        private fun generadoresDe(args: Array<String>): List<Generador<*>> {
            val guiones = Tramites.todos.filter { guion -> args.all { it in guion.javaClass.packageName } }
            return guiones.map { Generador(it, Tramites.carpetaDe(it)) }
        }

        private fun exigeQueHayaAlguno(cuantos: Int, args: Array<String>) = check(cuantos > 0) { "No hay ningún Tramite.kt en un paquete que contenga ${args.toList()}" }

        private fun exigeQueNoFalle(fallos: List<String>) = check(fallos.isEmpty()) { "No se generan:\n" + fallos.joinToString("\n") }
    }

    /** Lo que está mal, o null si se ha escrito todo. */
    private fun escribeSiEstaBien(): String? {
        val fallos = fallos()
        if (fallos.isEmpty()) {
            escribe()
        }
        val sinEnsayar = if (fallos.isEmpty()) ensayo.sinEnsayar() else emptyList()
        val avisos = sinEnsayar.map { "sin ensayar porque consulta la aplicación: $it" } + repasoDePaneles.avisos()
        avisos.forEach { log.warn("Aviso de {}, {}", paquete, it) }
        return "$paquete\n - ${fallos.joinToString("\n - ")}".takeIf { fallos.isNotEmpty() }
    }
}

/** De `PENDIENTE_FIRMA` a `PendienteFirma`, como lo busca el motor. */
internal fun String.enCamello() = split('_').joinToString("") { it.lowercase().replaceFirstChar(Char::uppercase) }

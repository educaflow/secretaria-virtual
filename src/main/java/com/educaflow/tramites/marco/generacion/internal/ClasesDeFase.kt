package com.educaflow.tramites.marco.generacion.internal

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.Phase
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.generacion.FicherosGenerados
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.enCamello

/** El texto de las clases que el motor busca por convención: la del alta y, de cada fase, la de los botones y la de los validadores. Todas llaman al `Tramite`. */
internal class ClasesDeFase<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val paquete = guion.paquete
    private val entidad = guion.modelo.simpleName

    fun altaDelTipo(): String = """
        |package $paquete;
        |
        |import com.educaflow.base.infrastructure.validation.messages.BusinessException;
        |import com.educaflow.subsystem.expedientes.db.$entidad;
        |import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext;
        |import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventManager;
        |
        |/** ${FicherosGenerados.CABECERA_DE_LO_GENERADO} */
        |public class InitialEventManagerImpl implements InitialEventManager<$entidad> {
        |
        |    @Override
        |    public void triggerInitialEvent(InitialEventContext<$entidad> initialEventContext) throws BusinessException {
        |        Tramite.INSTANCE.alta(initialEventContext);
        |    }
        |
        |}
        |""".trimMargin()

    fun eventos(fase: Phase): String {
        val esperaFirmas = guion.documentos.flatMap { it.firmas }.any { it is Firma.EnBandeja && it.estadoDeEspera?.phase === fase }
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
            |/** ${FicherosGenerados.CABECERA_DE_LO_GENERADO} */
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

    fun validador(fase: Phase): String {
        val metodos = estadosDe(fase).flatMap { estado -> estado.botones.filter { it.evento != "DELETE" }.map { reglas(fase, estado.state, it.evento) } }
        val imports = listOf("$MOTOR.validation.BeanValidationRulesForStateAndEvent", "$MOTOR.validation.StateEventValidator", "$paquete.Tramite as ${entidad}Tramite")
        val losQueUsa = if (metodos.isEmpty()) imports.filter { it.endsWith("StateEventValidator") } else imports
        val cuerpo = if (metodos.isEmpty()) "" else " {\n\n${metodos.joinToString("\n")}}"
        return """
            |package $paquete.${fase.code.lowercase()}
            |
            |${losQueUsa.joinToString("\n|") { "import $it" }}
            |
            |/** ${FicherosGenerados.CABECERA_DE_LO_GENERADO} */
            |class StateEventValidatorImpl : StateEventValidator$cuerpo
            |""".trimMargin()
    }

    private fun reglas(fase: Phase, estado: State, evento: String) = """
        |    @BeanValidationRulesForStateAndEvent
        |    fun getForState${estado.code.enCamello()}InEvent${evento.enCamello()}() = ${entidad}Tramite.reglas("${fase.code}", "${estado.code}", "$evento")
        |""".trimMargin()

    private fun estadosDe(fase: Phase) = fase.states.mapNotNull { guion.estados[it] }

    private companion object {
        const val CONSTRUCTOR = "    public PhaseEventManagerImpl() {\n        super(%s.class);\n    }\n"
        const val RECIBE_LA_FIRMA = "    @Override\n    public void notify(TareaFirma tareaFirma, Object callBackData) {\n        Tramite.INSTANCE.recibeLaFirma(tareaFirma, callBackData);\n    }\n"
        const val MOTOR = "com.educaflow.subsystem.tramitador.tramitacion"
    }
}

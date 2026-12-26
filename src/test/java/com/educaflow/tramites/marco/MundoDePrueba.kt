package com.educaflow.tramites.marco

import com.axelor.auth.db.AuditableModel
import com.axelor.auth.db.User
import com.axelor.db.mapper.Mapper
import com.axelor.db.modelservice.BusinessMessages
import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.i18n.I18n
import com.axelor.inject.Beans
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.metafile.MetaFileHelper
import com.educaflow.base.infrastructure.pdf.DocumentoPdf
import com.educaflow.base.infrastructure.validation.engine.ValidatorEngine
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.common.db.Cargo
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Centro
import com.educaflow.subsystem.common.db.CentroUsuario
import com.educaflow.subsystem.common.db.CentroUsuarioCargo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.HistorialEstado
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.expedientes.db.TipoExpediente
import com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil
import com.educaflow.subsystem.security.service.PerfilesUsuarioService
import com.educaflow.subsystem.tramitador.service.TramitadorService
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ExpedientesInventados
import com.educaflow.tramites.marco.ejecucion.EjecucionDelTramite
import com.educaflow.tramites.marco.ejecucion.internal.FirmasRegistroYAvisos
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Guion
import com.google.inject.AbstractModule
import com.google.inject.Guice
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockConstructionWithAnswer
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.withSettings
import org.mockito.invocation.InvocationOnMock
import java.time.LocalDateTime

/** Lo que tiene alguien que mira un expediente. */
internal data class Alguien(val creador: Boolean = false, val perfiles: Set<Profile> = emptySet(), val cargos: Set<CargoCodigo> = emptySet(), val elegido: Boolean = false, val loEmitio: Boolean = false, val delCentro: Boolean = true, val admin: Boolean = false) {

    infix fun y(otro: Alguien) = Alguien(creador || otro.creador, perfiles + otro.perfiles, cargos + otro.cargos, elegido || otro.elegido, loEmitio || otro.loEmitio, delCentro && otro.delCentro, admin || otro.admin)
}

/** Las comprobaciones del motor y el marco de verdad. De mentira, lo que está fuera: la base de datos, los PDF y la [FirmasRegistroYAvisos], que solo apunta qué documentos se completan. */
internal class MundoDePrueba : AutoCloseable {

    val completados = mutableListOf<Documento<*>>()
    private val centro = Centro().also { it.id = 1 }
    private val factoria = mock(ModelServiceFactory::class.java, sinApuntar { null })
    private var quienMira = Alguien()
    private val yo = User()
    private val pdf = mock(DocumentoPdf::class.java, sinApuntar { null })

    private val perfiles = mock(PerfilesUsuarioService::class.java, sinApuntar { quienMira.perfiles + listOfNotNull(Profile.CREADOR.takeIf { quienMira.creador }, Profile.COLABORADOR.takeIf { quienMira.elegido }, Profile.AUDITOR.takeIf { quienMira.cargos.isNotEmpty() }) })

    private val oficina = mock(FirmasRegistroYAvisos::class.java, sinApuntar { llamada ->
        when (llamada.method.name.substringBefore('-')) {
            "registra" -> null.also { completados += llamada.arguments[1] as Documento<*> }
            "quienTieneQueFirmar" -> User()
            "firmaConElCertificadoDelCentro" -> pdf
            "firmaEnElServidor", "copia" -> MetaFile()
            "fechaUltimaFirma" -> LocalDateTime.of(2025, 1, 1, 0, 0)
            "poneAFirmar", "avisa", "avisaDelTurno", "explicaLaDevolucion", "daElAcceso", "quitaElAcceso" -> null
            "toString", "hashCode", "equals" -> null
            else -> error("MundoDePrueba no sabe qué contesta FirmasRegistroYAvisos.${llamada.method.name}: hay que añadirlo al when de la propiedad oficina")
        }
    })

    private val injector = Guice.createInjector(object : AbstractModule() {
        override fun configure() {
            bind(ModelServiceFactory::class.java).toInstance(factoria)
            bind(PerfilesUsuarioService::class.java).toInstance(perfiles)
            bind(FirmasRegistroYAvisos::class.java).toInstance(oficina)
        }
    })

    private val deMentira = listOf(
        mockStatic(Beans::class.java, sinApuntar { injector.getInstance(it.arguments[0] as Class<*>) }),
        mockStatic(I18n::class.java, sinApuntar { it.arguments[0] }),
        mockStatic(SecurityUtil::class.java, sinApuntar { if (it.method.name == "getUser") yo else quienMira.admin }),
        mockStatic(MetaFileHelper::class.java, sinApuntar { if (it.method.name == "createMetaFile") MetaFile() else pdf }),
        mockStatic(ExpedienteDocumentoPdfUtil::class.java, sinApuntar { pdf }),
        mockConstructionWithAnswer(ValidatorEngine::class.java, { BusinessMessages() }),
    )

    /** Mockito se guarda todas las llamadas, y aquí son millones. */
    private fun sinApuntar(respuesta: (InvocationOnMock) -> Any?) = withSettings().stubOnly().defaultAnswer { respuesta(it) }

    override fun close() = deMentira.asReversed().forEach { it.close() }

    fun mira(alguien: Alguien) {
        quienMira = alguien
        yo.id = YO
        yo.centroUsuarios = if (alguien.delCentro) mutableListOf(CentroUsuario().also { enElCentro ->
            enElCentro.centro = centro
            enElCentro.centroUsuarioCargo = alguien.cargos.map { cargo -> CentroUsuarioCargo().also { it.cargo = Cargo().also { c -> c.code = cargo } } }
        }) else mutableListOf()
    }

    /** Un expediente relleno, en [estado], que lo ha creado, emitido y elegido quien mira o cualquier otro. */
    fun <T : ExpedienteResoluble> expediente(guion: Guion<T>, estado: State, valores: Map<String, Any?>, registrado: Boolean): T = ExpedientesInventados(guion).relleno().also { expediente ->
        expediente.tipoExpediente = TipoExpediente().also {
            it.code = guion.modelo.simpleName
            it.basePackageName = guion.states.javaClass.packageName
        }
        expediente.centro = centro
        expediente.presentadoEnPapel = false
        expediente.presentadoEnRepresentacion = false
        expediente.uidEstado = "uid"
        expediente.usuarioRegistrador = usuario(quienMira.creador)
        guion.personas.forEach { Mapper.of(guion.modelo).set(expediente, it.nombreCampo, usuario(quienMira.elegido)) }
        if (registrado == false) {
            expediente.pdfJustificanteRegistroEntrada = null
        }
        valores.forEach { (campo, valor) -> Mapper.of(guion.modelo).set(expediente, campo, valor) }
        expediente.historialEstados = mutableListOf()
        pon(expediente, estado, "ALTA")
    }

    fun pon(expediente: ExpedienteResoluble, estado: State, evento: String) {
        expediente.codePhase = estado.phase.code
        expediente.codeState = estado.code
        expediente.perfilEstado = estado.profile
        apunta(expediente, evento)
    }

    fun apunta(expediente: ExpedienteResoluble, evento: String) {
        expediente.historialEstados.add(HistorialEstado().also {
            it.codePhase = expediente.codePhase
            it.codeState = expediente.codeState
            it.codeEvent = evento
            it.fecha = LocalDateTime.of(2025, 1, 1, 0, 0)
            AuditableModel::class.java.getDeclaredField("createdBy").also { campo -> campo.isAccessible = true }.set(it, usuario(quienMira.loEmitio))
        })
    }

    private fun usuario(soyYo: Boolean) = User().also { it.id = if (soyYo) YO else YO + 1 }

    /** Lo mismo que hace el motor al llegar la petición, menos validar los datos y guardar. */
    fun <T : ExpedienteResoluble> pulsa(guion: Guion<T>, evento: String, expediente: T): Boolean {
        val estado = checkNotNull(expediente.codeState)
        val contexto = EventContext(expediente, null, expediente.uidEstado, factoria)
        if (injector.getInstance(TramitadorService::class.java).validateTriggerEvent(expediente, evento, emptyMap(), contexto).isPresent) {
            return false
        }
        return try {
            EjecucionDelTramite(guion).atiende(expediente.codePhase, evento, expediente, copia(expediente), contexto)
            true
        } catch (ex: BusinessException) {
            false
        }.also { if (expediente.codeState != estado) apunta(expediente, evento) }
    }

    fun <T : ExpedienteResoluble> copia(expediente: T): T = expediente.javaClass.getDeclaredConstructor().newInstance().also { copia ->
        val mapper = Mapper.of(expediente.javaClass)
        mapper.properties.filter { mapper.getSetter(it.name) != null && it.isCollection == false }.forEach { mapper.set(copia, it.name, it.get(expediente)) }
        copia.historialEstados = expediente.historialEstados.toMutableList()
    }

    companion object {
        private const val YO = 1L

        /** Tiene todo: con él solo falla lo que no puede hacer nadie. */
        val QUIEN_TODO_LO_PUEDE = Alguien(creador = true, perfiles = Profile.entries.toSet(), cargos = CargoCodigo.entries.toSet(), elegido = true, loEmitio = true)
    }
}

/** Todas las combinaciones de un valor de cada campo. */
internal fun combina(valores: Map<String, Collection<Any?>>): List<Map<String, Any?>> = valores.entries.fold(listOf(emptyMap())) { hasta, (campo, posibles) -> hasta.flatMap { una -> posibles.map { una + (campo to it) } } }

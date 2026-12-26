package com.educaflow.tramites.marco

import com.axelor.auth.db.AuditableModel
import com.axelor.auth.db.User
import com.axelor.auth.service.UserService
import com.axelor.db.JPA
import com.axelor.db.JpaRepository
import com.axelor.db.Model
import com.axelor.db.Query
import com.axelor.db.mapper.Mapper
import com.axelor.db.modelservice.ModelService
import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.i18n.I18n
import com.axelor.inject.Beans
import com.axelor.meta.MetaFiles
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.metafile.MetaFileHelper
import com.educaflow.base.infrastructure.numeradores.db.repo.NumeradorRepository
import com.educaflow.base.infrastructure.pdf.CampoFirma
import com.educaflow.base.infrastructure.pdf.DocumentoPdf
import com.educaflow.base.infrastructure.pdf.DocumentoPdfUtil
import com.educaflow.base.infrastructure.pdf.ResultadoFirma
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.MetaFileUtil
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.common.db.Cargo
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Centro
import com.educaflow.subsystem.common.db.CentroUsuario
import com.educaflow.subsystem.common.db.CentroUsuarioCargo
import com.educaflow.subsystem.common.db.CentroUsuarioTipoUsuario
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.common.db.TipoUsuario
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.criptografia.db.CertificadoDigital
import com.educaflow.subsystem.criptografia.service.CertificadoDigitalService
import com.educaflow.subsystem.criptografia.service.FirmaEnServidorService
import com.educaflow.subsystem.criptografia.service.SituacionFirma
import com.educaflow.subsystem.expedientes.db.Profile
import com.educaflow.subsystem.expedientes.db.TipoExpediente
import com.educaflow.subsystem.expedientes.util.ExpedienteDocumentoPdfUtil
import com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil
import com.educaflow.subsystem.firmas.db.DocumentoFirma
import com.educaflow.subsystem.firmas.db.EstadoTareaFirma
import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.firmas.service.TareaFirmaInsertDTO
import com.educaflow.subsystem.firmas.service.TareaFirmaService
import com.educaflow.subsystem.notificaciones.db.Correo
import com.educaflow.subsystem.notificaciones.db.Sms
import com.educaflow.subsystem.notificaciones.service.CorreoService
import com.educaflow.subsystem.notificaciones.service.SmsService
import com.educaflow.subsystem.registroentradasalida.db.RegistroEntrada
import com.educaflow.subsystem.registroentradasalida.db.RegistroSalida
import com.educaflow.subsystem.registroentradasalida.service.RegistroEntradaService
import com.educaflow.subsystem.registroentradasalida.service.RegistroSalidaService
import com.educaflow.subsystem.security.db.AceProfileExpediente
import com.educaflow.subsystem.security.service.PerfilesUsuarioService
import com.educaflow.subsystem.tramitador.service.TramitadorService
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.ContextoTramitacion
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.internal.ExpedienteLocator
import com.educaflow.tramites.marco.ejecucion.BotonesDisponibles
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.Localizador
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.prueba.Tramite
import com.educaflow.tramites.marco.prueba.enCurso
import com.google.inject.AbstractModule
import com.google.inject.Guice
import com.google.inject.Injector
import com.google.inject.TypeLiteral
import jakarta.persistence.EntityManager
import jakarta.persistence.EntityTransaction
import jakarta.validation.ValidationException
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.invocation.InvocationOnMock
import java.nio.file.Files
import java.time.LocalDateTime
import java.util.Optional

/**
 * Un centro con su gente que tramita el trámite de prueba con el motor de verdad: perfil del estado, campos admitidos, validación, marco, firmas y avisos.
 *
 * Con otro [guion] se tramita ese, que tiene que usar los mismos estados y eventos.
 *
 * De mentira solo está lo de fuera, que en vez de hacerse se apunta en [hecho], en el orden en que ocurre: la base de datos, los PDF, los certificados, el registro y el correo.
 */
internal class CentroDePrueba(private val guion: TramiteConSolicitud<Ayuda> = Tramite) : AutoCloseable {

    /** Lo que ha pasado fuera del expediente desde el último evento. */
    val hecho = mutableListOf<String>()
    lateinit var expediente: Ayuda

    private val centro = Centro().also { it.pon(1, "46000001") }
    private val otroCentro = Centro().also { it.pon(2, "46000002") }
    private val gente = LinkedHashMap<Long, User>()

    /** Una alumna que lo pide y otra que no pinta nada en él. */
    val ana = usuario("Ana", dni = "12345678Z")
    val berta = usuario("Berta", dni = "87654321X")

    val administrativa = usuario("Sara")
    val otraAdministrativa = usuario("Marta")
    val administrativaDeOtroCentro = usuario("Olga", en = otroCentro)
    val jefeDeEstudios = usuario("Jaime", cargo = CargoCodigo.JEFE_ESTUDIOS)
    val otraJefa = usuario("Julia", cargo = CargoCodigo.JEFE_ESTUDIOS)

    /** Tiene el mismo perfil que el jefe de estudios, AUDITOR, pero no el cargo. */
    val vicedirectora = usuario("Vera", cargo = CargoCodigo.VICEDIRECTOR)

    /** Jefa de estudios, pero en el otro centro: en este solo da clase. */
    val jefaDelOtroCentro = usuario("Nora", tipo = TipoUsuarioCodigo.PROFESOR).also { it.centroUsuarios.add(it.enElCentro(otroCentro, CargoCodigo.JEFE_ESTUDIOS, null)) }
    val director = usuario("David", cargo = CargoCodigo.DIRECTOR)
    val secretario = usuario("Simón", cargo = CargoCodigo.SECRETARIO)
    val paco = usuario("Paco", tipo = TipoUsuarioCodigo.PROFESOR)
    val eva = usuario("Eva", tipo = TipoUsuarioCodigo.PROFESOR)
    val iris = usuario("Iris", tipo = TipoUsuarioCodigo.PROFESOR)
    val profesorDeOtroCentro = usuario("Omar", tipo = TipoUsuarioCodigo.PROFESOR, en = otroCentro)
    val admin = usuario("Admin")

    private val perfiles = mapOf(
        administrativa to Profile.TRAMITADOR,
        otraAdministrativa to Profile.TRAMITADOR,
        administrativaDeOtroCentro to Profile.TRAMITADOR,
        jefeDeEstudios to Profile.AUDITOR,
        otraJefa to Profile.AUDITOR,
        vicedirectora to Profile.AUDITOR,
        jefaDelOtroCentro to Profile.AUDITOR,
        director to Profile.DIRECTOR,
        secretario to Profile.SECRETARIO,
    )

    /** Las filas de AceProfileExpediente. */
    private val accesos = mutableListOf<AceProfileExpediente>()
    private val ficheros = LinkedHashMap<Long, MetaFile>()
    private val tareas = mutableListOf<TareaFirmaInsertDTO>()
    private var quien = ana

    /** Si quien firma tiene el certificado guardado en la aplicación, con la clave «buena», o en su ordenador. */
    var firmaEnElServidor = false

    /****************************************************************************/
    /******************************* Lo de fuera ********************************/
    /****************************************************************************/

    private val servicios = mapOf<Class<out Model>, Any>(
        User::class.java to deMentira<UserService> { if (it.method.name == "getByCentroAndCargo") conElCargo(it.arguments[1] as CargoCodigo) else null },
        CertificadoDigital::class.java to deMentira<CertificadoDigitalService> { certificados(it) },
        RegistroEntrada::class.java to deMentira<RegistroEntradaService> { if (it.method.name == "createRegistroEntrada") asientoDeEntrada(it) else null },
        RegistroSalida::class.java to deMentira<RegistroSalidaService> { if (it.method.name == "createRegistroSalida") asientoDeSalida(it) else null },
        Correo::class.java to deMentira<CorreoService> { correo(it) },
        Sms::class.java to deMentira<SmsService> { if (it.method.name == "create") Sms() else null },
        TareaFirma::class.java to deMentira<TareaFirmaService> { (it.arguments.firstOrNull() as? TareaFirmaInsertDTO)?.let(::tareaDeFirma) },
        AceProfileExpediente::class.java to deMentira<ModelService<*>> { acceso(it) },
    )

    private val factoria = deMentira<ModelServiceFactory> { if (it.method.name == "resolve") servicios.getValue((it.arguments[0] as Class<*>).asSubclass(Model::class.java)) else null }

    private val injector: Injector = Guice.createInjector(object : AbstractModule() {
        override fun configure() {
            bind(ModelServiceFactory::class.java).toInstance(factoria)
            bind(PerfilesUsuarioService::class.java).toInstance(deMentira<PerfilesUsuarioService> { if (it.method.name == "getPerfilesSobreExpediente") perfilesSobreElExpediente(it.arguments[1] as User) else setOf(Profile.CREADOR, Profile.TRAMITADOR) })
            bind(FirmaEnServidorService::class.java).toInstance(deMentira<FirmaEnServidorService> { if (it.method.name == "firmar") (it.arguments[2] as DocumentoPdf).firmar(null, it.arguments[3] as CampoFirma) else null })
            bind(NumeradorRepository::class.java).toInstance(deMentira<NumeradorRepository> { 7L })
            bind(ExpedienteLocator::class.java).toProvider(getProvider(Injector::class.java).let { inyector -> com.google.inject.Provider { Localizador(inyector.get()) } })
        }
    })

    init {
        enCurso = guion
    }

    private val estaticos = listOf(
        mockStatic(Beans::class.java) { injector.getInstance(it.arguments[0] as Class<*>) },
        mockStatic(I18n::class.java) { it.arguments[0] },
        mockStatic(SecurityUtil::class.java) { if (it.method.name == "getUser") quien else it.arguments[0] === admin },
        mockStatic(JPA::class.java) { baseDeDatos(it) },
        mockStatic(JpaRepository::class.java) { repositorio(it.arguments[0] as Class<*>) },
        mockStatic(MetaFiles::class.java) { UN_FICHERO },
        mockStatic(MetaFileHelper::class.java) { deFicheroAPdf(it) },
        mockStatic(MetaFileUtil::class.java) { if (it.method.name == "cloneMetaFile") fichero((it.arguments[0] as MetaFile).fileName) else ByteArray(0) },
        mockStatic(DocumentoPdfUtil::class.java) { if (it.method.name.startsWith("validate") && "*" !in it.arguments[1].toString()) Optional.of("no está firmado") else Optional.empty<String>() },
        mockStatic(ExpedienteNotasUtil::class.java) { apunta("nota: ${it.arguments[1]}") },
        mockStatic(ExpedienteDocumentoPdfUtil::class.java) { pdf(it.arguments[1].toString().removeSuffix(".xml").also { nombre -> apunta("dibuja $nombre") }) },
    )

    override fun close() {
        enCurso = Tramite
        estaticos.asReversed().forEach { it.close() }
    }

    private inline fun <reified S : Any> deMentira(noinline respuesta: (InvocationOnMock) -> Any?): S = mock(S::class.java) { respuesta(it) }

    private fun apunta(que: String): Any? = null.also { hecho += que }

    private fun certificados(llamada: InvocationOnMock): Any? = when (llamada.method.name) {
        "getSituacionFirmaByDni" -> if (firmaEnElServidor) SituacionFirma.FICHERO_SIN_CLAVE else SituacionFirma.SIN_CERTIFICADO
        "isClaveCertificadoCorrecta" -> llamada.arguments[1] == "buena"
        "getAlmacenClaveByCentroCargo" -> apunta("certificado del ${llamada.arguments[1]}")
        else -> null
    }

    private fun asientoDeEntrada(llamada: InvocationOnMock) = RegistroEntrada().also {
        apunta("registro de entrada: ${nombre(llamada.arguments[1])} con ${(llamada.arguments[2] as List<*>).map(::nombre)}")
        it.numeroRegistro = "E1"
        it.fecha = EL_REGISTRO
        it.documentoResguardoPresentacion = fichero("resguardo")
    }

    private fun asientoDeSalida(llamada: InvocationOnMock) = RegistroSalida().also {
        apunta("registro de salida: ${nombre(llamada.arguments[1])} con ${(llamada.arguments[2] as List<*>).map(::nombre)}")
        it.numeroRegistro = "S1"
        it.fecha = EL_REGISTRO
        it.documento = fichero("${nombre(llamada.arguments[1])} registrado")
    }

    private fun correo(llamada: InvocationOnMock): Any? = when (llamada.method.name) {
        "create" -> Correo()
        "insert" -> (llamada.arguments[0] as Correo).also { textos += "${it.asunto}\n${it.cuerpo}"; apunta("correo a ${it.para}: ${it.asunto.substringBefore(" del expediente")}") }
        else -> null
    }

    private fun tareaDeFirma(tarea: TareaFirmaInsertDTO): Any? {
        tareas += tarea
        return apunta("a firmar por ${tarea.firmante.nombre} en ${tarea.nombreCampoFirma}: ${tarea.documentos.map(::nombre)}")
    }

    private fun acceso(llamada: InvocationOnMock): Any? {
        val acceso = llamada.arguments.firstOrNull() as? AceProfileExpediente ?: return null
        val seDa = llamada.method.name == "insert"
        if (seDa) accesos += acceso else accesos -= acceso
        return apunta("${if (seDa) "da" else "quita"} acceso a ${acceso.usuario.nombre} como ${acceso.perfil}")
    }

    private fun perfilesSobreElExpediente(usuario: User): Set<Profile> {
        val elegido = accesos.filter { it.usuario.id == usuario.id }.map { it.perfil }
        val creador = Profile.CREADOR.takeIf { expediente.usuarioRegistrador?.id == usuario.id }
        return (elegido + listOfNotNull(perfiles[usuario], creador)).toSet()
    }

    private fun baseDeDatos(llamada: InvocationOnMock): Any? = when (llamada.method.name) {
        "em" -> deMentira<EntityManager> { if (it.method.name == "getTransaction") deMentira<EntityTransaction> { false } else null }
        "all" -> if (llamada.arguments[0] == AceProfileExpediente::class.java) consulta(accesos, ::cumple) else consulta(gente.values.flatMap { it.centroUsuarios }.flatMap { it.centroUsuarioCargo }, ::cumple)
        "save" -> llamada.arguments[0]
        else -> null
    }

    /** Contesta a lo que dice la consulta: si se le quitara una condición, saldrían también los accesos de otros. */
    private fun <F> consulta(filas: Collection<F>, cumple: (F, String, Map<String, Any?>) -> Boolean): Query<*> {
        val parametros = HashMap<String, Any?>()
        var condiciones = emptyList<String>()
        return deMentira {
            when (it.method.name) {
                "filter" -> condiciones = (it.arguments[0] as String).split(" AND ")
                "bind" -> parametros[it.arguments[0] as String] = it.arguments[1]
                "fetch" -> return@deMentira filas.filter { fila -> condiciones.all { condicion -> cumple(fila, condicion, parametros) } }
            }
            it.mock
        }
    }

    private fun cumple(acceso: AceProfileExpediente, condicion: String, parametros: Map<String, Any?>) = when (condicion) {
        "self.expediente = :expediente" -> acceso.expediente === parametros.getValue("expediente")
        "self.perfil = :perfil" -> acceso.perfil == parametros.getValue("perfil")
        "self.usuario.id = :usuario" -> acceso.usuario.id == parametros.getValue("usuario")
        else -> error("La base de datos de mentira no entiende «$condicion»")
    }

    private fun cumple(suyo: CentroUsuarioCargo, condicion: String, parametros: Map<String, Any?>) = when (condicion) {
        "self.centroUsuario.centro = :centro" -> suyo.centroUsuario.centro === parametros.getValue("centro")
        "self.cargo.code = :cargo" -> suyo.cargo.code == parametros.getValue("cargo")
        else -> error("La base de datos de mentira no entiende «$condicion»")
    }

    private fun repositorio(clase: Class<*>) = deMentira<JpaRepository<*>> {
        when (it.method.name) {
            "find" -> if (clase == MetaFile::class.java) ficheros[it.arguments[0]] else if (clase == User::class.java) gente[it.arguments[0]] else expediente
            "save" -> it.arguments[0]
            "remove" -> apunta("borra el expediente")
            else -> null
        }
    }

    private fun deFicheroAPdf(llamada: InvocationOnMock): Any? = when (llamada.method.name) {
        "createMetaFile" -> fichero((llamada.arguments[0] as DocumentoPdf).fileName)
        "isPdf" -> (llamada.arguments[0] as MetaFile).fileName.endsWith(".txt") == false
        else -> (llamada.arguments[0] as MetaFile?)?.let { pdf(it.fileName) }
    }

    /** Un PDF es su nombre, con un asterisco por cada firma y un + delante de lo que lleve detrás. */
    private fun pdf(nombre: String): DocumentoPdf = deMentira {
        when (it.method.name) {
            "firmar" -> pdf("$nombre*").also { _ -> apunta("firma $nombre en ${(it.arguments[1] as CampoFirma).nombreCampo}") }
            "anyadirDocumentoPdf" -> pdf("$nombre+${it.arguments[0]}")
            "getFirmasPdf" -> List(nombre.count { letra -> letra == '*' }) { deMentira<ResultadoFirma> { LA_FIRMA } }
            "getNombreCamposFirmaVacios" -> listOf("firmaInstructor", "firmaSecretario", "firmaDirector")
            "getFileName", "toString" -> nombre
            else -> null
        }
    }

    /****************************************************************************/
    /********************************* Preparar *********************************/
    /****************************************************************************/

    private fun usuario(nombre: String, dni: String = "23456789D", cargo: CargoCodigo? = null, tipo: TipoUsuarioCodigo? = null, en: Centro = centro) = User().also {
        it.id = 100L + gente.size
        it.nombre = nombre
        it.apellidos = "de Prueba"
        it.dni = dni
        it.email = "${nombre.lowercase()}@centro"
        it.telefono = "600000000"
        it.language = "es"
        it.centroUsuarios = mutableListOf(it.enElCentro(en, cargo, tipo))
        gente[it.id] = it
    }

    private fun User.enElCentro(donde: Centro, cargo: CargoCodigo?, tipo: TipoUsuarioCodigo?) = CentroUsuario().also { fila ->
        fila.usuario = this
        fila.centro = donde
        fila.centroUsuarioCargo = listOfNotNull(cargo).map { codigo -> CentroUsuarioCargo().also { suyo -> suyo.centroUsuario = fila; suyo.cargo = Cargo().also { c -> c.code = codigo } } }
        fila.centroUsuarioTipoUsuario = listOfNotNull(tipo).map { codigo -> CentroUsuarioTipoUsuario().also { suyo -> suyo.tipoUsuario = TipoUsuario().also { t -> t.codigo = codigo } } }
    }

    private fun Centro.pon(id: Long, codigo: String) {
        this.id = id
        name = "IES $id"
        code = codigo
    }

    private fun conElCargo(cargo: CargoCodigo) = gente.values.first { usuario -> usuario.centroUsuarios.any { it.centro === centro && it.centroUsuarioCargo.any { suyo -> suyo.cargo.code == cargo } } }

    fun fichero(nombre: String) = MetaFile().also {
        it.id = 1L + ficheros.size
        it.fileName = nombre
        it.fileSize = 10
        AuditableModel::class.java.getDeclaredField("createdOn").also { campo -> campo.isAccessible = true }.set(it, LA_SUBIDA)
        ficheros[it.id] = it
    }

    private fun nombre(fichero: Any?) = (fichero as MetaFile).fileName

    /****************************************************************************/
    /********************************* Tramitar *********************************/
    /****************************************************************************/

    fun alta(papel: Boolean = false, enRepresentacion: Boolean = false, por: User = if (papel) administrativa else ana) = apply {
        quien = por
        accesos.clear()
        hecho.clear()
        val ficha = com.educaflow.subsystem.expedientes.db.Tramite().also {
            it.id = 1
            it.name = "Ayuda"
            it.permitidoPresentarEnRepresentacion = true
        }
        val tipo = TipoExpediente().also {
            it.id = 1
            it.code = "Ayuda"
            it.tramite = ficha
            it.basePackageName = States.javaClass.packageName
        }
        ficha.defaultTipoExpediente = tipo
        val contexto = ContextoTramitacion(ficha, centro, if (papel) Profile.TRAMITADOR else Profile.CREADOR, papel, enRepresentacion, "es")
        expediente = injector.getInstance(TramitadorService::class.java).triggerInitialEvent(contexto) as Ayuda
        expediente.id = 99
        expediente.personaSolicitante.id = SOLICITANTE
        expediente.personaInteresada.id = INTERESADA
    }

    /** Lo que manda el navegador al pulsar un botón. Contesta con lo que se queja el servidor, o con una lista vacía si se ha hecho. */
    fun pulsa(evento: String, por: User, vararg datos: Pair<String, Any?>): List<String> {
        quien = por
        hecho.clear()
        val comoEstaba = copia()
        val enviado = datos.associate { (campo, valor) -> campo to if (valor is Model) mapOf("id" to valor.id) else valor }
        val contexto = EventContext(expediente, null, expediente.uidEstado, factoria)
        return try {
            injector.getInstance(TramitadorService::class.java).triggerEvent(expediente, evento, enviado, contexto)
            expediente.historialEstados.filter { it.createdBy == null }.forEach { AuditableModel::class.java.getDeclaredField("createdBy").also { campo -> campo.isAccessible = true }.set(it, por) }
            emptyList()
        } catch (ex: BusinessException) {
            deshaz(comoEstaba)
            ex.businessMessages.map { listOfNotNull(it.fieldName, it.message).joinToString(": ") }
        } catch (ex: ValidationException) {
            listOf(ex.message.orEmpty())
        }
    }

    /** Al rechazarse, la transacción de la aplicación se deshace. */
    private fun deshaz(comoEstaba: Ayuda) = pasa(comoEstaba, expediente)

    fun copia() = Ayuda().also { copia ->
        pasa(expediente, copia)
        copia.personaSolicitante = Persona().also { pasa(expediente.personaSolicitante, it) }
        copia.personaInteresada = Persona().also { pasa(expediente.personaInteresada, it) }
        copia.historialEstados = expediente.historialEstados.toMutableList()
    }

    private fun pasa(de: Any, a: Any) {
        val mapper = Mapper.of(de.javaClass)
        mapper.properties.filter { mapper.getSetter(it.name) != null }.forEach { it.set(a, it.get(de)) }
    }

    /** Lo mismo, cuando tiene que salir bien. */
    fun haz(evento: String, por: User, vararg datos: Pair<String, Any?>) = apply {
        val quejas = pulsa(evento, por, *datos)
        check(quejas.isEmpty()) { "$evento de ${expediente.codeState}: $quejas" }
    }

    /** El firmante abre su bandeja y firma la última tarea que le han puesto. */
    fun firmaEnSuBandeja() = contesta(EstadoTareaFirma.FIRMADO, null)

    fun seNiegaAFirmar(motivo: String) = contesta(EstadoTareaFirma.RECHAZADO, motivo)

    fun vuelveALlegarLaFirmaAnterior() = contesta(EstadoTareaFirma.FIRMADO, null, tareas[tareas.size - 2])

    private fun contesta(respuesta: EstadoTareaFirma, motivo: String?, tarea: TareaFirmaInsertDTO = tareas.last()) = apply {
        quien = tarea.firmante
        hecho.clear()
        val firmada = TareaFirma().also {
            it.id = 1
            it.estadoTareaFirma = respuesta
            it.motivoRechazo = motivo
            it.documentosFirma = mutableListOf(DocumentoFirma().also { papel -> papel.documentoFirmado = fichero("${nombre(tarea.documentos.first())}*") })
        }
        injector.getInstance(tarea.firmaNotifierClass).notify(firmada, tarea.callBackData)
    }

    /** Lo que se le ofrece a alguien al abrir la pantalla. */
    fun botonesDe(alguien: User): Set<String> {
        quien = alguien
        return BotonesDisponibles(guion.guion, expediente).botones.map { it.evento }.toSet()
    }

    /** Lo que la pantalla le marca como obligatorio sin que haya contestado nada. */
    fun obligatoriosPara(alguien: User): List<String> {
        quien = alguien
        return BotonesDisponibles(guion.guion, expediente).obligatorios()
    }

    fun enPantallaDe(alguien: User): Map<String, Boolean> {
        quien = alguien
        return BotonesDisponibles(guion.guion, expediente).camposDePantalla()
    }

    /** Lo que se lee en la bandeja de quien tiene que firmar. */
    val motivoDeLaFirma: String get() = tareas.last().motivoFirma

    /** Lo que decían los correos, el último al final. */
    val textos = mutableListOf<String>()

    val estado: State get() = States.getState(expediente.codePhase, expediente.codeState).get()

    val conAcceso: List<String> get() = accesos.map { it.usuario.nombre }

    val todos: Collection<User> get() = gente.values

    companion object {
        const val SOLICITANTE = 1001L
        const val INTERESADA = 1002L
        val LA_SUBIDA: LocalDateTime = LocalDateTime.of(2025, 1, 1, 0, 0)
        val LA_FIRMA: LocalDateTime = LocalDateTime.of(2025, 2, 2, 0, 0)
        val EL_REGISTRO: LocalDateTime = LocalDateTime.of(2025, 3, 3, 0, 0)

        /** Tiene que ser un PDF de verdad: la regla de los ficheros lo abre. */
        private val UN_FICHERO = Files.createTempFile("prueba", ".pdf").also {
            Files.writeString(it, "%PDF-1.4\n")
            it.toFile().deleteOnExit()
        }
    }
}

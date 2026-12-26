package com.educaflow.tramites.marco.ejecucion.internal

import com.axelor.auth.db.User
import com.axelor.auth.service.UserService
import com.axelor.db.JPA
import com.axelor.db.mapper.Mapper
import com.axelor.db.modelservice.ModelServiceFactory
import com.axelor.i18n.I18n
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.pdf.CampoFirma
import com.educaflow.base.infrastructure.pdf.DocumentoPdf
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.MetaFileUtil
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.CentroUsuarioCargo
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.criptografia.db.CertificadoDigital
import com.educaflow.subsystem.criptografia.service.CertificadoDigitalService
import com.educaflow.subsystem.expedientes.db.Expediente
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.util.ExpedienteNotasUtil
import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.firmas.service.TareaFirmaInsertDTO
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier
import com.educaflow.subsystem.firmas.service.TareaFirmaService
import com.educaflow.subsystem.security.db.AceProfileExpediente
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.conLaA
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import com.educaflow.tramites.shared.callback.ReferenciaEstadoExpediente
import com.educaflow.tramites.shared.firma.FirmaExpedienteHelper
import com.educaflow.tramites.shared.notificaciones.NotificacionesExpedienteHelper
import com.google.inject.Inject
import java.time.LocalDateTime

/** La mecánica: lo único del marco que habla con firmas, registro, avisos y permisos. Solo la llaman [EjecucionDelBoton] y [EmisionDeDocumentos]; un trámite, nunca. */
internal class FirmasRegistroYAvisos @Inject constructor(private val modelServiceFactory: ModelServiceFactory, private val firmas: FirmaExpedienteHelper, private val notificaciones: NotificacionesExpedienteHelper) {

    /****************************************************************************/
    /********************************* Firmas ***********************************/
    /****************************************************************************/

    /** Falla si en el centro no hay una sola persona con ese cargo. */
    fun <T : ExpedienteResoluble> quienTieneQueFirmar(firma: Firma.EnBandeja<T>, expediente: T): User {
        if (firma.persona != null) {
            return firma.persona.campo(expediente) ?: noSePuedeSeguir(expediente, "falta por elegir %s", firma.persona.enFrase)
        }
        return (modelServiceFactory.resolve(User::class.java) as UserService).getByCentroAndCargo(expediente.centro, checkNotNull(firma.cargo))
    }

    fun <T : ExpedienteResoluble> poneAFirmar(papel: MetaFile, documento: Documento<T>, firma: Firma.EnBandeja<T>, aviso: Class<out TareaFirmaNotifier>, expediente: T) {
        val motivo = I18n.get("Firmar %s del expediente %s: %s").format(I18n.get(documento.comoSeLlama), expediente.numeroExpediente, expediente.name)
        val tarea = TareaFirmaInsertDTO(quienTieneQueFirmar(firma, expediente), expediente.centro, listOf(papel), motivo, firma.recuadroDeFirma, aviso, ReferenciaEstadoExpediente.of(expediente))
        (modelServiceFactory.resolve(TareaFirma::class.java) as TareaFirmaService).insert(tarea)
    }

    fun firmaConElCertificadoDelCentro(pdf: DocumentoPdf, cargo: CargoCodigo, recuadroDeFirma: String, expediente: ExpedienteResoluble): DocumentoPdf {
        val certificados = modelServiceFactory.resolve(CertificadoDigital::class.java) as CertificadoDigitalService
        return pdf.firmar(certificados.getAlmacenClaveByCentroCargo(expediente.centro, cargo), CampoFirma(recuadroDeFirma))
    }

    /** Null si quien firma tiene el certificado en su equipo: entonces ya ha llegado firmado y lo ha comprobado el validador. */
    fun firmaEnElServidor(borrador: MetaFile, recuadroDeFirma: String, expediente: ExpedienteResoluble): MetaFile? =
        firmas.firmarEnServidorSiCorresponde(SecurityUtil.getUser().dni, expediente.claveCertificado, borrador, recuadroDeFirma).orElse(null)

    fun fechaUltimaFirma(pdf: DocumentoPdf): LocalDateTime? = pdf.firmasPdf.maxOfOrNull { it.fechaFirma }

    fun copia(fichero: MetaFile): MetaFile = MetaFileUtil.cloneMetaFile(fichero)

    /****************************************************************************/
    /**************************** Registro y avisos *****************************/
    /****************************************************************************/

    fun <T : ExpedienteResoluble> registra(papel: MetaFile, documento: Documento<T>, loFirmoAMano: Boolean, expediente: T, eventContext: EventContext) = when (documento.clase) {
        ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA -> registraDeEntrada(papel, documento, losAnexosDe(documento, expediente, loFirmoAMano), expediente, eventContext)
        ClaseDeDocumento.CON_REGISTRO_DE_SALIDA -> registraDeSalida(papel, documento, losAnexosDe(documento, expediente, loFirmoAMano), expediente, eventContext)
        ClaseDeDocumento.DE_OTRO_ORGANISMO -> avisaDeQueHaLlegado(documento, expediente)
        ClaseDeDocumento.INTERNO -> Unit
    }

    /** Lo que va detrás del PDF no está en un escaneado: con [loFirmoAMano] es un anexo más. */
    private fun <T : ExpedienteResoluble> losAnexosDe(documento: Documento<T>, expediente: T, loFirmoAMano: Boolean): List<MetaFile> {
        val todos = if (loFirmoAMano) documento.anexos + listOfNotNull(documento.alFinalDelPdf) else documento.anexos
        return todos.distinctBy { it.nombreDelCampo() }.mapNotNull { it(expediente) }
    }

    private fun <T : ExpedienteResoluble> registraDeEntrada(papel: MetaFile, documento: Documento<T>, anexos: List<MetaFile>, expediente: T, eventContext: EventContext) {
        val asiento = eventContext.createRegistroEntrada(papel, anexos)
        documento.campos.escribe(expediente, documento.campos.registrado, asiento.documentoResguardoPresentacion, asiento.fecha)
        notificaciones.notificarRegistroEntrada(expediente, asiento)
    }

    private fun <T : ExpedienteResoluble> registraDeSalida(papel: MetaFile, documento: Documento<T>, anexos: List<MetaFile>, expediente: T, eventContext: EventContext) {
        val asiento = eventContext.createRegistroSalida(papel, anexos)
        documento.campos.escribe(expediente, documento.campos.registrado, asiento.documento, asiento.fecha)
        if (documento.seLeMandaAlInteresado()) {
            notificaciones.notificarRegistroSalida(expediente, asiento)
        }
    }

    private fun <T : ExpedienteResoluble> avisaDeQueHaLlegado(documento: Documento<T>, expediente: T) {
        if (documento.seLeMandaAlInteresado()) {
            val texto = I18n.get("Ha llegado %s al expediente %s, «%s». Puede verlo en la secretaría virtual.").format(I18n.get(documento.comoSeLlama), expediente.numeroExpediente, expediente.name)
            notificaciones.notificar(expediente, expediente.personaSolicitante, I18n.get("Hay novedades en su expediente"), texto)
        }
    }

    fun avisa(aviso: Aviso, expediente: ExpedienteResoluble) {
        val destinatarios = aviso.paraElCargo?.let { losQueSon(it, expediente) } ?: listOf(expediente.personaSolicitante)
        val texto = loQueDice(aviso, expediente)
        destinatarios.forEach { notificaciones.notificar(expediente, it, I18n.get(aviso.asunto), texto) }
    }

    /** Quien tiene un cargo tramita muchos: su correo no puede decir solo «en el expediente». */
    private fun loQueDice(aviso: Aviso, expediente: ExpedienteResoluble): String {
        val motivo = aviso.campoDelMotivo?.let { Mapper.of(expediente.javaClass).get(expediente, it) as String? }
        val deCualEs = if (aviso.paraElCargo == null) null else I18n.get("Es el expediente %s, «%s».").format(expediente.numeroExpediente, expediente.name)
        return listOfNotNull(I18n.get(aviso.texto), motivo, deCualEs).joinToString("\n\n")
    }

    /** Puede haber varios jefes de estudios. Que no se pueda avisar a nadie no impide seguir, pero consta. */
    private fun losQueSon(cargo: CargoCodigo, expediente: ExpedienteResoluble): List<Persona> {
        val consulta = JPA.all(CentroUsuarioCargo::class.java).autoFlush(false).filter("self.centroUsuario.centro = :centro AND self.cargo.code = :cargo")
        val usuarios = consulta.bind("centro", expediente.centro).bind("cargo", cargo).fetch().map { it.centroUsuario.usuario }
        if (usuarios.isEmpty()) {
            anotaQueNoSeHaAvisado("No se ha avisado %s: en el centro no hay nadie con ese cargo", cargo, expediente)
        } else if (usuarios.none(::sePuedeAvisar)) {
            anotaQueNoSeHaAvisado("No se ha avisado %s: no tiene correo ni teléfono en la aplicación", cargo, expediente)
        }
        return usuarios.map { it.copiaSusDatosEn(Persona()) }
    }

    private fun sePuedeAvisar(usuario: User) = estaRelleno(usuario.email) || estaRelleno(usuario.telefono)

    private fun estaRelleno(dato: String?) = dato.isNullOrBlank() == false

    private fun anotaQueNoSeHaAvisado(porque: String, cargo: CargoCodigo, expediente: ExpedienteResoluble) = ExpedienteNotasUtil.addNote(expediente, I18n.get(porque).format(I18n.get(cargo.enFrase).conLaA()))

    fun <T : ExpedienteResoluble> avisaDelTurno(turno: Quien<T>, expediente: T) {
        val texto = I18n.get("El expediente %s, «%s», está esperando a que usted actúe. Entre en la secretaría virtual: lo encontrará en sus expedientes pendientes.").format(expediente.numeroExpediente, expediente.name)
        notificaciones.notificar(expediente, datosDe(turno, expediente), I18n.get("Tiene un trámite pendiente"), texto)
    }

    /** A quien está fuera se le manda; entre los de la oficina queda en las notas, que el solicitante no ve. */
    fun <T : ExpedienteResoluble> explicaLaDevolucion(turno: Quien<T>, texto: String, expediente: T) = when {
        turno === Quien.SOLICITANTE -> notificaciones.notificarSubsanacion(expediente, texto)
        turno.estaFueraDeLaOficina -> avisaDeLaDevolucion(turno, texto, expediente)
        else -> ExpedienteNotasUtil.addNote(expediente, I18n.get("Devuelto %s por: %s").format(I18n.get(turno.enFrase).conLaA(), texto))
    }

    private fun <T : ExpedienteResoluble> avisaDeLaDevolucion(turno: Quien<T>, porque: String, expediente: T) {
        val texto = I18n.get("Tiene que revisar lo que hizo en el expediente %s, «%s»:\n\n%s").format(expediente.numeroExpediente, expediente.name, porque)
        notificaciones.notificar(expediente, datosDe(turno, expediente), I18n.get("Le han devuelto un trámite"), texto)
    }

    /** A quién se escribe para avisarle. */
    private fun <T : ExpedienteResoluble> datosDe(quien: Quien<T>, expediente: T): Persona {
        if (quien is PersonaElegida<T>) {
            return (quien.campo(expediente) ?: noSePuedeSeguir(expediente, "falta por elegir %s", quien.enFrase)).copiaSusDatosEn(Persona())
        }
        return expediente.personaSolicitante
    }

    /****************************************************************************/
    /********************************* Accesos **********************************/
    /****************************************************************************/

    fun <T : ExpedienteResoluble> daElAcceso(persona: PersonaElegida<T>, expediente: T) {
        val usuario = persona.campo(expediente) ?: return
        if (accesosDe(persona, usuario, expediente).isEmpty()) {
            accesos().insert(acceso(expediente, persona, usuario))
        }
    }

    fun <T : ExpedienteResoluble> quitaElAcceso(usuario: User, persona: PersonaElegida<T>, expediente: T) {
        accesosDe(persona, usuario, expediente).forEach { accesos().remove(it) }
    }

    // Sin auto-flush: a mitad de un evento el expediente está a medio cambiar.
    private fun accesosDe(persona: PersonaElegida<*>, usuario: User, expediente: ExpedienteResoluble): List<AceProfileExpediente> {
        val consulta = JPA.all(AceProfileExpediente::class.java).autoFlush(false).filter("self.expediente = :expediente AND self.perfil = :perfil AND self.usuario.id = :usuario")
        return consulta.bind("expediente", expediente).bind("perfil", persona.perfil).bind("usuario", usuario.id).fetch()
    }

    private fun acceso(expediente: ExpedienteResoluble, persona: PersonaElegida<*>, usuario: User) = AceProfileExpediente().also {
        it.expediente = expediente
        it.perfil = persona.perfil
        it.usuario = usuario
    }

    private fun accesos() = modelServiceFactory.resolve(AceProfileExpediente::class.java)
}

internal fun User.copiaSusDatosEn(persona: Persona): Persona = persona.also {
    it.nombre = nombre
    it.apellidos = apellidos
    it.dni = dni
    it.email = email
    it.telefono = telefono
}

/** El guion ha llegado a donde el generador avisó de que quizá no se podía: mejor decirlo que un error sin explicación. El motor lo deshace todo. */
internal fun noSePuedeSeguir(expediente: Expediente, porque: String, vararg que: String): Nothing =
    throw BusinessException(I18n.get("No se puede seguir con el expediente %s: %s. Avise a quien administra la secretaría virtual").format(expediente.numeroExpediente, I18n.get(porque).format(*que.map(I18n::get).toTypedArray())))

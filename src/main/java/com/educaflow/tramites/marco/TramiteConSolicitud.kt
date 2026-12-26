package com.educaflow.tramites.marco

import com.axelor.auth.db.User
import com.axelor.i18n.I18n
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.Phone
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.ResultadoVerificacion
import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.EventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.InitialEventContext
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.TipoExpedienteStates
import com.educaflow.tramites.marco.bloques.BloqueDeBoton
import com.educaflow.tramites.marco.bloques.BloqueDeCampos
import com.educaflow.tramites.marco.bloques.BloqueDeDestino
import com.educaflow.tramites.marco.bloques.BloqueDeDocumento
import com.educaflow.tramites.marco.bloques.BloqueDeEstado
import com.educaflow.tramites.marco.ejecucion.EjecucionDelTramite
import com.educaflow.tramites.marco.guion.BACK
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.TextosDelEstado
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.hoy
import kotlin.reflect.KFunction
import kotlin.reflect.KFunction1

/** De un trámite que pide alguien. Las fases ENTRADA y VERIFICACION son iguales en todos: se dicen con [entrada] y [verificacion]. */
abstract class TramiteConSolicitud<T : ExpedienteResoluble>(modelo: Class<T>, states: TipoExpedienteStates, admitePapel: Boolean, admiteRepresentacion: Boolean) {

    internal val guion: Guion<T> = Guion(javaClass.packageName, modelo, states, admitePapel, admiteRepresentacion)

    private val sinRegistrar = Condicion<T>("todavía no se ha registrado", null) { guion.yaSeRegistro.seCumple(it) == false }

    /**
     * La fase ENTRADA entera: se teclean los datos que dice [pide], se firma la solicitud y se registra. En papel se adjunta antes el escaneado, firmado a mano.
     *
     * Devuelve la solicitud, para enseñarla después con `aLaVista`. [anexos] se registran con ella; [alFinalDelPdf] va dentro del mismo PDF.
     *
     * [puedeQuedarseAbiertoPorque]: si una solicitud devuelta no se corrige, por qué se acepta que se quede abierta para siempre. Lo normal es que la oficina tenga un botón para cerrarla.
     */
    protected fun faseDeEntrada(plantilla: String, recuadroDeFirma: String = "firmaSolicitante", anexos: List<KFunction1<T, MetaFile?>> = emptyList(), alFinalDelPdf: KFunction1<T, MetaFile?>? = null, ayuda: String? = null, losDemasLeen: String? = null, puedeQuedarseAbiertoPorque: String? = null, pide: BloqueDeCampos<T>.() -> Unit, alPresentarla: BloqueDeDestino<T>.() -> Destino<T>): Documento<T> {
        guion.porqueLaDevueltaPuedeQuedarseAbierta = puedeQuedarseAbiertoPorque
        val solicitud = documentoConRegistroDeEntrada(ExpedienteResoluble::getPdfSolicitud, "la solicitud", plantilla) {
            firmaQuienPulsaElBoton(recuadroDeFirma, estadoDeEspera = this@TramiteConSolicitud.guion.estadoDePresentacion)
            documento.anexos = anexos
            documento.alFinalDelPdf = alFinalDelPdf
            alCompletarse(alPresentarla)
        }
        guion.estadoDelEscaneado?.let { adjuntarEscaneado(it) }
        val textos = TextosDelEstado<T>(ayuda, losDemasLeen ?: "La solicitud todavía no se ha presentado: falta que se completen o corrijan los datos", null, emptyList(), "Copie los datos de la solicitud entregada en papel que ha adjuntado escaneada. Al presentarla se registrará su entrada")
        val nuevo = EstadoDelGuion(guion, guion.estadoDeEntradaDeDatos, Quien.SOLICITANTE, textos)
        BloqueDeEstado(guion, nuevo).apply {
            boton("DELETE", "Borrar el expediente", confirma = "Se va a eliminar el expediente y no podrá recuperarlo", soloSi = sinRegistrar) { borra() }
            this@TramiteConSolicitud.guion.estadoDelEscaneado?.let { boton(BACK, "Atrás", soloSi = this@TramiteConSolicitud.guion.sePresentoEnPapel) { vaA(it) } }
            boton("GUARDAR_DATOS", "Siguiente", tituloDelPanel = "Datos de la solicitud") {
                pide {
                    if (this@TramiteConSolicitud.guion.admiteRepresentacion) {
                        solicitanteEnRepresentacion()
                    }
                    pide()
                }
                emite(solicitud)
            }
        }
        nuevo.botonDelEvento("GUARDAR_DATOS").tituloEnPapel = "Presentar la solicitud"
        nuevo.botonDelEvento("GUARDAR_DATOS").confirmaEnPapel = "Va a presentar la solicitud entregada en papel. Una vez presentada no podrá modificarla"
        guion.escribe(nuevo)
        return solicitud
    }

    private fun adjuntarEscaneado(estado: State) = en(estado, Quien.SOLICITANTE, "Adjunte escaneada en PDF la solicitud que ha entregado firmada la persona que la presenta. En el paso siguiente copiará sus datos", "La solicitud todavía no se ha presentado: falta adjuntar escaneada la que se entregó en papel") {
        boton("DELETE", "Borrar el expediente", confirma = "Se va a eliminar el expediente y no podrá recuperarlo", soloSi = sinRegistrar) { borra() }
        boton("CONTINUAR", "Siguiente") {
            pide { adjunto(ExpedienteResoluble::getPdfSolicitudFirmada) }
            prepara { it.fechaHoraPdfSolicitudFirmada = it.pdfSolicitudFirmada.createdOn }
            vaA(this@TramiteConSolicitud.guion.estadoDeEntradaDeDatos)
        }
    }

    /** El estado PENDIENTE_VERIFICACION: se da por buena la solicitud ([siEsCorrecta]) o se devuelve para subsanar. [ademas] son otros botones del mismo estado. */
    protected fun estadoDeVerificacion(aLaVista: Documento<T>, turno: Quien<T> = Quien.UNIDAD_TRAMITADORA, ayuda: String? = null, losDemasLeen: String? = null, ademas: BloqueDeEstado<T>.() -> Unit = {}, siEsCorrecta: BloqueDeBoton<T>.() -> Destino<T>) {
        en(checkNotNull(guion.comun("VERIFICACION", "PENDIENTE_VERIFICACION")) { "Falta el estado PENDIENTE_VERIFICACION en la fase VERIFICACION" }, turno, ayuda, losDemasLeen ?: "La solicitud está pendiente de que el centro la verifique", aLaVista) {
            boton("VERIFICAR", "Siguiente", tituloDelPanel = "Verificación de la solicitud") {
                prepara { it.fechaVerificacion = hoy() }
                pideYDecide(ExpedienteResoluble::getResultadoVerificacion) {
                    when (it) {
                        ResultadoVerificacion.CORRECTO -> siEsCorrecta()
                        ResultadoVerificacion.SUBSANAR -> {
                            pide { texto(ExpedienteResoluble::getTextoSubsanacion) }
                            pideSubsanar(ExpedienteResoluble::getTextoSubsanacion)
                        }
                    }
                }
            }
            ademas()
        }
    }

    /** Devuelve la solicitud a quien la presentó para que la corrija: a los datos o, en papel, al escaneado. */
    protected fun BloqueDeDestino<T>.pideSubsanar(motivo: KFunction1<T, String?>): Destino<T> {
        val corregir = devuelveA(guion.estadoDeEntradaDeDatos, motivo)
        return if (guion.estadoDelEscaneado == null) corregir else si(guion.sePresentoEnPapel, devuelveA(guion.estadoDelEscaneado, motivo), corregir)
    }

    /** Un botón DESISTIR para quien presentó la solicitud en cada estado de [desde]. */
    protected fun puedeDesistir(desistimiento: Documento<T>, vararg desde: State) = desde.forEach { estado ->
        masBotonesEn(estado) {
            boton("DESISTIR", "Desistir de la solicitud", confirma = "Va a desistir de su solicitud. Tendrá que firmarlo en el paso siguiente", loPulsa = Quien.SOLICITANTE) { emite(desistimiento) }
        }
    }

    private fun BloqueDeCampos<T>.solicitanteEnRepresentacion() = solicitante {
        opcional(Persona::getEmail, MaxLength(255))
        opcional(Persona::getTelefono, Phone())
    }

    /****************************************************************************/
    /**************************** Lo que se escribe *****************************/
    /****************************************************************************/

    /** Lo presenta el interesado: se registra de entrada y recibe el resguardo. Se dibuja con la [plantilla] o es el [fichero] que ha subido. */
    protected fun documentoConRegistroDeEntrada(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String? = null, ficheroSubido: KFunction1<T, MetaFile?>? = null, circuito: BloqueDeDocumento<T>.() -> Unit) = anyadeDocumento(ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA, campo, comoSeLlama, plantilla, ficheroSubido, circuito)

    /** Lo emite el centro: se registra de salida y se le notifica al interesado. */
    protected fun documentoConRegistroDeSalida(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String? = null, ficheroSubido: KFunction1<T, MetaFile?>? = null, circuito: BloqueDeDocumento<T>.() -> Unit) = anyadeDocumento(ClaseDeDocumento.CON_REGISTRO_DE_SALIDA, campo, comoSeLlama, plantilla, ficheroSubido, circuito)

    /** Llega ya firmado de otro organismo y se le enseña al interesado. [campo] es el fichero que sube quien lo recibe. No se registra: si hay que registrarlo, se hace fuera. */
    protected fun documentoDeOtroOrganismo(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, circuito: BloqueDeDocumento<T>.() -> Unit) = anyadeDocumento(ClaseDeDocumento.DE_OTRO_ORGANISMO, campo, comoSeLlama, null, null) {
        noLoFirmaNadie("llega ya firmado")
        circuito()
    }

    /** Se queda en el expediente: un informe, una propuesta. Ni se registra ni se notifica, y no puede cerrar el expediente. */
    protected fun documentoInterno(campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String, circuito: BloqueDeDocumento<T>.() -> Unit) = anyadeDocumento(ClaseDeDocumento.INTERNO, campo, comoSeLlama, plantilla, null, circuito)

    private fun anyadeDocumento(clase: ClaseDeDocumento, campo: KFunction1<T, MetaFile?>, comoSeLlama: String, plantilla: String?, ficheroSubido: KFunction1<T, MetaFile?>?, circuito: BloqueDeDocumento<T>.() -> Unit): Documento<T> {
        val documento = Documento(guion.modelo, clase, campo, comoSeLlama, plantilla)
        documento.ficheroSubido = ficheroSubido
        BloqueDeDocumento(guion, documento).circuito()
        guion.documentos += documento
        return documento
    }

    /** Alguien que se elige en un botón con `elige(…)` y luego interviene: el tutor que informa. [enFrase] con artículo: «el tutor». */
    protected fun persona(campo: KFunction1<T, User?>, enFrase: String, tipo: TipoUsuarioCodigo? = null, cargo: CargoCodigo? = null) = PersonaElegida(campo, enFrase, tipo, cargo).also { guion.personas += it }

    /** Los paneles del views.xml de la raíz que se ven en todas las pantallas. Se pueden rellenar solo donde un botón pide sus campos. */
    protected fun panelesDeDatos(vararg paneles: String) {
        guion.panelesDeDatos += paneles
    }

    /** Al darlo de alta: valores iniciales del servidor, o `rechaza(…)` si no se puede tramitar. */
    protected fun alCrear(calculo: (T) -> Unit) {
        guion.alCrear = calculo
    }

    protected fun rechaza(mensaje: String): Nothing = throw BusinessException(I18n.get(mensaje))

    /**
     * Un estado en el que alguien tiene que hacer algo. Los que esperan una firma no se escriben: los pone el documento.
     *
     * [ayuda] lo lee quien tiene el [turno] y [losDemasLeen], los demás. [aLaVista] es el documento que se ve entero; el resto se puede descargar.
     * [puedeQuedarseAbiertoPorque]: por qué se acepta que el expediente se quede ahí para siempre si quien tiene el turno no hace nada.
     */
    protected fun en(estado: State, turno: Quien<T>, ayuda: String? = null, losDemasLeen: String? = null, aLaVista: Documento<T>? = null, puedeQuedarseAbiertoPorque: String? = null, botones: BloqueDeEstado<T>.() -> Unit) {
        val nuevo = EstadoDelGuion(guion, estado, turno, TextosDelEstado(ayuda, losDemasLeen, aLaVista), puedeQuedarseAbiertoPorque)
        BloqueDeEstado(guion, nuevo).botones()
        guion.escribe(nuevo)
    }

    /** Botones de más en un estado que pone el marco: la entrada, la verificación o el que espera a que alguien firme en pantalla. En la entrada solo salen si la solicitud ya se había presentado y se ha devuelto: antes está «Borrar el expediente». */
    protected fun masBotonesEn(estado: State, botones: BloqueDeEstado<T>.() -> Unit) {
        guion.anyadeBotonesEn(estado) { BloqueDeEstado(guion, it).botones() }
    }

    /** Optativo: lo que se lee en un estado final. [muestra] son campos que ha de ver el interesado, como el motivo del rechazo. */
    protected fun final(estado: State, texto: String, aLaVista: Documento<T>? = null, vararg muestra: KFunction1<T, *>) {
        guion.escribeElFinal(EstadoDelGuion(guion, estado, null, TextosDelEstado(null, texto, aLaVista, muestra.toList<KFunction<*>>())))
    }

    /****************************************************************************/
    /************************* Lo que llaman las fases **************************/
    /****************************************************************************/

    @Throws(BusinessException::class)
    fun alta(contexto: InitialEventContext<T>) = EjecucionDelTramite(guion).alta(contexto)

    @Throws(BusinessException::class)
    fun atiende(fase: String, evento: String, expediente: T, original: T, eventContext: EventContext) = EjecucionDelTramite(guion).atiende(fase, evento, expediente, original, eventContext)

    /** Lo llama el subsistema de firmas a través de la clase de la fase que espera la firma. */
    fun recibeLaFirma(tareaFirma: TareaFirma, callBackData: Any) = EjecucionDelTramite(guion).recibeLaFirma(tareaFirma, callBackData)

    fun reglas(fase: String, estado: String, evento: String) = EjecucionDelTramite(guion).reglas(fase, estado, evento)
}

package com.educaflow.tramites.marco

import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.Phone
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.ResultadoVerificacion
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.TipoExpedienteStates
import kotlin.reflect.KFunction1

/** De un trámite que pide alguien. Las fases ENTRADA y VERIFICACION son iguales en todos: se dicen con [entrada] y [verificacion]. */
abstract class GuionConSolicitud<T : ExpedienteResoluble>(modelo: Class<T>, states: TipoExpedienteStates, enPapel: Boolean, enRepresentacion: Boolean) : Guion<T>(modelo, states, enPapel, enRepresentacion) {

    private val escaneado = if (enPapel) checkNotNull(comun("ENTRADA", "PENDIENTE_DOCUMENTO_ESCANEADO")) { "Con enPapel = true falta el estado PENDIENTE_DOCUMENTO_ESCANEADO en la fase ENTRADA" } else null
    private val entradaDeDatos = checkNotNull(comun("ENTRADA", "ENTRADA_DATOS")) { "Falta el estado ENTRADA_DATOS en la fase ENTRADA" }
    private val presentacion = checkNotNull(comun("ENTRADA", "PENDIENTE_PRESENTACION")) { "Falta el estado PENDIENTE_PRESENTACION en la fase ENTRADA" }

    private val sinRegistrar = Condicion<T>("todavía no se ha registrado", null) { yaSeRegistro.seCumple(it) == false }

    override fun primero(expediente: T): State = if (esEnPapel(expediente)) checkNotNull(escaneado) else entradaDeDatos

    override fun primeros(): List<State> = listOfNotNull(entradaDeDatos, escaneado)

    override val sinPresentar get() = primeros().toSet() + presentacion

    private fun comun(fase: String, estado: String): State? = states.getState(fase, estado).orElse(null)

    /**
     * La fase ENTRADA entera: se teclean los datos que dice [pide], se firma la solicitud y se registra. En papel se adjunta antes el escaneado, firmado a mano.
     *
     * Devuelve la solicitud, para enseñarla después con `aLaVista`. [anexos] se registran con ella; [detras] va dentro del mismo PDF.
     *
     * [nadieMasPuede]: si una solicitud devuelta no se corrige, por qué se acepta que se quede abierta para siempre. Lo normal es que la oficina tenga un botón para cerrarla.
     */
    protected fun entrada(plantilla: String, hueco: String = "firmaSolicitante", anexos: List<KFunction1<T, MetaFile?>> = emptyList(), detras: KFunction1<T, MetaFile?>? = null, ayuda: String? = null, mientras: String? = null, nadieMasPuede: String? = null, pide: Pide<T>.() -> Unit, alPresentarla: Salidas<T>.() -> Destino<T>): Documento<T> {
        nadieMasPuedeCorregirla = nadieMasPuede
        val solicitud = documentoDeEntrada(ExpedienteResoluble::getPdfSolicitud, "la solicitud", plantilla) {
            firmaQuienLoEmite(hueco, espera = presentacion)
            this.anexos = anexos
            this.detras = detras
            alCompletarse(alPresentarla)
        }
        escaneado?.let { adjuntarEscaneado(it) }
        val textos = Textos<T>(ayuda, mientras ?: "La solicitud todavía no se ha presentado: falta que se completen o corrijan los datos", null, emptyList(), "Copie los datos de la solicitud entregada en papel que ha adjuntado escaneada. Al presentarla se registrará su entrada")
        escribe(Estado(this, entradaDeDatos, Quien.SOLICITANTE, textos)) {
            boton("DELETE", "Borrar el expediente", confirma = "Se va a eliminar el expediente y no podrá recuperarlo", soloSi = sinRegistrar) { borra() }
            escaneado?.let { boton(BACK, "Atrás", soloSi = sePresentoEnPapel) { vaA(it) } }
            boton("GUARDAR_DATOS", "Siguiente", panel = "Datos de la solicitud") {
                pide {
                    if (enRepresentacion) {
                        solicitanteEnRepresentacion()
                    }
                    pide()
                }
                emite(solicitud)
            }
            boton("GUARDAR_DATOS").enPapel = "Presentar la solicitud" to "Va a presentar la solicitud entregada en papel. Una vez presentada no podrá modificarla"
        }
        return solicitud
    }

    private fun adjuntarEscaneado(estado: State) = en(estado, Quien.SOLICITANTE, "Adjunte escaneada en PDF la solicitud que ha entregado firmada la persona que la presenta. En el paso siguiente copiará sus datos", "La solicitud todavía no se ha presentado: falta adjuntar escaneada la que se entregó en papel") {
        boton("DELETE", "Borrar el expediente", confirma = "Se va a eliminar el expediente y no podrá recuperarlo", soloSi = sinRegistrar) { borra() }
        boton("CONTINUAR", "Siguiente") {
            pide { adjunto(ExpedienteResoluble::getPdfSolicitudFirmada) }
            prepara { it.fechaHoraPdfSolicitudFirmada = it.pdfSolicitudFirmada.createdOn }
            vaA(entradaDeDatos)
        }
    }

    /** El estado PENDIENTE_VERIFICACION: se da por buena la solicitud ([siEsCorrecta]) o se devuelve para subsanar. [ademas] son otros botones del mismo estado. */
    protected fun verificacion(aLaVista: Documento<T>, turno: Quien<T> = Quien.UNIDAD_TRAMITADORA, ayuda: String? = null, mientras: String? = null, ademas: Estado<T>.() -> Unit = {}, siEsCorrecta: Accion<T>.() -> Destino<T>) {
        en(checkNotNull(comun("VERIFICACION", "PENDIENTE_VERIFICACION")) { "Falta el estado PENDIENTE_VERIFICACION en la fase VERIFICACION" }, turno, ayuda, mientras ?: "La solicitud está pendiente de que el centro la verifique", aLaVista) {
            boton("VERIFICAR", "Siguiente", panel = "Verificación de la solicitud") {
                prepara { it.fechaVerificacion = hoy() }
                decide(ExpedienteResoluble::getResultadoVerificacion) {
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
    protected fun Salidas<T>.pideSubsanar(porque: KFunction1<T, String?>): Destino<T> {
        val corregir = devuelve(entradaDeDatos, porque)
        return if (escaneado == null) corregir else si(sePresentoEnPapel, devuelve(escaneado, porque), corregir)
    }

    /** Un botón DESISTIR para quien presentó la solicitud en cada estado de [desde]. */
    protected fun puedeDesistir(desistimiento: Documento<T>, vararg desde: State) = desde.forEach { estado ->
        en(estado) {
            boton("DESISTIR", "Desistir de la solicitud", confirma = "Va a desistir de su solicitud. Tendrá que firmarlo en el paso siguiente", quien = Quien.SOLICITANTE) { emite(desistimiento) }
        }
    }

    private fun Pide<T>.solicitanteEnRepresentacion() = solicitante {
        opcional(Persona::getEmail, MaxLength(255))
        opcional(Persona::getTelefono, Phone())
    }
}

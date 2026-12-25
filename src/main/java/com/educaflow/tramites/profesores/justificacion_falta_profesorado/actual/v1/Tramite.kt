package com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1

import com.educaflow.base.infrastructure.validation.rules.GreaterThan
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MinLength
import com.educaflow.base.infrastructure.validation.rules.NoAllUpperCase
import com.educaflow.base.infrastructure.validation.rules.PastOrToday
import com.educaflow.base.infrastructure.validation.rules.Phone
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.MotivoFaltaJustificacionFaltaProfesoradoV1
import com.educaflow.subsystem.expedientes.db.TipoResolucionJustificacionFaltaProfesoradoV1
import com.educaflow.tramites.marco.GuionConSolicitud
import com.educaflow.tramites.marco.NoHaceMasDe
import com.educaflow.tramites.marco.PDF_O_FOTO
import com.educaflow.tramites.marco.Quien
import com.educaflow.tramites.marco.cuando
import com.educaflow.subsystem.expedientes.db.JustificacionFaltaProfesoradoV1 as Expediente
import com.educaflow.tramites.profesores.justificacion_falta_profesorado.actual.v1.JustificacionFaltaProfesoradoV1Util as util

object Tramite : GuionConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, enPapel = true, enRepresentacion = false) {

    init {
        datos("datos-profesor", "datos-falta", "justificante")

        val resolucion = documentoDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", TipoDocumentoPdf.RESOLUCION.fileName) {
            firmaConCertificado(CargoCodigo.DIRECTOR, hueco = "firmaDirector")
            conAnexos(Expediente::getJustificante)
            alCompletarse {
                segun(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionJustificacionFaltaProfesoradoV1.ACEPTAR -> vaA(States.Resolucion.ACEPTADO)
                        TipoResolucionJustificacionFaltaProfesoradoV1.RECHAZAR -> vaA(States.Resolucion.RECHAZADO)
                        TipoResolucionJustificacionFaltaProfesoradoV1.DEVOLVER -> noPuedeSer()
                    }
                }
            }
        }

        val solicitud = entrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            mientras = "La solicitud está pendiente de que el profesor complete o corrija los datos y la presente",
            nadieMasPuede = "este trámite nunca ha tenido un botón para cerrar lo que el profesor no corrige",
            anexos = listOf(Expediente::getJustificante),
            detras = Expediente::getJustificante,
            pide = {
                interesado {
                    opcional(Persona::getEmail, MaxLength(255))
                    opcional(Persona::getTelefono, Phone())
                }
                campo(Expediente::getTipoJornadaFalta)
                campo(Expediente::getFechaInicio, NoHaceMasDe(dias = 7), PastOrToday())
                soloSi(cuando("faltó varios días", util::necesitaFechaFin)) { campo(Expediente::getFechaFin, GreaterThan(Expediente::getFechaInicio), PastOrToday()) }
                soloSi(cuando("empezó a faltar a una hora", util::necesitaHoraInicio)) { campo(Expediente::getHoraInicio) }
                soloSi(cuando("volvió a una hora", util::necesitaHoraFin)) { campo(Expediente::getHoraFin, GreaterThan(Expediente::getHoraInicio)) }
                campo(Expediente::getMotivoFalta)
                soloSi(cuando(Expediente::getMotivoFalta, MotivoFaltaJustificacionFaltaProfesoradoV1.OTROS)) { campo(Expediente::getOtroMotivo, NoAllUpperCase(), MinLength(5), MaxLength(100)) }
                adjunto(Expediente::getJustificante, PDF_O_FOTO, maximoMB = 5, obligatorio = cuando("no es una enfermedad común de un solo día", util::necesitaJustificante))
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) },
        )

        verificacion(aLaVista = solicitud, ayuda = "Compruebe los datos de la solicitud y el justificante. Si hay algún error, pida al profesor que lo subsane; si está correcta, pasará a la dirección del centro para que la resuelva", mientras = "La solicitud está pendiente de que la jefatura de estudios la verifique", siEsCorrecta = { vaA(States.Resolucion.PENDIENTE_RESOLUCION) })

        en(States.Resolucion.PENDIENTE_RESOLUCION, turno = Quien.DIRECTOR, mientras = "La solicitud está pendiente de que la dirección del centro la resuelva", aLaVista = solicitud) {
            boton("RESOLVER", "Resolver el expediente", panel = "Resolver expediente", confirma = "Si acepta o rechaza, se firmará la resolución con el certificado del director y se le notificará al profesor") {
                decide(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionJustificacionFaltaProfesoradoV1.ACEPTAR -> emite(resolucion)
                        TipoResolucionJustificacionFaltaProfesoradoV1.RECHAZAR -> {
                            pide { texto(Expediente::getMotivoRechazo, minimo = 0) }
                            emite(resolucion)
                        }
                        TipoResolucionJustificacionFaltaProfesoradoV1.DEVOLVER -> {
                            pide { texto(Expediente::getMotivoDevolucion, minimo = 0) }
                            devuelve(States.Verificacion.PENDIENTE_VERIFICACION, porque = Expediente::getMotivoDevolucion)
                        }
                    }
                }
            }
        }

        final(States.Resolucion.ACEPTADO, "El expediente está cerrado: la falta ha sido justificada", resolucion, Expediente::getTipoResolucion)
        final(States.Resolucion.RECHAZADO, "El expediente está cerrado: la falta no ha sido justificada", resolucion, Expediente::getTipoResolucion, Expediente::getMotivoRechazo)
    }
}

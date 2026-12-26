package com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1

import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MinLength
import com.educaflow.base.infrastructure.validation.rules.Nia
import com.educaflow.base.infrastructure.validation.rules.Phone
import com.educaflow.base.infrastructure.validation.rules.PostalCode
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1 as Expediente
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.TipoResolucionAnulacionMatriculaCicloFormativoV1
import com.educaflow.tramites.marco.TramiteConSolicitud
import com.educaflow.tramites.marco.vocabulario.Quien

object Tramite : TramiteConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, admitePapel = true, admiteRepresentacion = true) {

    init {
        panelesDeDatos("datos-alumno", "matricula")

        alCrear {
            val curso = it.centro.curso ?: 0
            if (curso == 0) {
                rechaza("El centro no tiene configurado el curso académico")
            }
            it.cursoAcademico = "$curso/${curso + 1}"
        }

        val resolucion = documentoConRegistroDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", TipoDocumentoPdf.RESOLUCION.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_SECRETARIO)
            firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_DIRECTOR)
            alCompletarse {
                segun(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR -> vaA(States.Cierre.ACEPTADA)
                        TipoResolucionAnulacionMatriculaCicloFormativoV1.RECHAZAR -> vaA(States.Cierre.RECHAZADA)
                    }
                }
            }
        }

        val solicitud = faseDeEntrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            ayuda = "Para presentar la solicitud necesitará firmarla con su certificado digital desde este mismo ordenador",
            losDemasLeen = "La solicitud todavía no se ha presentado: está pendiente de que el alumno complete o corrija los datos",
            puedeQuedarseAbiertoPorque = "este trámite nunca ha tenido un botón para cerrar lo que el alumno no corrige",
            pide = {
                interesado {
                    campo(Persona::getNia, Nia())
                    campo(Persona::getDireccion, MinLength(5), MaxLength(150))
                    campo(Persona::getTelefono, Phone())
                    campo(Persona::getMunicipio)
                    campo(Persona::getCp, PostalCode())
                }
                campo(Expediente::getCiclo).cumple("Ya tiene una solicitud de anulación en curso para este ciclo") { _, expediente -> AnulacionMatriculaCicloFormativoV1Util.sinOtraSolicitudEnCursoParaElMismoCiclo(expediente) }
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) },
        )

        estadoDeVerificacion(aLaVista = solicitud, ayuda = "Compruebe los datos de la solicitud. Si hay algún error, pida al alumno que lo subsane; si está correcta, en el paso siguiente aceptará o rechazará la anulación", losDemasLeen = "La solicitud está pendiente de que la secretaría del centro la verifique", siEsCorrecta = { vaA(States.Resolucion.PENDIENTE_RESOLUCION) })

        en(States.Resolucion.PENDIENTE_RESOLUCION, turno = Quien.UNIDAD_TRAMITADORA, ayuda = "Acepte o rechace la anulación. Se generará la resolución y se le pondrá a firmar al secretario y después al director del centro en su bandeja de firmas", losDemasLeen = "La solicitud está pendiente de que la secretaría del centro la resuelva", aLaVista = solicitud) {
            boton("BACK", "Atrás") { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
            boton("RESOLVER", "Enviar a la firma", confirma = "Va a generar la resolución y a enviarla a la firma del secretario y del director del centro", tituloDelPanel = "Resolución de la solicitud") {
                pideYDecide(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR -> emite(resolucion)
                        TipoResolucionAnulacionMatriculaCicloFormativoV1.RECHAZAR -> {
                            pide { texto(Expediente::getMotivoRechazo) }
                            emite(resolucion)
                        }
                    }
                }
            }
        }

        final(States.Cierre.ACEPTADA, "El expediente está cerrado: la anulación ha sido aceptada y surte efecto desde la fecha de presentación", aLaVista = resolucion)
        final(States.Cierre.RECHAZADA, "El expediente está cerrado: la anulación ha sido rechazada", resolucion, Expediente::getMotivoRechazo)
    }
}

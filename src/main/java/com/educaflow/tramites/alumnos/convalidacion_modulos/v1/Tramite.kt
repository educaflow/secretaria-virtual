package com.educaflow.tramites.alumnos.convalidacion_modulos.v1

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.expedientes.db.ConvalidacionModulosV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.SentidoConvalidacionModulosV1
import com.educaflow.subsystem.expedientes.db.TipoResolucionConvalidacionModulosV1
import com.educaflow.tramites.marco.Aviso
import com.educaflow.tramites.marco.Estado
import com.educaflow.tramites.marco.GuionConSolicitud
import com.educaflow.tramites.marco.PDF_O_FOTO
import com.educaflow.tramites.marco.Quien
import com.educaflow.tramites.marco.nunca
import com.educaflow.subsystem.expedientes.db.ConvalidacionModulosV1 as Expediente

object Tramite : GuionConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, enPapel = true, enRepresentacion = true) {

    init {
        datos("solicitanteinteresada.persona-interesada")

        val informante = persona(Expediente::getInformante, "el profesor que informa", tipo = TipoUsuarioCodigo.PROFESOR)

        val inadmision = documentoDeSalida(Expediente::getPdfInadmision, "la inadmisión", TipoDocumentoPdf.INADMISION.fileName) {
            firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = "firmaDirector", espera = States.Verificacion.PENDIENTE_FIRMA_INADMISION)
            alCompletarse { vaA(States.Resolucion.INADMITIDA) }
        }

        val resolucion = documentoDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", TipoDocumentoPdf.RESOLUCION.fileName) {
            firmaConCertificado(CargoCodigo.DIRECTOR, hueco = "firmaDirector")
            alCompletarse {
                segun(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionConvalidacionModulosV1.ESTIMAR -> vaA(States.Resolucion.ESTIMADA)
                        TipoResolucionConvalidacionModulosV1.DESESTIMAR -> vaA(States.Resolucion.DESESTIMADA)
                        TipoResolucionConvalidacionModulosV1.REMITIR -> noPuedeSer()
                    }
                }
            }
        }

        val oficio = documentoDeSalida(Expediente::getPdfOficio, "el oficio de remisión", TipoDocumentoPdf.OFICIO.fileName) {
            firmaConCertificado(CargoCodigo.DIRECTOR, hueco = "firmaDirector")
            conAnexos(ExpedienteResoluble::getPdfSolicitudFirmada, Expediente::getCertificadoEstudios, Expediente::getProgramas)
            noSeLeManda("va dirigido al organismo competente")
            alCompletarse { vaA(States.Instruccion.PENDIENTE_ORGANISMO, avisando = Aviso("Su solicitud la resuelve otro organismo", "La convalidación que pide es competencia de otro organismo y le hemos enviado su solicitud. Le avisaremos cuando responda.")) }
        }

        val respuesta = documentoRecibido(Expediente::getRespuestaOrganismo, "la respuesta del organismo") {
            alCompletarse {
                segun(Expediente::getSentidoOrganismo) {
                    when (it) {
                        SentidoConvalidacionModulosV1.FAVORABLE -> vaA(States.Resolucion.ESTIMADA)
                        SentidoConvalidacionModulosV1.DESFAVORABLE -> vaA(States.Resolucion.DESESTIMADA)
                    }
                }
            }
        }

        val solicitud = entrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            anexos = listOf(Expediente::getCertificadoEstudios, Expediente::getProgramas),
            pide = {
                interesadoConSuContacto()
                texto(Expediente::getModulos)
                adjunto(Expediente::getCertificadoEstudios, PDF_O_FOTO)
                adjunto(Expediente::getProgramas, PDF_O_FOTO, obligatorio = nunca)
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) },
        )

        verificacion(aLaVista = solicitud, ademas = {
            boton("INADMITIR", "Inadmitir", confirma = "Se generará la inadmisión y la firmará el director") {
                pide { texto(Expediente::getMotivoInadmision) }
                emite(inadmision)
            }
            sePuedeDesistir()
        }) {
            pide { elige(informante) }
            vaA(States.Instruccion.PENDIENTE_INFORME)
        }

        en(States.Instruccion.PENDIENTE_INFORME, turno = informante, ayuda = "Informe sobre si procede la convalidación", mientras = "Un profesor está informando sobre la solicitud", aLaVista = solicitud) {
            boton("INFORMAR", "Enviar el informe") {
                pide {
                    campo(Expediente::getSentidoInforme)
                    texto(Expediente::getTextoInforme)
                }
                vaA(States.Resolucion.PENDIENTE_RESOLUCION)
            }
            seLePuedeCambiar(quien = Quien.JEFATURA_ESTUDIOS)
            sePuedeDesistir()
        }

        en(States.Resolucion.PENDIENTE_RESOLUCION, turno = Quien.DIRECTOR, mientras = "La solicitud está pendiente de resolución", aLaVista = solicitud) {
            boton("RESOLVER", "Resolver", confirma = "El documento se firmará con el certificado del director") {
                decide(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionConvalidacionModulosV1.ESTIMAR -> emite(resolucion)
                        TipoResolucionConvalidacionModulosV1.DESESTIMAR -> {
                            pide { texto(Expediente::getMotivoDesestimacion) }
                            emite(resolucion)
                        }
                        TipoResolucionConvalidacionModulosV1.REMITIR -> emite(oficio)
                    }
                }
            }
            sePuedeDesistir()
        }

        en(States.Instruccion.PENDIENTE_ORGANISMO, turno = Quien.JEFATURA_ESTUDIOS, ayuda = "Cuando llegue la respuesta del organismo, incorpórela", mientras = "Se está esperando la respuesta de otro organismo", aLaVista = oficio) {
            boton("INCORPORAR_RESPUESTA", "Incorporar la respuesta") {
                pide {
                    campo(Expediente::getSentidoOrganismo)
                    adjunto(Expediente::getRespuestaOrganismo)
                }
                emite(respuesta)
            }
            sePuedeDesistir()
        }

        listOf(States.Entrada.ENTRADA_DATOS, States.Entrada.PENDIENTE_DOCUMENTO_ESCANEADO, States.Entrada.PENDIENTE_PRESENTACION).forEach { devuelta ->
            en(devuelta) {
                boton("DAR_POR_DESISTIDA", "Cerrar sin corregir", confirma = "La solicitud se devolvió para corregirla y no se ha corregido: el expediente se cerrará", quien = Quien.UNIDAD_TRAMITADORA) {
                    cierraSinDocumento(States.Resolucion.DESISTIDA, "no ha corregido la solicitud", avisando = Aviso("Se ha cerrado su solicitud", "Su solicitud se le devolvió para que la corrigiera y no lo ha hecho, así que se ha cerrado."))
                }
            }
        }

        final(States.Resolucion.ESTIMADA, "Se ha estimado la convalidación")
        final(States.Resolucion.DESESTIMADA, "Se ha desestimado la convalidación")
        final(States.Resolucion.INADMITIDA, "La solicitud se ha inadmitido", aLaVista = inadmision)
        final(States.Resolucion.DESISTIDA, "El interesado ha desistido de su solicitud")
    }

    private fun Estado<Expediente>.sePuedeDesistir() = boton("DESISTIR", "Desistir de la solicitud", confirma = "Va a desistir de su solicitud y el expediente se cerrará", quien = Quien.SOLICITANTE) { cierraSinDocumento(States.Resolucion.DESISTIDA, "basta con que lo pida en la aplicación") }
}

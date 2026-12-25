package com.educaflow.tramites.alumnos.exencion_formacion_empresa.v1

import com.educaflow.base.infrastructure.validation.rules.GreaterThan
import com.educaflow.base.infrastructure.validation.rules.LessThan
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.base.infrastructure.validation.rules.PastOrToday
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.ResultadoComprobacionExencionFormacionEmpresaV1
import com.educaflow.subsystem.expedientes.db.TipoResolucionExencionFormacionEmpresaV1
import com.educaflow.tramites.marco.Aviso
import com.educaflow.tramites.marco.GuionConSolicitud
import com.educaflow.tramites.marco.Quien
import com.educaflow.tramites.marco.cuando
import com.educaflow.tramites.marco.cuandoNo
import com.educaflow.subsystem.expedientes.db.ExencionFormacionEmpresaV1 as Expediente

object Tramite : GuionConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, enPapel = false, enRepresentacion = false) {

    init {
        datos("ciclo")

        val tutor = persona(Expediente::getTutor, "el profesor que informa", tipo = TipoUsuarioCodigo.PROFESOR)

        val inadmision = documentoDeSalida(Expediente::getPdfInadmision, "la inadmisión", TipoDocumentoPdf.INADMISION.fileName) {
            firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = "firmaDirector", espera = States.Verificacion.PENDIENTE_FIRMA_INADMISION)
            alCompletarse { vaA(States.Cierre.INADMITIDA) }
        }

        val informe = documentoInterno(Expediente::getPdfInforme, "el informe", TipoDocumentoPdf.INFORME.fileName) {
            firmaQuienLoEmite(hueco = "firmaTutor", espera = States.Informe.PENDIENTE_FIRMA_INFORME, evento = "FIRMAR_INFORME")
            alCompletarse { vaA(States.Resolucion.PENDIENTE_RESOLUCION) }
        }

        val resolucion = documentoDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", TipoDocumentoPdf.RESOLUCION.fileName) {
            firmaConCertificado(CargoCodigo.DIRECTOR, hueco = "firmaDirector")
            alCompletarse {
                segun(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionExencionFormacionEmpresaV1.TOTAL -> vaA(States.Cierre.EXENCION_TOTAL)
                        TipoResolucionExencionFormacionEmpresaV1.PARCIAL -> vaA(States.Cierre.EXENCION_PARCIAL)
                        TipoResolucionExencionFormacionEmpresaV1.DENEGADA -> vaA(States.Cierre.DENEGADA)
                    }
                }
            }
        }

        val desistimiento = documentoDeEntrada(Expediente::getPdfDesistimiento, "el desistimiento", TipoDocumentoPdf.DESISTIMIENTO.fileName) {
            firmaQuienLoEmite(hueco = "firmaInteresado", espera = States.Desistimiento.PENDIENTE_FIRMA_DESISTIMIENTO, evento = "FIRMAR_DESISTIMIENTO")
            alCompletarse { vaA(States.Cierre.DESISTIDA) }
        }

        val solicitud = entrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            anexos = listOf(Expediente::getVidaLaboral, Expediente::getContrato, Expediente::getAltaAutonomos),
            pide = {
                campo(Expediente::getCiclo)
                campo(Expediente::getTipoExencionSolicitada)
                campo(Expediente::getNombreEmpresa, MaxLength(255))
                campo(Expediente::getFechaInicio)
                campo(Expediente::getFechaFin, GreaterThan(Expediente::getFechaInicio), PastOrToday())
                campo(Expediente::getHorasTrabajadas, MinValue(1))
                adjunto(Expediente::getVidaLaboral)
                campo(Expediente::getEsAutonomo)
                adjunto(Expediente::getContrato, obligatorio = cuandoNo(Expediente::getEsAutonomo))
                soloSi(cuando(Expediente::getEsAutonomo)) { adjunto(Expediente::getAltaAutonomos) }
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) },
        )

        en(States.Verificacion.PENDIENTE_VERIFICACION, turno = Quien.UNIDAD_TRAMITADORA, mientras = "La secretaría está comprobando la documentación", aLaVista = solicitud) {
            boton("VERIFICAR", "Siguiente") {
                decide(Expediente::getResultadoComprobacion) {
                    when (it) {
                        ResultadoComprobacionExencionFormacionEmpresaV1.CORRECTA -> {
                            pide { elige(tutor) }
                            vaA(States.Informe.PENDIENTE_INFORME)
                        }
                        ResultadoComprobacionExencionFormacionEmpresaV1.SUBSANAR -> {
                            pide { texto(ExpedienteResoluble::getTextoSubsanacion) }
                            pideSubsanar(ExpedienteResoluble::getTextoSubsanacion)
                        }
                        ResultadoComprobacionExencionFormacionEmpresaV1.INADMITIR_FUERA_DE_PLAZO, ResultadoComprobacionExencionFormacionEmpresaV1.INADMITIR_NO_MATRICULADO -> {
                            pide { texto(Expediente::getMotivoInadmision) }
                            emite(inadmision)
                        }
                    }
                }
            }
        }

        en(States.Informe.PENDIENTE_INFORME, turno = tutor, ayuda = "Informe sobre si procede la exención. En el paso siguiente lo firmará", mientras = "Un profesor está informando sobre la solicitud", aLaVista = solicitud) {
            boton("EMITIR_INFORME", "Siguiente") {
                pide {
                    campo(Expediente::getSentidoInforme)
                    texto(Expediente::getExplicacionInforme)
                }
                emite(informe)
            }
            seLePuedeCambiar()
        }

        en(States.Resolucion.PENDIENTE_RESOLUCION, turno = Quien.DIRECTOR, mientras = "La dirección está resolviendo la solicitud", aLaVista = informe) {
            boton("DEVOLVER_INFORME", "Devolver al profesor") {
                pide { texto(Expediente::getAclaracionInforme) }
                devuelve(States.Informe.PENDIENTE_INFORME, porque = Expediente::getAclaracionInforme)
            }
            boton("RESOLVER", "Resolver", confirma = "La resolución se firmará ahora con el certificado del director y se le notificará al alumno") {
                decide(Expediente::getTipoResolucion) {
                    when (it) {
                        TipoResolucionExencionFormacionEmpresaV1.TOTAL -> emite(resolucion)
                        TipoResolucionExencionFormacionEmpresaV1.PARCIAL -> {
                            pide { campo(Expediente::getHorasEximidas, MinValue(1), LessThan(Expediente::getHorasTrabajadas)) }
                            emite(resolucion)
                        }
                        TipoResolucionExencionFormacionEmpresaV1.DENEGADA -> {
                            pide { texto(Expediente::getMotivoDenegacion) }
                            emite(resolucion)
                        }
                    }
                }
            }
        }

        puedeDesistir(desistimiento, States.Verificacion.PENDIENTE_VERIFICACION, States.Informe.PENDIENTE_INFORME, States.Informe.PENDIENTE_FIRMA_INFORME)

        listOf(States.Entrada.ENTRADA_DATOS, States.Entrada.PENDIENTE_PRESENTACION).forEach { devuelta ->
            en(devuelta) {
                boton("DAR_POR_DESISTIDA", "Cerrar sin corregir", confirma = "La solicitud se devolvió para corregirla y no se ha corregido: el expediente se cerrará", quien = Quien.UNIDAD_TRAMITADORA) {
                    cierraSinDocumento(States.Cierre.DESISTIDA, "no ha corregido la solicitud", avisando = Aviso("Se ha cerrado su solicitud", "Su solicitud de exención se le devolvió para que la corrigiera y no lo ha hecho, así que se ha cerrado."))
                }
            }
        }

        final(States.Cierre.EXENCION_TOTAL, "Se ha concedido la exención total", aLaVista = resolucion)
        final(States.Cierre.EXENCION_PARCIAL, "Se ha concedido la exención parcial", resolucion, Expediente::getHorasEximidas)
        final(States.Cierre.DENEGADA, "Se ha denegado la exención", resolucion, Expediente::getMotivoDenegacion)
        final(States.Cierre.INADMITIDA, "La solicitud se ha inadmitido", inadmision, Expediente::getMotivoInadmision)
        final(States.Cierre.DESISTIDA, "El alumno ha desistido de su solicitud o no la ha corregido", aLaVista = desistimiento)
    }
}

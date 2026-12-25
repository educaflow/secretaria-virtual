package com.educaflow.tramites.marco.prueba

import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.common.db.Persona
import com.educaflow.subsystem.common.db.TipoUsuarioCodigo
import com.educaflow.tramites.marco.Aviso
import com.educaflow.tramites.marco.GuionConSolicitud
import com.educaflow.tramites.marco.NoHaceMasDe
import com.educaflow.tramites.marco.Quien
import com.educaflow.tramites.marco.cuando
import com.educaflow.tramites.marco.hoy
import com.educaflow.tramites.marco.nunca
import com.educaflow.tramites.marco.prueba.Ayuda.Decision
import com.educaflow.tramites.marco.prueba.Ayuda.Forma
import java.math.BigDecimal

/**
 * Un trámite inventado, una ayuda para comprar material, que usa cada pieza del marco al menos una vez. No está en la aplicación.
 *
 * Con él se prueba el marco en el servidor: lo que tiene que pasar está escrito a mano en ServidorTest y PantallaDePruebaTest, sin preguntárselo al marco.
 */
object Tramite : GuionConSolicitud<Ayuda>(Ayuda::class.java, States, enPapel = true, enRepresentacion = true) {

    private val tutor = persona(Ayuda::getTutor, "el tutor", tipo = TipoUsuarioCodigo.PROFESOR)
    private val instructor = persona(Ayuda::getInstructor, "el instructor", tipo = TipoUsuarioCodigo.PROFESOR)

    init {
        datos("quien-es")

        alCrear { it.name = "Ayuda de ${it.personaSolicitante.nombre}" }

        val informe = documentoInterno(Ayuda::getPdfInforme, "el informe", "informe.xml") {
            firmaQuienLoEmite(hueco = "firmaTutor", espera = States.FIRMA_TUTOR, evento = "FIRMAR_INFORME")
            firmaEnBandeja(instructor, hueco = "firmaInstructor", espera = States.FIRMA_INSTRUCTOR)
            alCompletarse { vaA(States.RESOLUCION) }
        }

        val resolucion = documentoDeSalida(Ayuda::getPdfResolucion, "la resolución", "resolucion.xml") {
            firmaQuienLoEmite(hueco = "firmaJefatura", espera = States.FIRMA_JEFATURA, evento = "FIRMAR_RESOLUCION")
            firmaEnBandeja(CargoCodigo.SECRETARIO, hueco = "firmaSecretario", espera = States.FIRMA_SECRETARIO, soloSi = cuando(Ayuda::getDecision, Decision.CONCEDER))
            firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = "firmaDirector", espera = States.FIRMA_DIRECTOR)
            conAnexos(Ayuda::getPresupuesto)
            alCompletarse {
                segun(Ayuda::getDecision) {
                    when (it) {
                        Decision.CONCEDER -> vaA(States.FACTURA)
                        Decision.DENEGAR -> vaA(States.DENEGADA)
                        Decision.DEVOLVER -> noPuedeSer()
                    }
                }
            }
        }

        val certificado = documentoDeSalida(Ayuda::getPdfCertificado, "el certificado", "certificado.xml") {
            firmaConCertificado(CargoCodigo.SECRETARIO, hueco = "firmaSecretario")
            noSeLeManda("lo recoge en ventanilla")
            alCompletarse { vaA(States.CONCEDIDA) }
        }

        val respuesta = documentoRecibido(Ayuda::getRespuesta, "la respuesta del organismo") {
            alCompletarse { emite(certificado) }
        }

        val factura = documentoDeEntrada(Ayuda::getPdfFactura, "la factura", fichero = Ayuda::getFactura) {
            noLoFirmaNadie("es de la tienda")
            alCompletarse { vaA(States.ORGANISMO) }
        }

        val solicitud = entrada(
            plantilla = "solicitud.xml",
            anexos = listOf(Ayuda::getPresupuesto),
            pide = {
                interesado { opcional(Persona::getEmail) }
                campo(Ayuda::getUrgente)
                soloSi(cuando(Ayuda::getUrgente)) { texto(Ayuda::getMotivoUrgencia) }
                campo(Ayuda::getFechaCompra, NoHaceMasDe(dias = 10))
                adjunto(Ayuda::getPresupuesto, obligatorio = nunca)
            },
            alPresentarla = { vaA(States.VERIFICACION) },
        )

        listOf(States.ESCANEADO, States.DATOS, States.PRESENTACION).forEach { devuelta ->
            en(devuelta) { boton("CERRAR_SIN_CORREGIR", "Cerrar por no corregirla", quien = Quien.UNIDAD_TRAMITADORA) { cierraSinDocumento(States.SIN_CORREGIR, "no ha corregido la solicitud") } }
        }

        verificacion(aLaVista = solicitud) {
            pide {
                elige(tutor)
                elige(instructor)
            }
            vaA(States.INFORME)
        }

        en(States.INFORME, turno = tutor, ayuda = "Escriba su opinión", mientras = "El tutor está informando", aLaVista = solicitud) {
            boton("INFORMAR", "Siguiente", panel = "Informe") {
                pide { texto(Ayuda::getOpinion) }
                emite(informe)
            }
            boton("CEDER", "Que lo haga otro") {
                pide { elige(tutor) }
                vaA(States.INFORME)
            }
            seLePuedeCambiar()
        }

        en(States.FIRMA_TUTOR) {
            boton("CAMBIAR_TUTOR", "Cambiar de tutor", quien = Quien.UNIDAD_TRAMITADORA) {
                pide { elige(tutor) }
                vaA(States.INFORME)
            }
        }

        en(States.RESOLUCION, turno = Quien.JEFATURA_ESTUDIOS, ayuda = "Resuelva", mientras = "La jefatura está resolviendo", aLaVista = informe) {
            boton("RESOLVER", "Resolver") {
                decide(Ayuda::getDecision) { decision ->
                    when (decision) {
                        Decision.CONCEDER -> {
                            pide {
                                campo(Ayuda::getImporte, MinValue(BigDecimal.ONE)).cumple("Solo puede tener dos decimales") { it.scale() <= 2 }
                                campo(Ayuda::getForma)
                                campo(Ayuda::getCuenta, obligatorio = cuando(Ayuda::getForma, Forma.TRANSFERENCIA))
                            }
                            prepara { it.fechaConcesion = hoy() }
                            emite(resolucion)
                        }
                        Decision.DENEGAR -> {
                            pide { texto(Ayuda::getMotivoDenegacion) }
                            emite(resolucion)
                        }
                        Decision.DEVOLVER -> {
                            pide { texto(Ayuda::getMotivoDevolucion) }
                            devuelve(States.INFORME, porque = Ayuda::getMotivoDevolucion)
                        }
                    }
                }
            }
        }

        en(States.FACTURA, turno = Quien.SOLICITANTE, ayuda = "Traiga la factura", mientras = "Falta la factura", aLaVista = resolucion) {
            boton("APORTAR_FACTURA", "Presentar la factura") {
                pide { adjunto(Ayuda::getFactura) }
                emite(factura)
            }
            boton("CERRAR_POR_PLAZO", "Cerrar", confirma = "Se cerrará", quien = Quien.UNIDAD_TRAMITADORA, soloSi = cuando("han pasado diez días") { it.fechaConcesion < hoy().minusDays(10) }) {
                cierraSinDocumento(States.SIN_FACTURA, "no ha traído la factura", avisando = Aviso("Ayuda cerrada", "No ha traído la factura."))
            }
        }

        en(States.ORGANISMO, turno = Quien.UNIDAD_TRAMITADORA, aLaVista = factura) {
            boton("INCORPORAR_RESPUESTA", "Incorporar la respuesta") {
                pide { adjunto(Ayuda::getRespuesta) }
                emite(respuesta)
            }
        }

        final(States.DENEGADA, "Se ha denegado", resolucion, Ayuda::getMotivoDenegacion)
    }
}

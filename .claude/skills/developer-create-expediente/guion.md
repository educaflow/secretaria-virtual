# El guion

Un guion completo, para copiar su forma, y lo que se importa.

```kotlin
package com.educaflow.tramites.alumnos.certificado_academico.v1

import com.educaflow.base.infrastructure.validation.rules.PastOrToday
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.ResultadoVerificacion
import com.educaflow.tramites.marco.Aviso
import com.educaflow.tramites.marco.GuionConSolicitud
import com.educaflow.tramites.marco.PDF_O_FOTO
import com.educaflow.tramites.marco.Quien
import com.educaflow.tramites.marco.nunca
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1 as Expediente

object Tramite : GuionConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, enPapel = true, enRepresentacion = true) {

    init {
        datos("solicitanteinteresada.persona-interesada")

        val certificado = documentoDeSalida(Expediente::getPdfCertificado, "el certificado", TipoDocumentoPdf.CERTIFICADO.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, hueco = "firmaSecretario", espera = States.Firma.PENDIENTE_FIRMA_SECRETARIO)
            firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = "firmaDirector", espera = States.Firma.PENDIENTE_VISTO_BUENO_DIRECTOR)
            alCompletarse { vaA(States.Cierre.EMITIDO) }
        }

        val pago = documentoDeEntrada(Expediente::getPdfPago, "el justificante del pago", fichero = Expediente::getJustificantePago) {
            noLoFirmaNadie("es un recibo del banco")
            alCompletarse { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
        }

        entrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            pide = {
                interesadoConSuContacto()
                campo(Expediente::getTipoCertificado)
                texto(Expediente::getFinalidad, obligatorio = nunca)
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_PAGO, avisando = Aviso("Tiene que pagar la tasa", "Pague la tasa del certificado y adjunte el justificante en este mismo expediente de la secretaría virtual.")) },
        )

        en(States.Verificacion.PENDIENTE_PAGO, turno = Quien.SOLICITANTE, ayuda = "Pague la tasa y adjunte aquí el justificante", mientras = "Falta que el interesado pague la tasa") {
            boton("APORTAR_PAGO", "Presentar el pago") {
                pide {
                    campo(Expediente::getFechaPago, PastOrToday())
                    adjunto(Expediente::getJustificantePago, PDF_O_FOTO)
                }
                emite(pago)
            }
            boton("CERRAR_SIN_PAGO", "Cerrar porque no ha pagado", confirma = "El expediente se cerrará y se le avisará al interesado", quien = Quien.UNIDAD_TRAMITADORA) {
                cierraSinDocumento(States.Cierre.SIN_PAGAR, "sin la tasa no hay nada que resolver y puede volver a pedirlo", avisando = Aviso("Se ha cerrado su solicitud de certificado", "No se ha recibido el pago de la tasa. Si todavía necesita el certificado, vuelva a pedirlo en la secretaría virtual."))
            }
        }

        en(States.Verificacion.PENDIENTE_VERIFICACION, turno = Quien.UNIDAD_TRAMITADORA, mientras = "El centro está comprobando el pago", aLaVista = pago) {
            boton("VERIFICAR", "Siguiente") {
                decide(ExpedienteResoluble::getResultadoVerificacion) {
                    when (it) {
                        ResultadoVerificacion.CORRECTO -> emite(certificado)
                        ResultadoVerificacion.SUBSANAR -> {
                            pide { texto(ExpedienteResoluble::getTextoSubsanacion) }
                            devuelve(States.Verificacion.PENDIENTE_PAGO, porque = ExpedienteResoluble::getTextoSubsanacion)
                        }
                    }
                }
            }
        }

        final(States.Cierre.EMITIDO, "El certificado se ha emitido", aLaVista = certificado)
        final(States.Cierre.SIN_PAGAR, "El expediente se cerró porque no se pagó la tasa")
    }
}
```

Además de esos imports: del marco, `com.educaflow.tramites.marco.*` tiene `GuionConSolicitud`, `Quien`, `Aviso`, `cuando`, `cuandoNo`, `siempre`, `nunca`, `PDF_O_FOTO`, `hoy`, `NoHaceMasDe` y `DentroDeAlMenos`; las reglas están en `com.educaflow.base.infrastructure.validation.rules`; `CargoCodigo`, `TipoUsuarioCodigo` y `Persona`, en `com.educaflow.subsystem.common.db`; tus enums y tu entidad, en `com.educaflow.subsystem.expedientes.db`. `States` no se importa.
El orden no importa, salvo que un documento se escribe antes de usarlo.
`Expediente` es el alias de tu entidad. Los campos propios se nombran `Expediente::getX` y los comunes `ExpedienteResoluble::getX`.

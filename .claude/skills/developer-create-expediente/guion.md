# El guion

Un guion completo, para copiar su forma, qué se ejecuta cuándo y lo que se importa.

```kotlin
package com.educaflow.tramites.alumnos.certificado_academico.v1

import com.educaflow.base.infrastructure.validation.rules.PastOrToday
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1.TipoDocumentoPdf
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.ResultadoVerificacion
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.TramiteConSolicitud
import com.educaflow.tramites.marco.vocabulario.PDF_O_FOTO
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.nunca
import com.educaflow.subsystem.expedientes.db.CertificadoAcademicoV1 as Expediente

object Tramite : TramiteConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, admitePapel = true, admiteRepresentacion = true) {

    init {
        panelesDeDatos("solicitanteinteresada.persona-interesada")

        val certificado = documentoConRegistroDeSalida(Expediente::getPdfCertificado, "el certificado", TipoDocumentoPdf.CERTIFICADO.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_SECRETARIO)
            firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.Firma.PENDIENTE_VISTO_BUENO_DIRECTOR)
            alCompletarse { vaA(States.Cierre.EMITIDO) }
        }

        val pago = documentoConRegistroDeEntrada(Expediente::getPdfPago, "el justificante del pago", ficheroSubido = Expediente::getJustificantePago) {
            noLoFirmaNadie("es un recibo del banco")
            alCompletarse { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
        }

        faseDeEntrada(
            plantilla = TipoDocumentoPdf.SOLICITUD.fileName,
            pide = {
                interesadoConSuContacto()
                campo(Expediente::getTipoCertificado)
                texto(Expediente::getFinalidad, obligatorio = nunca)
            },
            alPresentarla = { vaA(States.Verificacion.PENDIENTE_PAGO, avisando = Aviso("Tiene que pagar la tasa", "Pague la tasa del certificado y adjunte el justificante en este mismo expediente de la secretaría virtual.")) },
        )

        en(States.Verificacion.PENDIENTE_PAGO, turno = Quien.SOLICITANTE, ayuda = "Pague la tasa y adjunte aquí el justificante", losDemasLeen = "Falta que el interesado pague la tasa") {
            boton("APORTAR_PAGO", "Presentar el pago") {
                pide {
                    campo(Expediente::getFechaPago, PastOrToday())
                    adjunto(Expediente::getJustificantePago, PDF_O_FOTO)
                }
                emite(pago)
            }
            boton("CERRAR_SIN_PAGO", "Cerrar porque no ha pagado", confirma = "El expediente se cerrará y se le avisará al interesado", loPulsa = Quien.UNIDAD_TRAMITADORA) {
                cierraSinDocumento(States.Cierre.SIN_PAGAR, "sin la tasa no hay nada que resolver y puede volver a pedirlo", avisando = Aviso("Se ha cerrado su solicitud de certificado", "No se ha recibido el pago de la tasa. Si todavía necesita el certificado, vuelva a pedirlo en la secretaría virtual."))
            }
        }

        en(States.Verificacion.PENDIENTE_VERIFICACION, turno = Quien.UNIDAD_TRAMITADORA, losDemasLeen = "El centro está comprobando el pago", aLaVista = pago) {
            boton("VERIFICAR", "Siguiente") {
                pideYDecide(ExpedienteResoluble::getResultadoVerificacion) {
                    when (it) {
                        ResultadoVerificacion.CORRECTO -> emite(certificado)
                        ResultadoVerificacion.SUBSANAR -> {
                            pide { texto(ExpedienteResoluble::getTextoSubsanacion) }
                            devuelveA(States.Verificacion.PENDIENTE_PAGO, motivo = ExpedienteResoluble::getTextoSubsanacion)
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

**Qué se ejecuta cuándo.** Si la función que escribes **recibe el expediente, o lo que alguien ha tecleado en él**, se ejecuta con cada expediente; si no, **una sola vez**, cuando la aplicación lee el trámite, y solo rellena el guion:
- con cada expediente: `prepara { … }`, `alCrear { … }`, `.cumple("mensaje") { … }` y `cuando("en palabras") { … }`;
- una sola vez: `en(…) { }`, `boton(…) { }`, `pide { }`, `documento…(…) { }` y `alCompletarse { }`;
- la excepción: `segun(getter) { … }` y `pideYDecide(getter) { … }`, al leer el trámite y una vez **por cada valor posible**. Ese valor no es el que ha elegido nadie.

De dónde sale cada nombre del marco:
- `com.educaflow.tramites.marco`: solo `TramiteConSolicitud`.
- `com.educaflow.tramites.marco.vocabulario`: `Quien`, `Aviso`, `cuando`, `cuandoNo`, `siempre`, `nunca`, `PDF_O_FOTO`, `hoy`, `NoHaceMasDe` y `DentroDeAlMenos`.
- `com.educaflow.tramites.marco.bloques`: `BloqueDeEstado`, solo si sacas a una función un botón que se repite en varios estados (`private fun BloqueDeEstado<Expediente>.sePuedeDesistir() = boton(…) { … }`). Lo demás que se escribe dentro de unas llaves no se importa.
- `com.educaflow.tramites.marco.guion`: `Documento` y `Destino`, solo si una función tuya los recibe o los devuelve (`private fun BloqueDeEstado<Expediente>.sePuedeRenunciar(renuncia: Documento<Expediente>) = …`). Nada más de ahí: el build falla.

Del resto, las reglas están en `com.educaflow.base.infrastructure.validation.rules`; `CargoCodigo`, `TipoUsuarioCodigo` y `Persona`, en `com.educaflow.subsystem.common.db`; tus enums y tu entidad, en `com.educaflow.subsystem.expedientes.db`. `States` no se importa.
El orden no importa, salvo que un documento se escribe antes de usarlo.
`Expediente` es el alias de tu entidad. Los campos propios se nombran `Expediente::getX` y los comunes `ExpedienteResoluble::getX`.

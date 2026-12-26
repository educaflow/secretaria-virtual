package com.educaflow.tramites.marco

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1 as Expediente
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.TipoResolucionAnulacionMatriculaCicloFormativoV1
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States
import com.educaflow.tramites.marco.guion.BACK
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PDF
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.cuandoNo

/** Lo que no tienen los trámites de la aplicación: firmas que dependen de lo decidido, varios cargos sin perfil propio en el mismo estado y botones de más en los que pone el marco. Usa los estados y los PDF de uno de verdad. */
internal val GuionDeMuchos: Guion<Expediente> = ElGuionDeMuchos(
    firmaElSecretario = cuando(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR),
    firmaElDirector = cuandoNo(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR),
).guion

/** El mismo, con las firmas dichas en palabras: el marco no sabe cuándo se cumplen ni que una es lo contrario de la otra. */
internal val GuionDeMuchosEnPalabras: Guion<Expediente> = ElGuionDeMuchos(
    firmaElSecretario = cuando("se concede") { it.tipoResolucion == TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR },
    firmaElDirector = cuando("no hay nada que conceder") { it.tipoResolucion != TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR },
).guion

private class ElGuionDeMuchos(firmaElSecretario: Condicion<Expediente>, firmaElDirector: Condicion<Expediente>) : TramiteConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, admitePapel = true, admiteRepresentacion = true) {
    init {
        panelesDeDatos("datos-alumno")
        val aceptada = cuando(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR)
        val resolucion = documentoConRegistroDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", Expediente.TipoDocumentoPdf.RESOLUCION.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, recuadroDeFirma = "firmaSecretario", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_SECRETARIO, soloSi = firmaElSecretario)
            firmaEnBandeja(CargoCodigo.DIRECTOR, recuadroDeFirma = "firmaDirector", estadoDeEspera = States.Firma.PENDIENTE_FIRMA_DIRECTOR, soloSi = firmaElDirector)
            alCompletarse { si(aceptada, vaA(States.Cierre.ACEPTADA), vaA(States.Cierre.RECHAZADA)) }
        }
        val solicitud = faseDeEntrada(plantilla = Expediente.TipoDocumentoPdf.SOLICITUD.fileName, pide = { interesado() }, alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) })
        estadoDeVerificacion(aLaVista = solicitud) { vaA(States.Resolucion.PENDIENTE_RESOLUCION) }
        en(States.Resolucion.PENDIENTE_RESOLUCION, turno = Quien.UNIDAD_TRAMITADORA, ayuda = "Resuelva") {
            boton("BACK", "Atrás", loPulsa = Quien.VICEDIRECTOR) { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
            boton("RESOLVER", "Resolver", loPulsa = Quien.JEFATURA_ESTUDIOS) { pideYDecide(Expediente::getTipoResolucion) { emite(resolucion) } }
            boton("RETIRAR", "Retirar", loPulsa = Quien.SOLICITANTE) { cierraSinDocumento(States.Cierre.RECHAZADA, "la retira") }
        }
        listOf(States.Entrada.ENTRADA_DATOS, States.Entrada.PENDIENTE_PRESENTACION).forEach { devuelta ->
            masBotonesEn(devuelta) { boton("CADUCAR", "Dar por caducada", loPulsa = Quien.UNIDAD_TRAMITADORA) { cierraSinDocumento(States.Cierre.RECHAZADA, "no la corrige") } }
        }
    }
}

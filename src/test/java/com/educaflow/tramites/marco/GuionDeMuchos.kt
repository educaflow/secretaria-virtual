package com.educaflow.tramites.marco

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.TipoResolucionAnulacionMatriculaCicloFormativoV1
import com.educaflow.tramites.alumnos.anulacion_matricula_ciclo_formativo.v1.States
import com.educaflow.subsystem.expedientes.db.AnulacionMatriculaCicloFormativoV1 as Expediente

/** Lo que no tienen los trámites de la aplicación: firmas que dependen de lo decidido, varios cargos sin perfil propio en el mismo estado y botones de más en los que pone el marco. Usa los estados y los PDF de uno de verdad. */
internal val GuionDeMuchos: Guion<Expediente> = ElGuionDeMuchos(
    firmaElSecretario = cuando(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR),
    firmaElDirector = cuandoNo(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR),
)

/** El mismo, con las firmas dichas en palabras: el marco no sabe cuándo se cumplen ni que una es lo contrario de la otra. */
internal val GuionDeMuchosEnPalabras: Guion<Expediente> = ElGuionDeMuchos(
    firmaElSecretario = cuando("se concede") { it.tipoResolucion == TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR },
    firmaElDirector = cuando("no hay nada que conceder") { it.tipoResolucion != TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR },
)

private class ElGuionDeMuchos(firmaElSecretario: Condicion<Expediente>, firmaElDirector: Condicion<Expediente>) : GuionConSolicitud<Expediente>(Expediente::class.java, States.INSTANCE, enPapel = true, enRepresentacion = true) {
    init {
        datos("datos-alumno")
        val aceptada = cuando(Expediente::getTipoResolucion, TipoResolucionAnulacionMatriculaCicloFormativoV1.ACEPTAR)
        val resolucion = documentoDeSalida(ExpedienteResoluble::getPdfResolucion, "la resolución", Expediente.TipoDocumentoPdf.RESOLUCION.fileName) {
            firmaEnBandeja(CargoCodigo.SECRETARIO, hueco = "firmaSecretario", espera = States.Firma.PENDIENTE_FIRMA_SECRETARIO, soloSi = firmaElSecretario)
            firmaEnBandeja(CargoCodigo.DIRECTOR, hueco = "firmaDirector", espera = States.Firma.PENDIENTE_FIRMA_DIRECTOR, soloSi = firmaElDirector)
            alCompletarse { si(aceptada, vaA(States.Cierre.ACEPTADA), vaA(States.Cierre.RECHAZADA)) }
        }
        val solicitud = entrada(plantilla = Expediente.TipoDocumentoPdf.SOLICITUD.fileName, pide = { interesado() }, alPresentarla = { vaA(States.Verificacion.PENDIENTE_VERIFICACION) })
        verificacion(aLaVista = solicitud) { vaA(States.Resolucion.PENDIENTE_RESOLUCION) }
        en(States.Resolucion.PENDIENTE_RESOLUCION, turno = Quien.UNIDAD_TRAMITADORA, ayuda = "Resuelva") {
            boton("BACK", "Atrás", quien = Quien.VICEDIRECTOR) { vaA(States.Verificacion.PENDIENTE_VERIFICACION) }
            boton("RESOLVER", "Resolver", quien = Quien.JEFATURA_ESTUDIOS) { decide(Expediente::getTipoResolucion) { emite(resolucion) } }
            boton("RETIRAR", "Retirar", quien = Quien.SOLICITANTE) { cierraSinDocumento(States.Cierre.RECHAZADA, "la retira") }
        }
        listOf(States.Entrada.ENTRADA_DATOS, States.Entrada.PENDIENTE_PRESENTACION).forEach { devuelta ->
            en(devuelta) { boton("CADUCAR", "Dar por caducada", quien = Quien.UNIDAD_TRAMITADORA) { cierraSinDocumento(States.Cierre.RECHAZADA, "no la corrige") } }
        }
    }
}

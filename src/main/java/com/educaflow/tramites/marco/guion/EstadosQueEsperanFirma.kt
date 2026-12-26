package com.educaflow.tramites.marco.guion

import com.educaflow.base.infrastructure.validation.engine.FieldValidationRules
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.infrastructure.validation.rules.FileMaxSize
import com.educaflow.base.infrastructure.validation.rules.FileType
import com.educaflow.base.infrastructure.validation.rules.FirmaPdf
import com.educaflow.base.infrastructure.validation.rules.IfLambda
import com.educaflow.base.infrastructure.validation.rules.Required
import com.educaflow.base.infrastructure.validation.rules.SizeUnit
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.vocabulario.PDF
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.siempre
import com.educaflow.tramites.shared.firma.ClaveCertificadoValida
import com.educaflow.tramites.shared.firma.ifSituacionFirma

/** Los estados en los que un documento espera una firma. No se escriben en el guion: salen de los documentos. Lo que alguien de fuera empieza y no firma, la oficina lo puede dejar como estaba. */
internal class EstadosQueEsperanFirma<T : ExpedienteResoluble>(private val guion: Guion<T>, private val escritos: List<EstadoDelGuion<T>>) {

    fun todos(): Map<State, EstadoDelGuion<T>> = guion.documentos.flatMap(::losDe).associateBy { it.state }

    private fun losDe(documento: Documento<T>) = documento.firmas.mapNotNull { firma -> firma.estadoDeEspera?.let { estado(documento, firma, it) } }

    private fun estado(documento: Documento<T>, firma: Firma<T>, estadoDeEspera: State) = when (firma) {
        is Firma.EnPantalla -> enPantalla(documento, firma, estadoDeEspera)
        else -> enBandeja(documento, firma, estadoDeEspera)
    }

    private fun enBandeja(documento: Documento<T>, firma: Firma<T>, estadoDeEspera: State) = EstadoDelGuion(guion, estadoDeEspera, null, TextosDelEstado(null, pendiente(documento, firma.quienFirma), documento)).apply {
        anyade(FIRMAR, null, "Firma", Destino.FirmaRecibida(documento, firma), listOf(regla(documento, Required())))
        anyade(RECHAZAR_FIRMA, null, "Se niega a firmar", Destino.VuelveAtras(documento))
    }

    private fun enPantalla(documento: Documento<T>, firma: Firma.EnPantalla<T>, estadoDeEspera: State): EstadoDelGuion<T> {
        val quien = quienLoEmite(documento)
        val ayuda = if (quien?.esDelCentro == true) "$ANTES_DE_FIRMAR. $LO_FIRMA_QUIEN_LO_HIZO" else ANTES_DE_FIRMAR
        val titulo = if (documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA) "Firmar y presentar ${documento.comoSeLlama}" else "Firmar y enviar"
        return EstadoDelGuion(guion, estadoDeEspera, quien, TextosDelEstado(ayuda, pendiente(documento, quien?.enFrase?.takeIf { quien.esDelCentro }), documento)).apply {
            anyade(BACK, quien, "Atrás", Destino.VuelveAtras(documento))
            anyade(firma.evento, quien, titulo, Destino.FirmaRecibida(documento, firma), reglasDeLaFirma(documento), "Va a firmar ${documento.comoSeLlama}. Después no se podrá modificar")
            if (quien?.estaFueraDeLaOficina == true && estadoDeEspera !in guion.estadosSinPresentar) {
                val aviso = "Se descartará ${documento.comoSeLlama}, que está sin firmar, y el expediente seguirá donde estaba"
                anyade(RETOMAR, Quien.UNIDAD_TRAMITADORA, "Seguir sin esperar", Destino.VuelveAtras(documento), confirma = aviso)
            }
        }
    }

    /** La firma del interesado no hace falta decir de quién es. */
    private fun pendiente(documento: Documento<T>, quien: String?) = if (quien == null) "Falta firmar ${documento.comoSeLlama}" else "Falta que $quien firme ${documento.comoSeLlama}"

    private fun EstadoDelGuion<T>.anyade(evento: String, quien: Quien<T>?, titulo: String, destino: Destino<T>, reglas: List<FieldValidationRules> = emptyList(), confirma: String? = null) {
        botones += Boton(evento, quien, titulo, confirma, siempre, emptyList(), emptyList(), emptyList(), destino, reglas)
    }

    /** Si lo pudieran emitir dos personas distintas no se sabría a quién le toca firmar: lo dice el repaso. */
    internal fun quienLoEmite(documento: Documento<T>): Quien<T>? = quienesLoEmiten(escritos, documento).firstOrNull()

    private fun reglasDeLaFirma(documento: Documento<T>): List<FieldValidationRules> {
        val enPantalla: (T) -> Boolean = { guion.loFirmaAMano(documento, it) == false }
        val aMano: (T) -> Boolean = { guion.loFirmaAMano(documento, it) }
        val laClave = ifSituacionFirma({ it.isFirmaEnServidor }) { +ClaveCertificadoValida() }
        val elFirmado = ifSituacionFirma({ it.isFirmaEnServidor == false }) {
            +Required()
            +FirmaPdf(documento.campos.getter(documento.campos.borrador))
        }
        return listOf(
            FieldValidationRules(ExpedienteResoluble::getClaveCertificado, listOf(IfLambda(enPantalla, listOf(laClave)))),
            regla(documento, IfLambda(enPantalla, listOf(elFirmado)), IfLambda(aMano, reglasDelEscaneado())),
        )
    }

    private fun regla(documento: Documento<T>, vararg reglas: ValidationRule) = FieldValidationRules(documento.campos.getter(documento.campos.firmado), reglas.toList())
}

private const val ANTES_DE_FIRMAR = "Compruebe que todo está bien antes de firmarlo; si no, vuelva atrás. Necesitará su certificado digital y, si no lo tiene guardado en la aplicación, el programa de firma en este ordenador"

private const val LO_FIRMA_QUIEN_LO_HIZO = "Solo lo puede firmar quien lo ha escrito: si ahora le toca a usted, vuelva atrás y hágalo de nuevo"

/** El escaneado de lo que el interesado ha firmado a mano. */
internal fun reglasDelEscaneado() = listOf(Required(), FileType(PDF), FileMaxSize(10, SizeUnit.MB))

internal fun <T : ExpedienteResoluble> quienesLoEmiten(estados: Collection<EstadoDelGuion<T>>, documento: Documento<T>): List<Quien<T>?> =
    estados.flatMap { it.botonesQueLoEmiten(documento) }.map { it.loPulsa }.distinct()

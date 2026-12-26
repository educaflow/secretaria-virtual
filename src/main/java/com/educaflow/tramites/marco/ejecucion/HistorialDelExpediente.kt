package com.educaflow.tramites.marco.ejecucion

import com.axelor.auth.db.User
import com.axelor.db.mapper.Mapper
import com.educaflow.base.util.Convert
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.expedientes.db.HistorialEstado
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import java.time.LocalDate

/** Lo que solo se sabe mirando por dónde ha pasado el expediente: dónde se emitió un documento, a dónde se vuelve si no se firma, quién lo pulsó y qué día se presentó. */
internal class HistorialDelExpediente<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    fun aDondeVuelve(documento: Documento<T>, expediente: T): State = documento.siLoRechazanVuelveA ?: dondeSeEmitio(documento, expediente)

    fun dondeSeEmitio(documento: Documento<T>, expediente: T): State {
        val posibles = guion.estadosQueLoEmiten(documento).map { it.state }
        return posibles.singleOrNull() ?: elUltimoDe(posibles, expediente)
    }

    private fun elUltimoDe(posibles: List<State>, expediente: T): State {
        val porCodigos = posibles.associateBy { it.phase.code to it.code }
        return expediente.historialEstados.reversed().firstNotNullOf { porCodigos[it.codePhase to it.codeState] }
    }

    /** El último que ha traído el expediente a donde está con uno de esos botones. */
    fun quienPulso(botones: List<Boton<T>>, expediente: T): User? {
        val eventos = botones.map { it.evento }
        return historial(expediente).lastOrNull { it.codeState == expediente.codeState && it.codeEvent in eventos }?.createdBy
    }

    private fun historial(expediente: T) = expediente.historialEstados.orEmpty()

    /** Hoy, o el día en que lo presentó por primera vez si se le ha devuelto para corregirlo: si no, con el plazo vencido no lo podría corregir nunca. */
    fun fechaDePresentacion(expediente: T): LocalDate {
        val estado = expediente.codeState?.let { guion.states.getState(expediente.codePhase, it).orElse(null) }
        val seLeHaDevuelto = estado != null && guion.motivosDeDevolucion(guion.turnoDe(estado)).any { Mapper.of(guion.modelo).get(expediente, it) != null }
        return (if (seLeHaDevuelto) primeraVezQueSalioDe(dondeSePrepara(estado!!), expediente) else null) ?: LocalDate.now(Convert.defaultZoneId)
    }

    /** El estado en el que se rellena y el que espera su firma: hasta que no sale de los dos no está presentado. */
    private fun dondeSePrepara(estado: State): Set<State> {
        if (estado in guion.estadosSinPresentar) {
            return guion.estadosSinPresentar
        }
        val origenes = guion.estados[estado]?.documentoQueSeFirma()?.let { guion.estadosQueLoEmiten(it).map(EstadoDelGuion<T>::state) } ?: listOf(estado)
        val seEmitenAhi = guion.documentos.filter { documento -> guion.estadosQueLoEmiten(documento).any { it.state in origenes } }
        return (origenes + seEmitenAhi.flatMap { it.firmas }.filterIsInstance<Firma.EnPantalla<T>>().mapNotNull { it.estadoDeEspera }).toSet()
    }

    private fun primeraVezQueSalioDe(donde: Set<State>, expediente: T): LocalDate? {
        val desdeQueEntro = historial(expediente).asSequence().dropWhile { it.esDe(donde) == false }
        return desdeQueEntro.dropWhile { it.esDe(donde) }.firstOrNull()?.fecha?.toLocalDate()
    }

    private fun HistorialEstado.esDe(estados: Set<State>) = estados.any { it.phase.code == codePhase && it.code == codeState }
}

package com.educaflow.tramites.marco.comprobacion.internal

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.comprobacion.MapaDelTramite
import com.educaflow.tramites.marco.comprobacion.Salida
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.enFrase

/** Lo que está mal en los caminos de un guion y en a quién le toca. */
internal class ComprobacionDeEstados<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val recorrido = MapaDelTramite(guion)

    fun fallos(): List<String> = fallosDeLosDestinos() + fallosDeLosEstados() + fallosDeLosTurnos() + fallosDeLosAtascos()

    /****************************************************************************/
    /*************************** Destinos y estados *****************************/
    /****************************************************************************/

    private fun fallosDeLosDestinos(): List<String> {
        val sueltos = guion.destinosSinUsar.values.map { "En $it hay un destino que no es el último: un botón acaba en un solo sitio, y el otro no se cumpliría" }
        return guion.erroresAlEscribirlo + sueltos + recorrido.salidas.flatMap(::fallosDeLaSalida)
    }

    private fun fallosDeLaSalida(salida: Salida<T>): List<String> = listOfNotNull(falloDelFinal(salida), registradoDosVeces(salida), esperaSinDocumento(salida)).map { "En ${salida.dondeEs} $it" }

    private fun falloDelFinal(salida: Salida<T>): String? {
        val hasta = salida.estadoDeLlegada ?: return "el documento se emite a sí mismo".takeIf { salida.documentosCompletados.isNotEmpty() }
        val cierraAsi = salida.ultimoDestino is Destino.CierraSinDocumento
        return when {
            hasta.isFinal == false -> "cierraSinDocumento lleva a ${hasta.code}, que no es un final".takeIf { cierraAsi }
            cierraAsi -> null
            salida.documentosCompletados.isEmpty() -> "se llega al final ${hasta.code} sin emitir ningún documento: o falta emite(…), o es cierraSinDocumento(…)"
            salida.documentosCompletados.last().clase == ClaseDeDocumento.INTERNO -> "se llega al final ${hasta.code} con ${salida.documentosCompletados.last().comoSeLlama}, que es interno y nadie notifica"
            else -> null
        }
    }

    /** Al estado de una firma solo se llega emitiendo su documento: de otra manera no habría nada que firmar y el expediente se quedaría ahí para siempre. */
    private fun esperaSinDocumento(salida: Salida<T>) = if (salida.estadoDeLlegada !in guion.estadosDeEspera) null else when (val ultimo = salida.ultimoDestino) {
        is Destino.VaA, is Destino.DevuelveA -> "se va a ${salida.estadoDeLlegada?.code}, que espera la firma de un documento: ahí se llega con emite(…), no con vaA ni devuelveA"
        is Destino.VuelveAtras -> "se vuelve a ${salida.estadoDeLlegada?.code}, que espera la firma de un documento, y ahí ya no habría nada que firmar: siLoRechazanVuelveA tiene que ser un estado escrito con en(…)".takeIf { ultimo.documento.siLoRechazanVuelveA != null }
        else -> null
    }

    private fun registradoDosVeces(salida: Salida<T>): String? {
        val registrados = salida.documentosCompletados.filter { it.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA || it.clase == ClaseDeDocumento.CON_REGISTRO_DE_SALIDA }.distinct().groupBy { it.clase }
        val aLaVez = registrados.values.find { it.size > 1 } ?: return null
        return "se registran a la vez ${aLaVez.joinToString(" y ") { it.comoSeLlama }}, y el motor solo deja un registro de cada clase por evento: póngalos en dos pasos"
    }

    private fun fallosDeLosEstados(): List<String> {
        val noEscritos = guion.states.states - guion.states.states.filter { it.isFinal }.toSet() - guion.estados.keys
        val sinEscribir = noEscritos.map { "El estado ${it.phase.code}/${it.code} del XML no está en el guion: falta en(…) o el documento que espera ahí su firma" }
        val perdidos = (guion.states.states - recorrido.estadosAlcanzables()).map { "A ${it.phase.code}/${it.code} no se llega de ninguna manera" }
        val deDosFirmas = guion.documentos.flatMap { it.firmas }.mapNotNull { it.estadoDeEspera }.groupBy { it }.filterValues { it.size > 1 }.keys
        val repetidos = deDosFirmas.map { "En ${it.phase.code}/${it.code} esperan dos firmas distintas: cada una necesita su estado" }
        return sinEscribir + perdidos + repetidos + guion.estados.values.flatMap(::fallosDeLosEventos)
    }

    private fun fallosDeLosEventos(estado: EstadoDelGuion<T>): List<String> {
        val enElGuion = estado.botones.map { it.evento }
        val enElXml = estado.state.events
        val sistema = estado.botones.filter { it.loDisparaElSistema }.map { it.evento }.toSet()
        val borraDondeNoEs = estado.botones.any { (it.evento == "DELETE") != it.borra() }
        return listOfNotNull(
            "${estado.nombre}: el XML tiene events/systemEvents ${enElXml.sorted()} y el guion ${enElGuion.sorted()}".takeIf { enElGuion.toSet() != enElXml },
            "${estado.nombre}: en el XML systemEvents tiene que ser ${sistema.sorted()}".takeIf { estado.state.systemEvents != sistema },
            "${estado.nombre}: hay dos botones con el mismo evento".takeIf { enElGuion.distinct().size != enElGuion.size },
            "${estado.nombre}: borra() es solo del evento DELETE, y DELETE solo borra".takeIf { borraDondeNoEs },
            "${estado.nombre} es un final: no puede estar en en(…)".takeIf { estado.state.isFinal && estado.turno != null },
        )
    }

    private fun Boton<T>.borra() = destino.destinosPosibles().any { it is Destino.Borra }

    /****************************************************************************/
    /********************************** Turnos **********************************/
    /****************************************************************************/

    private fun fallosDeLosTurnos(): List<String> = guion.estados.values.flatMap { listOfNotNull(perfilDelXml(it), compruebaLoSuyo(it)) } + guion.personas.flatMap(::fallosDeLaPersona)

    /** El motor solo deja pasar a quien tiene el `profile` del estado: si no es el del guion, o no entra quien debe o parece que entra quien no debe. */
    private fun perfilDelXml(estado: EstadoDelGuion<T>): String? {
        if (estado.state.isFinal || estado.botones.isEmpty()) {
            return null
        }
        val esperado = estado.perfilDelXml()
        val seAdjuntaElEscaneado = estado.state == guion.estadoDelEscaneado // Lo hace quien lo registra: es el solicitante y a la vez la unidad tramitadora.
        if (estado.state.profile == esperado || seAdjuntaElEscaneado) {
            return null
        }
        val quienes = estado.quienes().joinToString(" y ") { it.enFrase }
        val porque = if (quienes.isEmpty()) "nadie pulsa nada" else "actúa $quienes"
        return "${estado.nombre}: en el XML el profile tiene que ser \"${esperado ?: ""}\", porque $porque, y es \"${estado.state.profile ?: ""}\""
    }

    private fun compruebaLoSuyo(estado: EstadoDelGuion<T>): String? {
        val decideElDeFuera = estado.turno?.esDelCentro == false && estado.botones.any { it.decisiones.isNotEmpty() }
        return "En ${estado.nombre} comprueba la solicitud quien la presenta: tiene que ser alguien del centro".takeIf { decideElDeFuera && estado.state.phase.code == "VERIFICACION" }
    }

    /** Los estados de los que solo puede sacar el expediente alguien que quizá no lo haga nunca. */
    private fun fallosDeLosAtascos(): List<String> {
        val abiertos = guion.estados.values.filter { it.state.isFinal == false }
        val acaban = recorrido.estadosQuePuedenAcabar()
        val sinFinal = abiertos.filter { it.state !in acaban }.map { "De ${it.nombre} no se puede llegar a ningún final" }
        val enSusManos = abiertos.filter { (it.state !in guion.estadosSinPresentar || recorrido.seDevuelveLaSolicitud) && it.puedeQuedarseAbiertoPorque == null && recorrido.botonesConLosQueLaOficinaLoSaca(it).isEmpty() }
        return sinFinal + enSusManos.map(::soloLoSaca)
    }

    private fun soloLoSaca(estado: EstadoDelGuion<T>): String {
        if (estado.state in guion.estadosSinPresentar) {
            return "Si se devuelve la solicitud para corregirla y no se corrige, de ${estado.nombre} no la puede sacar nadie más. Añada ahí un botón de la oficina que la cierre, masBotonesEn(…) { boton(…, loPulsa = Quien.UNIDAD_TRAMITADORA) { … } }, y su evento en los events de ese estado en el XML, con profile=\"\"; o acéptelo con faseDeEntrada(…, puedeQuedarseAbiertoPorque = \"por qué\")"
        }
        val quienes = estado.quienes().joinToString(" o ") { it.enFrase }
        val cambiar = if (estado.turno is PersonaElegida<*>) ", o sePuedeReasignar() para elegir a otra persona" else ""
        return "De ${estado.nombre} solo puede sacar el expediente $quienes, que quizá no lo haga nunca. Ponga un botón de la oficina (Quien.UNIDAD_TRAMITADORA: ha vencido el plazo, seguir sin esperar…)$cambiar, o acéptelo con en(…, puedeQuedarseAbiertoPorque = \"por qué\")"
    }

    private fun fallosDeLaPersona(persona: PersonaElegida<T>) = listOfNotNull(sinPapel(persona), sinTipo(persona))

    private fun sinPapel(persona: PersonaElegida<T>) = "${persona.enFrase} se elige pero no tiene ningún turno ni firma nada".takeIf { persona.esDelCentro && interviene(persona) == false }

    private fun sinTipo(persona: PersonaElegida<T>) = "${persona.nombreCampo}: hay que decir el tipo o el cargo que tiene que tener ${persona.enFrase}".takeIf { listOfNotNull(persona.tipo, persona.cargo).isEmpty() }

    private fun interviene(persona: PersonaElegida<T>): Boolean {
        val firma = guion.documentos.flatMap { it.firmas }.any { it is Firma.EnBandeja && it.persona === persona }
        return firma || guion.estados.values.any { persona in it.quienes() }
    }
}

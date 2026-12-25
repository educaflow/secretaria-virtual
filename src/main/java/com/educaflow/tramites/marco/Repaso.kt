package com.educaflow.tramites.marco

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State

/** Lo que está mal en un guion, dicho todo de una vez: aquí, los caminos y a quién le toca; los documentos y los campos, en [RepasoDeDatos]. Solo hay errores: si algo pudiera ser correcto, no se comprueba. */
internal class Repaso<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val recorrido = Recorrido(guion)

    fun fallos(): List<String> = (destinos() + estados() + turnos() + atascos() + RepasoDeDatos(guion).fallos()).distinct()

    /****************************************************************************/
    /*************************** Destinos y estados *****************************/
    /****************************************************************************/

    private fun destinos(): List<String> {
        val sueltos = guion.sueltos.values.map { "En $it hay un destino que no es el último: un botón acaba en un solo sitio, y el otro no se cumpliría" }
        return guion.malPuestos + sueltos + recorrido.pasos.flatMap(::fallosDelPaso)
    }

    private fun fallosDelPaso(paso: Paso<T>): List<String> = listOfNotNull(falloDelFinal(paso), registradoDosVeces(paso), esperaSinDocumento(paso)).map { "En ${paso.dondeEs} $it" }

    private fun falloDelFinal(paso: Paso<T>): String? {
        val hasta = paso.hasta ?: return "el documento se emite a sí mismo".takeIf { paso.completados.isNotEmpty() }
        val cierraAsi = paso.ultimo is Destino.CierraSinDocumento
        return when {
            hasta.isFinal == false -> "cierraSinDocumento lleva a ${hasta.code}, que no es un final".takeIf { cierraAsi }
            cierraAsi -> null
            paso.completados.isEmpty() -> "se llega al final ${hasta.code} sin emitir ningún documento: o falta emite(…), o es cierraSinDocumento(…)"
            paso.completados.last().clase == Clase.INTERNO -> "se llega al final ${hasta.code} con ${paso.completados.last().comoSeLlama}, que es interno y nadie notifica"
            else -> null
        }
    }

    /** Al estado de una firma solo se llega emitiendo su documento: de otra manera no habría nada que firmar y el expediente se quedaría ahí para siempre. */
    private fun esperaSinDocumento(paso: Paso<T>) = if (paso.hasta !in guion.esperas) null else when (val ultimo = paso.ultimo) {
        is Destino.VaA, is Destino.Devuelve -> "se va a ${paso.hasta?.code}, que espera la firma de un documento: ahí se llega con emite(…), no con vaA ni devuelve"
        is Destino.AlOrigen -> "se vuelve a ${paso.hasta?.code}, que espera la firma de un documento, y ahí ya no habría nada que firmar: siLoRechazanVuelveA tiene que ser un estado escrito con en(…)".takeIf { ultimo.documento.alRechazar != null }
        else -> null
    }

    private fun registradoDosVeces(paso: Paso<T>): String? {
        val registrados = paso.completados.filter { it.clase == Clase.ENTRADA || it.clase == Clase.SALIDA }.distinct().groupBy { it.clase }
        val aLaVez = registrados.values.find { it.size > 1 } ?: return null
        return "se registran a la vez ${aLaVez.joinToString(" y ") { it.comoSeLlama }}, y el motor solo deja un registro de cada clase por evento: póngalos en dos pasos"
    }

    private fun estados(): List<String> {
        val noEscritos = guion.states.states - guion.states.states.filter { it.isFinal }.toSet() - guion.estados.keys
        val sinEscribir = noEscritos.map { "El estado ${it.phase.code}/${it.code} del XML no está en el guion: falta en(…) o el documento que espera ahí su firma" }
        val perdidos = (guion.states.states - recorrido.alcanzables()).map { "A ${it.phase.code}/${it.code} no se llega de ninguna manera" }
        val deDosFirmas = guion.documentos.flatMap { it.firmas }.mapNotNull { it.espera }.groupBy { it }.filterValues { it.size > 1 }.keys
        val repetidos = deDosFirmas.map { "En ${it.phase.code}/${it.code} esperan dos firmas distintas: cada una necesita su estado" }
        return sinEscribir + perdidos + repetidos + guion.estados.values.flatMap(::eventos)
    }

    private fun eventos(estado: Estado<T>): List<String> {
        val enElGuion = estado.botones.map { it.evento }
        val enElXml = estado.state.events
        val sistema = estado.botones.filter { it.quien == null }.map { it.evento }.toSet()
        val borraDondeNoEs = estado.botones.any { (it.evento == "DELETE") != it.borra() }
        return listOfNotNull(
            "${estado.nombre}: el XML tiene events/systemEvents ${enElXml.sorted()} y el guion ${enElGuion.sorted()}".takeIf { enElGuion.toSet() != enElXml },
            "${estado.nombre}: en el XML systemEvents tiene que ser ${sistema.sorted()}".takeIf { estado.state.systemEvents != sistema },
            "${estado.nombre}: hay dos botones con el mismo evento".takeIf { enElGuion.distinct().size != enElGuion.size },
            "${estado.nombre}: borra() es solo del evento DELETE, y DELETE solo borra".takeIf { borraDondeNoEs },
            "${estado.nombre} es un final: no puede estar en en(…)".takeIf { estado.state.isFinal && estado.turno != null },
        )
    }

    private fun Boton<T>.borra() = destino.hojas().any { it is Destino.Borra }

    /****************************************************************************/
    /********************************** Turnos **********************************/
    /****************************************************************************/

    private fun turnos(): List<String> = guion.estados.values.flatMap { listOfNotNull(perfilDelXml(it), compruebaLoSuyo(it)) } + guion.personas.flatMap(::persona)

    /** El motor solo deja pasar a quien tiene el `profile` del estado: si no es el del guion, o no entra quien debe o parece que entra quien no debe. */
    private fun perfilDelXml(estado: Estado<T>): String? {
        if (estado.state.isFinal || estado.botones.isEmpty()) {
            return null
        }
        val esperado = estado.perfilDelXml()
        val seAdjuntaElEscaneado = estado.state in guion.primeros().drop(1) // Lo hace quien lo registra: es el solicitante y a la vez la unidad tramitadora.
        if (estado.state.profile == esperado || seAdjuntaElEscaneado) {
            return null
        }
        val quienes = estado.quienes().joinToString(" y ") { it.enFrase }
        val porque = if (quienes.isEmpty()) "nadie pulsa nada" else "actúa $quienes"
        return "${estado.nombre}: en el XML el profile tiene que ser \"${esperado ?: ""}\", porque $porque, y es \"${estado.state.profile ?: ""}\""
    }

    private fun compruebaLoSuyo(estado: Estado<T>): String? {
        val decideElDeFuera = estado.turno?.esDelCentro == false && estado.botones.any { it.decisiones.isNotEmpty() }
        return "En ${estado.nombre} comprueba la solicitud quien la presenta: tiene que ser alguien del centro".takeIf { decideElDeFuera && estado.state.phase.code == "VERIFICACION" }
    }

    /** Los estados de los que solo puede sacar el expediente alguien que quizá no lo haga nunca. */
    private fun atascos(): List<String> {
        val abiertos = guion.estados.values.filter { it.state.isFinal == false }
        val acaban = recorrido.quePuedenAcabar()
        val sinFinal = abiertos.filter { it.state !in acaban }.map { "De ${it.nombre} no se puede llegar a ningún final" }
        val enSusManos = abiertos.filter { (it.state !in guion.sinPresentar || recorrido.seDevuelveLaSolicitud) && it.nadieMasPuede == null && recorrido.salidasDeLaOficina(it).isEmpty() }
        return sinFinal + enSusManos.map(::soloLoSaca)
    }

    private fun soloLoSaca(estado: Estado<T>): String {
        if (estado.state in guion.sinPresentar) {
            return "Si se devuelve la solicitud para corregirla y no se corrige, de ${estado.nombre} no la puede sacar nadie más. Añada ahí un botón de la oficina que la cierre, en(…) { boton(…, quien = Quien.UNIDAD_TRAMITADORA) { … } }, y su evento en los events de ese estado en el XML, con profile=\"\"; o acéptelo con entrada(…, nadieMasPuede = \"por qué\")"
        }
        val quienes = estado.quienes().joinToString(" o ") { it.enFrase }
        val cambiar = if (estado.turno is PersonaElegida<*>) ", o seLePuedeCambiar() para elegir a otra persona" else ""
        return "De ${estado.nombre} solo puede sacar el expediente $quienes, que quizá no lo haga nunca. Ponga un botón de la oficina (Quien.UNIDAD_TRAMITADORA: ha vencido el plazo, seguir sin esperar…)$cambiar, o acéptelo con en(…, nadieMasPuede = \"por qué\")"
    }

    private fun persona(persona: PersonaElegida<T>) = listOfNotNull(sinPapel(persona), sinTipo(persona))

    private fun sinPapel(persona: PersonaElegida<T>) = "${persona.enFrase} se elige pero no tiene ningún turno ni firma nada".takeIf { persona.esDelCentro && interviene(persona) == false }

    private fun sinTipo(persona: PersonaElegida<T>) = "${persona.nombreCampo}: hay que decir el tipo o el cargo que tiene que tener ${persona.enFrase}".takeIf { listOfNotNull(persona.tipo, persona.cargo).isEmpty() }

    private fun interviene(persona: PersonaElegida<T>): Boolean {
        val firma = guion.documentos.flatMap { it.firmas }.any { it is Firma.EnBandeja && it.persona === persona }
        return firma || guion.estados.values.any { persona in it.quienes() }
    }
}

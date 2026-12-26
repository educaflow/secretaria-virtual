package com.educaflow.tramites.marco.comprobacion.internal

import com.axelor.db.mapper.Mapper
import com.axelor.db.mapper.Property
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Firma
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.guion.quienesLoEmiten
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.enFrase
import java.math.BigDecimal

/** Lo que está mal en los documentos de un guion: quién los firma, quién los emite, dónde se guardan y sus plantillas. */
internal class ComprobacionDeDocumentos<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    fun fallos(): List<String> = guion.documentos.flatMap(::fallosDelDocumento) + fallosDelMismoCampo()

    private fun fallosDelDocumento(documento: Documento<T>): List<String> {
        val fallos = fallosDeLasFirmas(documento) + fallosDelCircuito(documento) + fallosDeQuienLoEmite(documento) + camposQueFaltan(documento) + fallosDeLaPlantilla(documento)
        return fallos.map { "${documento.comoSeLlama}: $it" }
    }

    private fun fallosDelMismoCampo() = guion.documentos.groupBy { it.campos.borrador }.filterValues { it.size > 1 }.map { (campo, documentos) ->
        "${documentos.joinToString(" y ") { it.comoSeLlama }} se guardan en el mismo campo, $campo: el segundo borraría al primero"
    }

    private fun fallosDeLasFirmas(documento: Documento<T>) = listOfNotNull(
        "no dice quién lo firma; si no lo firma nadie, escriba noLoFirmaNadie(\"por qué\")".takeIf { documento.firmas.isEmpty() && documento.porqueNoLoFirmaNadie == null },
        "dice a la vez quién lo firma y que no lo firma nadie".takeIf { documento.firmas.isNotEmpty() && documento.porqueNoLoFirmaNadie != null },
        "firmaQuienPulsaElBoton tiene que ser la primera firma".takeIf { documento.firmas.drop(1).any { it is Firma.EnPantalla } },
        "lo firma el interesado y después alguien más: en papel es un escaneado sin sitio para otra firma. Haga otro documento para ella".takeIf { documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA && documento.firmas.size > 1 },
    )

    private fun fallosDelCircuito(documento: Documento<T>) = listOfNotNull(
        "no dice qué pasa alCompletarse { … }".takeIf { documento.alCompletarse == null },
        "necesita una plantilla o un fichero, y solo uno de los dos".takeIf { documento.clase != ClaseDeDocumento.DE_OTRO_ORGANISMO && (documento.plantilla == null) == (documento.ficheroSubido == null) },
        "lo sube alguien del centro, no lo firma nadie y se registra de salida. Si lo ha hecho otro organismo es documentoDeOtroOrganismo(…); si es del centro, alguien lo tiene que firmar".takeIf { documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_SALIDA && documento.ficheroSubido != null && documento.porqueNoLoFirmaNadie != null },
        "solo se puede decir noSeLeMandaAlInteresado de un documento de salida o recibido".takeIf { documento.porqueNoSeLeMandaAlInteresado != null && documento.clase !in setOf(ClaseDeDocumento.CON_REGISTRO_DE_SALIDA, ClaseDeDocumento.DE_OTRO_ORGANISMO) },
        "no se registra, así que los anexos no irían a ninguna parte".takeIf { documento.anexos.isNotEmpty() && documento.clase !in setOf(ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA, ClaseDeDocumento.CON_REGISTRO_DE_SALIDA) },
    )

    private fun fallosDeQuienLoEmite(documento: Documento<T>): List<String> {
        val quienes = quienesLoEmiten(guion.estados.values, documento)
        val encadenado = guion.documentos.any { otro -> otro.alCompletarse?.destinosPosibles().orEmpty().any { it is Destino.Emite && it.documento === documento } }
        val nadie = listOfNotNull("no lo emite nadie".takeIf { quienes.isEmpty() && encadenado == false })
        val firmantes = fallosDeLosFirmantesPosibles(documento, quienes) + if (encadenado) fallosDeLosFirmantesDeEncadenado(documento) else emptyList()
        return nadie + fallosDeQuienLoEmiteSegunSuClase(documento, quienes) + firmantes
    }

    private fun fallosDeQuienLoEmiteSegunSuClase(documento: Documento<T>, quienes: List<Quien<T>?>): List<String> {
        val (delCentro, deFuera) = quienes.filterNotNull().partition { it.esDelCentro }
        if (documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA) {
            val yaVieneFirmado = documento.ficheroSubido != null && documento.porqueNoLoFirmaNadie != null // Lo ha entregado en papel, y lo registra la oficina.
            return delCentro.filterNot { yaVieneFirmado && it === Quien.UNIDAD_TRAMITADORA }.map { "es de entrada y lo emite ${it.enFrase}, que es del centro: sería documentoConRegistroDeSalida" }
        }
        return deFuera.map { "no es de entrada y lo emite ${it.enFrase}: sería documentoConRegistroDeEntrada" }
    }

    private fun fallosDeLosFirmantesPosibles(documento: Documento<T>, quienes: List<Quien<T>?>): List<String> {
        if (documento.seFirmaEnPantalla() == false) {
            return emptyList()
        }
        val dosALaVez = guion.estados.values.any { it.botonesQueLoEmiten(documento).size > 1 }
        return listOfNotNull(
            "lo pueden emitir ${quienes.joinToString(" y ") { it?.enFrase ?: "el sistema" }}, y con firmaQuienPulsaElBoton tiene que ser siempre el mismo".takeIf { quienes.size > 1 },
            "lo emiten dos botones del mismo estado y se firma en pantalla: al firmar no se sabría cuál de las dos cosas hay que volver a comprobar".takeIf { dosALaVez },
        )
    }

    private fun fallosDeLosFirmantesDeEncadenado(documento: Documento<T>) = listOfNotNull(
        "lo emite otro documento al completarse: hay que decir siLoRechazanVuelveA(…)".takeIf { documento.siLoRechazanVuelveA == null && documento.firmas.any { it is Firma.EnBandeja } },
        "lo emite otro documento al completarse, así que nadie puede firmarlo en pantalla".takeIf { documento.seFirmaEnPantalla() },
    )

    private fun camposQueFaltan(documento: Documento<T>): List<String> {
        val campos = documento.campos
        val seRegistra = documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_ENTRADA || documento.clase == ClaseDeDocumento.CON_REGISTRO_DE_SALIDA
        val hacenFalta = listOfNotNull(campos.borrador, campos.firmado.takeIf { documento.firmas.isNotEmpty() }, campos.registrado.takeIf { seRegistra })
        return hacenFalta.filterNot { campos.existe(it) }.map { "falta en domains.xml <many-to-one name=\"$it\" title=\"…\" ref=\"com.axelor.meta.db.MetaFile\"/>" }
    }

    private fun fallosDeLaPlantilla(documento: Documento<T>): List<String> {
        val plantilla = documento.plantilla ?: return emptyList()
        val texto = guion.modelo.getResource(plantilla)?.readText() ?: return listOf("no existe la plantilla $plantilla")
        if (plantilla.endsWith(".xml") == false) {
            return emptyList()
        }
        return fallosDeLosRecuadros(documento, plantilla, texto) + datosEnBruto(plantilla, texto) + listOfNotNull(sinRepresentante(documento, plantilla, texto))
    }

    private fun fallosDeLosRecuadros(documento: Documento<T>, plantilla: String, texto: String): List<String> {
        val recuadros = Regex("campoFirma=\"([^\"]+)\"").findAll(texto).map { it.groupValues[1] }.toSet()
        val firmas = documento.firmas.map { it.recuadroDeFirma }
        val faltan = firmas.filterNot { it in recuadros }.map { "firma en el recuadro «$it», que no está en $plantilla; tiene $recuadros" }
        val sobran = (recuadros - firmas.toSet()).map { "en $plantilla está el recuadro «$it», que no firma nadie" }
        val repetidos = listOfNotNull("dos firmas van al mismo recuadro".takeIf { firmas.distinct().size != firmas.size })
        return faltan + sobran + repetidos + documento.firmas.mapNotNull(::recuadroDeOtro)
    }

    private fun sinRepresentante(documento: Documento<T>, plantilla: String, texto: String): String? {
        val haceFalta = guion.admiteRepresentacion && documento.campos.borrador == "pdfSolicitud"
        return "$plantilla no dice quién la presenta cuando es en nombre de otra persona: ponga personaSolicitante en una fila con visible=\"self.presentadoEnRepresentacion == true\"".takeIf { haceFalta && "personaSolicitante" !in texto }
    }

    /** Lo que Groovy escribe solo, sin decirle cómo, no siempre se puede leer: Municipio{name=Mislata}, 2.026, 1.060,5. */
    private fun datosEnBruto(plantilla: String, texto: String): List<String> {
        val datos = EN_BRUTO.findAll(texto).map { it.groupValues[1] }.distinct().toList()
        return datos.mapNotNull { dato -> malEscrito(dato)?.let { "$plantilla escribe self.$dato $it" } }
    }

    private fun malEscrito(dato: String): String? {
        val propiedad = propiedad(dato) ?: return null
        return when {
            propiedad.target != null -> "y saldría el objeto entero: diga qué dato es, self.$dato.name"
            propiedad.javaType == BigDecimal::class.java -> "sin decir con cuántos decimales: use String.format('%,.2f', self.$dato)"
            UN_ANYO.containsMatchIn(propiedad.name) && propiedad.javaType != String::class.java -> "y saldría con un punto, 2.026: use self.$dato.toString()"
            else -> null
        }
    }

    /** De `personaInteresada.municipio`, la de `municipio`. */
    private fun propiedad(dato: String): Property? {
        val nombres = dato.split('.')
        val deQuien = nombres.dropLast(1).fold(guion.modelo as Class<*>?) { clase, nombre -> clase?.let { Mapper.of(it).getProperty(nombre)?.target } }
        return deQuien?.let { Mapper.of(it).getProperty(nombres.last()) }
    }

    /** «firmaSecretario» firmado por el cargo DIRECTOR. */
    private fun recuadroDeOtro(firma: Firma<T>): String? {
        val cargo = when (firma) {
            is Firma.EnBandeja -> firma.cargo
            is Firma.ConCertificado -> firma.cargo
            is Firma.EnPantalla -> null
        } ?: return null
        val nombrado = CargoCodigo.entries.filter { firma.recuadroDeFirma.endsWith(it.name.replace("_", ""), ignoreCase = true) }.maxByOrNull { it.name.length }
        return "el recuadro «${firma.recuadroDeFirma}» es de $nombrado y firma en él el cargo $cargo".takeIf { nombrado != null && nombrado != cargo }
    }

    private companion object {
        val EN_BRUTO = Regex("""(?:nombreCampo=["']|\$\{)\s*self\.([\w.]+)\s*(?:["']|\})""")
        val UN_ANYO = Regex("anyo|anio|year", RegexOption.IGNORE_CASE)
    }
}

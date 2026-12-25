package com.educaflow.tramites.marco

import com.axelor.db.mapper.Mapper
import com.axelor.db.mapper.Property
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.infrastructure.validation.rules.Future
import com.educaflow.base.infrastructure.validation.rules.FutureOrToday
import com.educaflow.base.infrastructure.validation.rules.IfLambda
import com.educaflow.base.infrastructure.validation.rules.Lambda
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MaxValue
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.Expediente
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import java.math.BigDecimal
import java.time.temporal.Temporal

/** La mitad del [Repaso] que mira los documentos y lo que piden los botones. */
internal class RepasoDeDatos<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    fun fallos(): List<String> = documentos() + campos()

    /****************************************************************************/
    /******************************** Documentos ********************************/
    /****************************************************************************/

    private fun documentos(): List<String> = guion.documentos.flatMap(::documento) + mismoCampo()

    private fun documento(documento: Documento<T>): List<String> {
        val fallos = firmas(documento) + circuito(documento) + emisor(documento) + camposQueFaltan(documento) + plantilla(documento)
        return fallos.map { "${documento.comoSeLlama}: $it" }
    }

    private fun mismoCampo() = guion.documentos.groupBy { it.campos.borrador }.filterValues { it.size > 1 }.map { (campo, documentos) ->
        "${documentos.joinToString(" y ") { it.comoSeLlama }} se guardan en el mismo campo, $campo: el segundo borraría al primero"
    }

    private fun firmas(documento: Documento<T>) = listOfNotNull(
        "no dice quién lo firma; si no lo firma nadie, escriba noLoFirmaNadie(\"por qué\")".takeIf { documento.firmas.isEmpty() && documento.sinFirma == null },
        "dice a la vez quién lo firma y que no lo firma nadie".takeIf { documento.firmas.isNotEmpty() && documento.sinFirma != null },
        "firmaQuienLoEmite tiene que ser la primera firma".takeIf { documento.firmas.drop(1).any { it is Firma.DeQuienLoEmite } },
        "lo firma el interesado y después alguien más: en papel es un escaneado sin sitio para otra firma. Haga otro documento para ella".takeIf { documento.clase == Clase.ENTRADA && documento.firmas.size > 1 },
    )

    private fun circuito(documento: Documento<T>) = listOfNotNull(
        "no dice qué pasa alCompletarse { … }".takeIf { documento.alCompletarse == null },
        "necesita una plantilla o un fichero, y solo uno de los dos".takeIf { documento.clase != Clase.RECIBIDO && (documento.plantilla == null) == (documento.fichero == null) },
        "lo sube alguien del centro, no lo firma nadie y se registra de salida. Si lo ha hecho otro organismo es documentoRecibido(…); si es del centro, alguien lo tiene que firmar".takeIf { documento.clase == Clase.SALIDA && documento.fichero != null && documento.sinFirma != null },
        "solo se puede decir noSeLeManda de un documento de salida o recibido".takeIf { documento.sinAviso != null && documento.clase !in setOf(Clase.SALIDA, Clase.RECIBIDO) },
        "no se registra, así que los anexos no irían a ninguna parte".takeIf { documento.anexos.isNotEmpty() && documento.clase !in setOf(Clase.ENTRADA, Clase.SALIDA) },
    )

    private fun emisor(documento: Documento<T>): List<String> {
        val quienes = quienesLoEmiten(guion.estados.values, documento)
        val encadenado = guion.documentos.any { otro -> otro.alCompletarse?.hojas().orEmpty().any { it is Destino.Emite && it.documento === documento } }
        val nadie = listOfNotNull("no lo emite nadie".takeIf { quienes.isEmpty() && encadenado == false })
        val firmantes = firmantesPosibles(documento, quienes) + if (encadenado) firmantesDeEncadenado(documento) else emptyList()
        return nadie + emisorDeSuClase(documento, quienes) + firmantes
    }

    private fun emisorDeSuClase(documento: Documento<T>, quienes: List<Quien<T>?>): List<String> {
        val (delCentro, deFuera) = quienes.filterNotNull().partition { it.esDelCentro }
        if (documento.clase == Clase.ENTRADA) {
            val yaVieneFirmado = documento.fichero != null && documento.sinFirma != null // Lo ha entregado en papel, y lo registra la oficina.
            return delCentro.filterNot { yaVieneFirmado && it === Quien.UNIDAD_TRAMITADORA }.map { "es de entrada y lo emite ${it.enFrase}, que es del centro: sería documentoDeSalida" }
        }
        return deFuera.map { "no es de entrada y lo emite ${it.enFrase}: sería documentoDeEntrada" }
    }

    private fun firmantesPosibles(documento: Documento<T>, quienes: List<Quien<T>?>): List<String> {
        if (documento.seFirmaEnPantalla() == false) {
            return emptyList()
        }
        val dosALaVez = guion.estados.values.any { it.losQueEmiten(documento).size > 1 }
        return listOfNotNull(
            "lo pueden emitir ${quienes.joinToString(" y ") { it?.enFrase ?: "el sistema" }}, y con firmaQuienLoEmite tiene que ser siempre el mismo".takeIf { quienes.size > 1 },
            "lo emiten dos botones del mismo estado y se firma en pantalla: al firmar no se sabría cuál de las dos cosas hay que volver a comprobar".takeIf { dosALaVez },
        )
    }

    private fun firmantesDeEncadenado(documento: Documento<T>) = listOfNotNull(
        "lo emite otro documento al completarse: hay que decir siLoRechazanVuelveA(…)".takeIf { documento.alRechazar == null && documento.firmas.any { it is Firma.EnBandeja } },
        "lo emite otro documento al completarse, así que nadie puede firmarlo en pantalla".takeIf { documento.seFirmaEnPantalla() },
    )

    private fun camposQueFaltan(documento: Documento<T>): List<String> {
        val campos = documento.campos
        val seRegistra = documento.clase == Clase.ENTRADA || documento.clase == Clase.SALIDA
        val hacenFalta = listOfNotNull(campos.borrador, campos.firmado.takeIf { documento.firmas.isNotEmpty() }, campos.registrado.takeIf { seRegistra })
        return hacenFalta.filterNot { campos.existe(it) }.map { "falta en domains.xml <many-to-one name=\"$it\" title=\"…\" ref=\"com.axelor.meta.db.MetaFile\"/>" }
    }

    private fun plantilla(documento: Documento<T>): List<String> {
        val plantilla = documento.plantilla ?: return emptyList()
        val texto = guion.modelo.getResource(plantilla)?.readText() ?: return listOf("no existe la plantilla $plantilla")
        if (plantilla.endsWith(".xml") == false) {
            return emptyList()
        }
        return huecos(documento, plantilla, texto) + datosEnBruto(plantilla, texto) + listOfNotNull(sinRepresentante(documento, plantilla, texto))
    }

    private fun huecos(documento: Documento<T>, plantilla: String, texto: String): List<String> {
        val huecos = Regex("campoFirma=\"([^\"]+)\"").findAll(texto).map { it.groupValues[1] }.toSet()
        val firmas = documento.firmas.map { it.hueco }
        val faltan = firmas.filterNot { it in huecos }.map { "firma en el hueco «$it», que no está en $plantilla; tiene $huecos" }
        val sobran = (huecos - firmas.toSet()).map { "en $plantilla está el hueco «$it», que no firma nadie" }
        val repetidos = listOfNotNull("dos firmas van al mismo hueco".takeIf { firmas.distinct().size != firmas.size })
        return faltan + sobran + repetidos + documento.firmas.mapNotNull(::huecoDeOtro)
    }

    private fun sinRepresentante(documento: Documento<T>, plantilla: String, texto: String): String? {
        val haceFalta = guion.enRepresentacion && documento.campos.borrador == "pdfSolicitud"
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
    private fun huecoDeOtro(firma: Firma<T>): String? {
        val cargo = when (firma) {
            is Firma.EnBandeja -> firma.cargo
            is Firma.ConCertificado -> firma.cargo
            is Firma.DeQuienLoEmite -> null
        } ?: return null
        val nombrado = CargoCodigo.entries.filter { firma.hueco.endsWith(it.name.replace("_", ""), ignoreCase = true) }.maxByOrNull { it.name.length }
        return "el hueco «${firma.hueco}» es de $nombrado y firma en él el cargo $cargo".takeIf { nombrado != null && nombrado != cargo }
    }

    /****************************************************************************/
    /********************************** Campos **********************************/
    /****************************************************************************/

    private val propiedades = Mapper.of(guion.modelo)

    private fun campos(): List<String> = guion.preguntas.flatMap(::campo).distinct() + listOfNotNull(sinInteresado()) + adjuntosQueNoVanEnNada() + guion.estados.values.flatMap { devoluciones(it) + motivosQueSePisan(it) }

    /** En esos dos casos la aplicación no sabe de quién es la solicitud: el asiento de registro saldría a nombre de nadie. */
    private fun sinInteresado(): String? {
        val haceFalta = guion.enPapel || guion.enRepresentacion
        val como = if (guion.enPapel) "en papel" else "en representación"
        val sePide = guion.estados.values.filter { it.state in guion.sinPresentar }.flatMap { it.botones }.flatMap { it.preguntas }.any { it.nombre == "personaInteresada" }
        return "Se puede presentar $como y no se pide de quién es la solicitud: ponga interesado() en el pide de entrada(…)".takeIf { haceFalta && sePide == false }
    }

    private val delServidor: Set<String> = run {
        val losPdf = guion.documentos.filter { it.clase != Clase.RECIBIDO }.flatMap { it.campos.todos }
        val delExpediente = Mapper.of(Expediente::class.java).properties.map { it.name }
        (losPdf + delExpediente).toSet() - setOf("personaSolicitante", "personaInteresada", "pdfSolicitudFirmada")
    }

    private fun campo(pregunta: Pregunta<T>): List<String> {
        val dondeEs = pregunta.linea?.let { " ($it)" }.orEmpty()
        return (fallosDelCampo(pregunta) + pregunta.reglas.mapNotNull(::falloDeLaRegla)).map { "${pregunta.nombre}$dondeEs: $it" }
    }

    private fun fallosDelCampo(pregunta: Pregunta<T>) = listOfNotNull(
        "lo escribe el servidor: el cliente no puede dictarlo".takeIf { pregunta.nombre in delServidor },
        "admite el 0, y sin nullable=\"true\" en domains.xml no se distingue de no haberlo rellenado".takeIf { pregunta.admiteElCero() && pregunta.obligatorio !== nunca && noAdmiteNulos(pregunta) },
        "admite más letras de las $LETRAS_QUE_CABEN que caben en su columna: ponga large=\"true\" en domains.xml".takeIf { pregunta.campo.esUnTextoCorto() && pregunta.reglas.any { it is MaxLength && it.max > LETRAS_QUE_CABEN } },
    )

    private fun noAdmiteNulos(pregunta: Pregunta<T>) = propiedades.getProperty(pregunta.nombre)?.isNullable == false

    private fun falloDeLaRegla(regla: ValidationRule): String? = when (regla) {
        is Lambda<*>, is IfLambda<*> -> "Lambda e IfLambda reciben el expediente entero y el compilador no comprueba que la función sea de eso: use .cumple(\"mensaje\") { valor -> … }, .concuerda(\"mensaje\") { valor, expediente -> … } o soloSi(…)"
        is MinValue<*> -> DE_UN_DIA_FIJO.takeIf { regla.min is Temporal }
        is MaxValue<*> -> DE_UN_DIA_FIJO.takeIf { regla.max is Temporal }
        is Future, is FutureOrToday -> "al corregir una solicitud devuelta la fecha ya podría haber pasado: use DentroDeAlMenos(0) para hoy o después y DentroDeAlMenos(1) para después de hoy, que cuentan desde que se presentó"
        else -> null
    }

    /** Lo que aporta alguien de fuera y no va en ningún documento se quedaría sin registrar. */
    private fun adjuntosQueNoVanEnNada(): List<String> {
        val conDocumento = guion.documentos.flatMap { it.anexos + listOfNotNull(it.detras, it.fichero) }.map { it.nombreDelCampo() }
        val escaneados = guion.documentos.map { it.campos.firmado }
        val deFuera = guion.botones.filter { it.quien?.esDelCentro == false }.flatMap { it.preguntas }
        val aportados = deFuera.filter { it.campo.tipoJava() == MetaFile::class.java }.map { it.nombre }.distinct()
        return (aportados - conDocumento.toSet() - escaneados.toSet()).map { "$it lo adjunta quien está fuera de la oficina y no va en ningún documento, así que no se registraría: póngalo en anexos, detras o fichero" }
    }

    /** `vaA` donde tocaba `devuelve`, o `devuelve` con otro campo: quien tiene que corregir no se enteraría de qué. En la ENTRADA no hay a quién devolver. */
    private fun devoluciones(estado: Estado<T>): List<String> = estado.botones.filter { it.quien?.esDelCentro == true }.flatMap { boton ->
        val pide = boton.preguntas.map { it.nombre }.toSet()
        val leidas = boton.destino.hojas().filterIsInstance<Destino.Devuelve<T>>().map { it.porque.nombreDelCampo() }.toSet()
        pide.filter { DE_DEVOLUCION.containsMatchIn(it) && it !in leidas }.map { "En ${estado.nombre} el botón ${boton.evento} pide $it y no se lo enseña a quien tiene que corregir: use devuelve(…, porque = …) o pideSubsanar(…)" }
    }

    /** Al pulsar cualquiera de sus botones, quien atiende la devolución la da por atendida y el motivo se vacía: si es el campo en el que escribe, se vaciaría lo que acaba de escribir. */
    private fun motivosQueSePisan(estado: Estado<T>): List<String> {
        val suyos = estado.botones.filter { it.quien === estado.turno }.flatMap { it.preguntas }.map { it.nombre }.toSet()
        return guion.botones.flatMap { it.destino.hojas() }.filterIsInstance<Destino.Devuelve<T>>().filter { it.estado === estado.state }.map { it.porque.nombreDelCampo() }.distinct().filter { it in suyos }.map { "En ${estado.nombre} se pide $it, que es también el motivo con el que se devuelve ahí: al atender la devolución se borraría lo que acaba de escribir. Hacen falta dos campos" }
    }

    private companion object {
        const val DE_UN_DIA_FIJO = "MinValue/MaxValue con una fecha se queda en la del día en que arrancó la aplicación; use NoHaceMasDe(días), DentroDeAlMenos(días), PastOrToday()…"
        val EN_BRUTO = Regex("""(?:nombreCampo=["']|\$\{)\s*self\.([\w.]+)\s*(?:["']|\})""")
        val UN_ANYO = Regex("anyo|anio|year", RegexOption.IGNORE_CASE)
        val DE_DEVOLUCION = Regex("devolucion|subsanacion", RegexOption.IGNORE_CASE)
    }
}

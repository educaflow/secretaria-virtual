package com.educaflow.tramites.marco.comprobacion.internal

import com.axelor.db.mapper.Mapper
import com.axelor.meta.db.MetaFile
import com.educaflow.base.infrastructure.validation.engine.ValidationRule
import com.educaflow.base.infrastructure.validation.rules.Future
import com.educaflow.base.infrastructure.validation.rules.FutureOrToday
import com.educaflow.base.infrastructure.validation.rules.IfLambda
import com.educaflow.base.infrastructure.validation.rules.Lambda
import com.educaflow.base.infrastructure.validation.rules.MaxLength
import com.educaflow.base.infrastructure.validation.rules.MaxValue
import com.educaflow.base.infrastructure.validation.rules.MinValue
import com.educaflow.subsystem.expedientes.db.Expediente
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.guion.CampoPedido
import com.educaflow.tramites.marco.guion.ClaseDeDocumento
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.EstadoDelGuion
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.LETRAS_QUE_CABEN
import com.educaflow.tramites.marco.vocabulario.esUnTextoCorto
import com.educaflow.tramites.marco.vocabulario.nombreDelCampo
import com.educaflow.tramites.marco.vocabulario.tipoJava
import java.time.temporal.Temporal

/** Lo que está mal en los campos que piden los botones. */
internal class ComprobacionDeCamposPedidos<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val propiedades = Mapper.of(guion.modelo)

    fun fallos(): List<String> = guion.camposPedidos.flatMap(::fallosDelCampoPedido).distinct() + listOfNotNull(sinInteresado()) + adjuntosQueNoVanEnNada() + guion.estados.values.flatMap { fallosDeLasDevoluciones(it) + motivosQueSePisan(it) }

    /** En esos dos casos la aplicación no sabe de quién es la solicitud: el asiento de registro saldría a nombre de nadie. */
    private fun sinInteresado(): String? {
        val haceFalta = guion.admitePapel || guion.admiteRepresentacion
        val como = if (guion.admitePapel) "en papel" else "en representación"
        val sePide = guion.estados.values.filter { it.state in guion.estadosSinPresentar }.flatMap { it.botones }.flatMap { it.camposPedidos }.any { it.nombre == "personaInteresada" }
        return "Se puede presentar $como y no se pide de quién es la solicitud: ponga interesado() en el pide de faseDeEntrada(…)".takeIf { haceFalta && sePide == false }
    }

    private val delServidor: Set<String> = run {
        val losPdf = guion.documentos.filter { it.clase != ClaseDeDocumento.DE_OTRO_ORGANISMO }.flatMap { it.campos.todos }
        val delExpediente = Mapper.of(Expediente::class.java).properties.map { it.name }
        (losPdf + delExpediente).toSet() - setOf("personaSolicitante", "personaInteresada", "pdfSolicitudFirmada")
    }

    private fun fallosDelCampoPedido(campoPedido: CampoPedido<T>): List<String> {
        val dondeEs = campoPedido.linea?.let { " ($it)" }.orEmpty()
        return (fallosDelCampo(campoPedido) + campoPedido.reglas.mapNotNull(::falloDeLaRegla)).map { "${campoPedido.nombre}$dondeEs: $it" }
    }

    private fun fallosDelCampo(campoPedido: CampoPedido<T>) = listOfNotNull(
        "lo escribe el servidor: el cliente no puede dictarlo".takeIf { campoPedido.nombre in delServidor },
        "admite el 0, y sin nullable=\"true\" en domains.xml no se distingue de no haberlo rellenado".takeIf { campoPedido.admiteElCero() && campoPedido.obligatorio.esNunca == false && noAdmiteNulos(campoPedido) },
        "admite más letras de las $LETRAS_QUE_CABEN que caben en su columna: ponga large=\"true\" en domains.xml".takeIf { campoPedido.campo.esUnTextoCorto() && campoPedido.reglas.any { it is MaxLength && it.max > LETRAS_QUE_CABEN } },
    )

    private fun noAdmiteNulos(campoPedido: CampoPedido<T>) = propiedades.getProperty(campoPedido.nombre)?.isNullable == false

    private fun falloDeLaRegla(regla: ValidationRule): String? = when (regla) {
        is Lambda<*>, is IfLambda<*> -> "Lambda e IfLambda reciben el expediente entero y el compilador no comprueba que la función sea de eso: use .cumple(\"mensaje\") { valor -> … }, .cumple(\"mensaje\") { valor, expediente -> … } o soloSi(…)"
        is MinValue<*> -> DE_UN_DIA_FIJO.takeIf { regla.min is Temporal }
        is MaxValue<*> -> DE_UN_DIA_FIJO.takeIf { regla.max is Temporal }
        is Future, is FutureOrToday -> "al corregir una solicitud devuelta la fecha ya podría haber pasado: use DentroDeAlMenos(0) para hoy o después y DentroDeAlMenos(1) para después de hoy, que cuentan desde que se presentó"
        else -> null
    }

    /** Lo que aporta alguien de fuera y no va en ningún documento se quedaría sin registrar. */
    private fun adjuntosQueNoVanEnNada(): List<String> {
        val conDocumento = guion.documentos.flatMap { it.anexos + listOfNotNull(it.alFinalDelPdf, it.ficheroSubido) }.map { it.nombreDelCampo() }
        val escaneados = guion.documentos.map { it.campos.firmado }
        val deFuera = guion.botones.filter { it.loPulsa?.esDelCentro == false }.flatMap { it.camposPedidos }
        val aportados = deFuera.filter { it.campo.tipoJava() == MetaFile::class.java }.map { it.nombre }.distinct()
        return (aportados - conDocumento.toSet() - escaneados.toSet()).map { "$it lo adjunta quien está fuera de la oficina y no va en ningún documento, así que no se registraría: póngalo en anexos, alFinalDelPdf o ficheroSubido" }
    }

    /** `vaA` donde tocaba `devuelveA`, o `devuelveA` con otro campo: quien tiene que corregir no se enteraría de qué. En la ENTRADA no hay a quién devolver. */
    private fun fallosDeLasDevoluciones(estado: EstadoDelGuion<T>): List<String> = estado.botones.filter { it.loPulsa?.esDelCentro == true }.flatMap { boton ->
        val pide = boton.camposPedidos.map { it.nombre }.toSet()
        val leidas = boton.destino.destinosPosibles().filterIsInstance<Destino.DevuelveA<T>>().map { it.motivo.nombreDelCampo() }.toSet()
        pide.filter { DE_DEVOLUCION.containsMatchIn(it) && it !in leidas }.map { "En ${estado.nombre} el botón ${boton.evento} pide $it y no se lo enseña a quien tiene que corregir: use devuelveA(…, motivo = …) o pideSubsanar(…)" }
    }

    /** Al pulsar cualquiera de sus botones, quien atiende la devolución la da por atendida y el motivo se vacía: si es el campo en el que escribe, se vaciaría lo que acaba de escribir. */
    private fun motivosQueSePisan(estado: EstadoDelGuion<T>): List<String> {
        val suyos = estado.botones.filter { it.loPulsa === estado.turno }.flatMap { it.camposPedidos }.map { it.nombre }.toSet()
        return guion.botones.flatMap { it.destino.destinosPosibles() }.filterIsInstance<Destino.DevuelveA<T>>().filter { it.estado === estado.state }.map { it.motivo.nombreDelCampo() }.distinct().filter { it in suyos }.map { "En ${estado.nombre} se pide $it, que es también el motivo con el que se devuelve ahí: al atender la devolución se borraría lo que acaba de escribir. Hacen falta dos campos" }
    }

    private companion object {
        const val DE_UN_DIA_FIJO = "MinValue/MaxValue con una fecha se queda en la del día en que arrancó la aplicación; use NoHaceMasDe(días), DentroDeAlMenos(días), PastOrToday()…"
        val DE_DEVOLUCION = Regex("devolucion|subsanacion", RegexOption.IGNORE_CASE)
    }
}

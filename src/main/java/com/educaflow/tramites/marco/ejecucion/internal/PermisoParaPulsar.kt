package com.educaflow.tramites.marco.ejecucion.internal

import com.axelor.i18n.I18n
import com.educaflow.base.infrastructure.validation.engine.ValidatorEngine
import com.educaflow.base.infrastructure.validation.messages.BusinessException
import com.educaflow.base.util.SecurityUtil
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.ejecucion.HistorialDelExpediente
import com.educaflow.tramites.marco.guion.Boton
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Quien

/** Si alguien puede pulsar un botón ahora. Es la única guarda: lo que se exige al pulsar y lo que se mira para enseñar el botón es lo mismo. */
internal class PermisoParaPulsar<T : ExpedienteResoluble>(private val guion: Guion<T>) {

    private val historial = HistorialDelExpediente(guion)

    @Throws(BusinessException::class)
    fun exige(boton: Boton<T>, expediente: T, original: T) {
        boton.loPulsa?.exigeSerlo(expediente, original)
        exigeElMomento(boton, original)
        boton.documentoQueFirmaEnPantalla?.let { exigeSerQuienLoEmitio(it, expediente) }
    }

    /** Lo que se comprobó al emitir un documento se vuelve a comprobar al firmarlo: entre una cosa y otra pueden pasar días, y un plazo no se puede saltar dejándolo a medias. */
    @Throws(BusinessException::class)
    fun exigeQueSigaValiendo(boton: Boton<T>, expediente: T) {
        val documento = boton.documentoQueFirmaEnPantalla ?: return
        val elQueLoEmitio = elQueLoEmitio(documento, expediente)
        exigeElMomento(elQueLoEmitio, expediente)
        val fallos = ValidatorEngine().validate(expediente, elQueLoEmitio.reglas())
        if (fallos.isNotEmpty()) {
            throw BusinessException(fallos)
        }
    }

    private fun exigeElMomento(boton: Boton<T>, expediente: T) {
        if (boton.soloSi.seCumple(expediente) == false) {
            throw BusinessException(I18n.get("Ahora no se puede hacer «%s» en este expediente").format(I18n.get(boton.titulo)))
        }
    }

    /** Entre varios jefes de estudios, el que pulsó el botón que emite el documento: lo que se firma lo ha escrito él. Quien crea el expediente es siempre el mismo y ya lo comprueba su [Quien]. */
    private fun exigeSerQuienLoEmitio(documento: Documento<T>, expediente: T) {
        val loEmiten = guion.estadosQueLoEmiten(documento).flatMap { it.botonesQueLoEmiten(documento) }
        if (loEmiten.any { it.loPulsa !== Quien.SOLICITANTE } && historial.quienPulso(loEmiten, expediente)?.id != SecurityUtil.getUser().id) {
            throw BusinessException(I18n.get("Lo tiene que firmar quien lo ha escrito. Si ahora le toca a usted, vuelva atrás y hágalo de nuevo"))
        }
    }

    /** El repaso no deja que haya dos en el mismo estado. */
    private fun elQueLoEmitio(documento: Documento<T>, expediente: T) = guion.estados.getValue(historial.dondeSeEmitio(documento, expediente)).botonesQueLoEmiten(documento).first()
}

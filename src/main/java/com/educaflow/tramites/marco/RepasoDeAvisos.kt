package com.educaflow.tramites.marco

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble

/** A quien presentó la solicitud no se le manda por correo lo que no puede ver en el expediente: el informe de un tutor, una nota interna. */
internal class RepasoDeAvisos<T : ExpedienteResoluble>(private val guion: Guion<T>, private val paneles: PanelesDeLaRaiz) {

    /** El aviso que manda [boton], o [documento] al completarse, con lo que se ha escrito en [motivo]. */
    private class ConMotivo<T : ExpedienteResoluble>(val asunto: String, val motivo: String, val boton: Boton<T>?, val documento: Documento<T>?) {
        val seEscribeAhi = boton?.preguntas.orEmpty().any { it.nombre == motivo }
    }

    private val avisos = guion.botones.flatMap { conMotivo(it.destino, it, null) } + guion.documentos.flatMap { conMotivo(it.alCompletarse, null, it) }

    private fun conMotivo(destino: Destino<T>?, boton: Boton<T>?, documento: Documento<T>?) =
        destino?.hojas().orEmpty().mapNotNull { it.aviso }.filter { it.a == null && it.motivo != null }.map { ConMotivo(it.asunto, it.motivo!!, boton, documento) }

    private val loQueEscribeEl = guion.botones.filter { it.quien === Quien.SOLICITANTE }.flatMap { it.preguntas }.map { it.nombre }.toSet()

    /** Lo diga lo que diga y lo haya escrito quien lo haya escrito, se le enseña. */
    private val loQueSeLeEnsenya = guion.estados.values.flatMap { it.textos.muestra }.map { it.nombreDelCampo() }.toSet() + guion.motivosDeDevolucion(Quien.SOLICITANTE) + paneles.aLaVista(guion.paneles, siempre = true)

    /** Lo que ve alguna vez, por algún camino. */
    private val loQueQuizaVe = loQueSeLeEnsenya + loQueEscribeEl + paneles.aLaVista(guion.paneles) + guion.documentos.filter { it.leLlega() }.flatMap { it.camposQueImprime() }

    fun fallos(): List<String> = avisos.filterNot { it.seEscribeAhi || it.motivo in loQueQuizaVe }.map {
        "El aviso «${it.asunto}» lleva ${it.motivo}, que quien presentó la solicitud no ve en ningún sitio. Si lo puede leer, enséñeselo también en final(…, muestra); si no, pida otro campo para decírselo"
    }

    /** Que lo vea alguna vez no quiere decir que lo que va en este correo sea para él. */
    fun dudas(): List<String> = avisos.filterNot { it.motivo in loQueSeLeEnsenya }.flatMap { aviso ->
        (otrosQueLoEscriben(aviso) + internosQueLoImprimen(aviso)).distinct().map { "El aviso «${aviso.asunto}» le manda ${aviso.motivo} a quien presentó la solicitud, y también lo $it: compruebe que lo que le llega es para él" }
    }

    private fun otrosQueLoEscriben(aviso: ConMotivo<T>): List<String> {
        val delCentro = guion.botones.filter { it.quien !== Quien.SOLICITANTE && aviso.motivo in it.preguntas.map { pregunta -> pregunta.nombre } }
        return if (esParaEl(aviso)) emptyList() else delCentro.mapNotNull { it.quien?.enFrase }.map { "escribe $it" }
    }

    /** Lo que se escribe en el mismo botón que manda el aviso, y lo que imprime el documento que se le acaba de mandar. */
    private fun esParaEl(aviso: ConMotivo<T>) = aviso.seEscribeAhi || loLeeEnElDocumento(aviso)

    private fun loLeeEnElDocumento(aviso: ConMotivo<T>): Boolean {
        val documento = aviso.documento ?: return false
        return documento.leLlega() && aviso.motivo in documento.camposQueImprime()
    }

    private fun internosQueLoImprimen(aviso: ConMotivo<T>) = guion.documentos.filter { it.clase == Clase.INTERNO && aviso.motivo in it.camposQueImprime() }.map { "imprime ${it.comoSeLlama}, que es interno" }

    private fun Documento<T>.camposQueImprime() = loQueImprime.map { it.campo }

    private fun Documento<T>.leLlega() = clase != Clase.INTERNO && sinAviso == null
}

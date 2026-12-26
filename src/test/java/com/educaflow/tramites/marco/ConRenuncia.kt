package com.educaflow.tramites.marco

import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.prueba.Ayuda
import com.educaflow.tramites.marco.prueba.States
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.Quien
import com.educaflow.tramites.marco.vocabulario.cuando
import com.educaflow.tramites.marco.vocabulario.cuandoNo
import com.educaflow.tramites.marco.vocabulario.siempre

/** Un trámite que se puede pedir en papel y al que después se renuncia: por la web, firmando; en papel, adjuntando el escrito. */
internal object ConRenuncia {

    /** La renuncia que se firma en la pantalla no se ofrece en papel: a ese estado no se llega con un expediente presentado en papel. */
    private val conUnBotonParaCadaUno = guion(cuandoNo(ExpedienteResoluble::getPresentadoEnPapel))

    /** Con el mismo botón para los dos, en papel se adjunta el escaneado donde los demás firman. */
    private val conUnSoloBoton = guion(siempre)

    val deTodos = listOf(conUnBotonParaCadaUno.guion, conUnSoloBoton.guion)

    private fun guion(renunciaPorLaWeb: Condicion<Ayuda>) = OtroGuion {
        val renuncia = alegacion {
            firmaQuienPulsaElBoton(recuadroDeFirma = "firmaSolicitante", estadoDeEspera = States.FIRMA_TUTOR, evento = "FIRMAR_INFORME")
            alCompletarse { vaA(States.ORGANISMO) }
        }
        val enPapel = escrito()
        resuelve { vaA(States.FACTURA) }
        enEl(States.FACTURA, Quien.UNIDAD_TRAMITADORA) {
            boton("RENUNCIAR", "Renunciar", loPulsa = Quien.SOLICITANTE, soloSi = renunciaPorLaWeb) { emite(renuncia) }
            boton("APORTAR_FACTURA", "Ha renunciado por escrito", soloSi = cuando(ExpedienteResoluble::getPresentadoEnPapel)) {
                pide { adjunto(Ayuda::getFactura) }
                emite(enPapel)
            }
        }
    }
}

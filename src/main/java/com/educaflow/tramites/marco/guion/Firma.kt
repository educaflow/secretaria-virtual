package com.educaflow.tramites.marco.guion

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.PersonaElegida
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.siempre

internal sealed class Firma<T : ExpedienteResoluble>(val recuadroDeFirma: String, val estadoDeEspera: State?, val soloSi: Condicion<T>, val enFrase: String) {

    /** Quien tiene que ir a su bandeja a firmarlo. */
    open val quienFirma: String? = null

    /** En la bandeja de firmas de otra persona, cuando ella quiera. */
    class EnBandeja<T : ExpedienteResoluble>(val cargo: CargoCodigo?, val persona: PersonaElegida<T>?, recuadroDeFirma: String, estadoDeEspera: State, soloSi: Condicion<T>) :
        Firma<T>(recuadroDeFirma, estadoDeEspera, soloSi, "${cargo?.let { "el cargo $it" } ?: persona!!.enFrase} en su bandeja de firmas") {

        override val quienFirma = cargo?.enFrase ?: persona!!.enFrase
    }

    /** La de `firmaQuienPulsaElBoton`: el mismo que ha pulsado el botón que emite el documento, con su certificado y en la pantalla siguiente. */
    class EnPantalla<T : ExpedienteResoluble>(recuadroDeFirma: String, estadoDeEspera: State, val evento: String) : Firma<T>(recuadroDeFirma, estadoDeEspera, siempre, "quien lo emite, en pantalla")

    /** En el acto, con el certificado que el centro guarda del cargo. */
    class ConCertificado<T : ExpedienteResoluble>(val cargo: CargoCodigo, recuadroDeFirma: String, soloSi: Condicion<T>) : Firma<T>(recuadroDeFirma, null, soloSi, "el certificado del centro del cargo $cargo")
}

package com.educaflow.tramites.marco.bloques

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import com.educaflow.tramites.marco.guion.Destino
import com.educaflow.tramites.marco.guion.Documento
import com.educaflow.tramites.marco.guion.Guion
import com.educaflow.tramites.marco.vocabulario.Aviso
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.tipoJava
import kotlin.reflect.KFunction1

/** Los destinos que se pueden escribir. Un botón o un documento acaba en **uno**: el que escriba y no sea el último lo rechaza el repaso. */
@Bloque
open class BloqueDeDestino<T : ExpedienteResoluble> internal constructor(internal val guion: Guion<T>, internal val donde: String) {

    /** El expediente pasa a [estado]. Solo puede ser un final si antes se ha completado un documento que no sea interno, como en `alCompletarse`; si no, es [cierraSinDocumento]. Si le toca a alguien de fuera de la oficina, se le avisa solo. */
    fun vaA(estado: State, avisando: Aviso? = null): Destino<T> = nuevo(Destino.VaA(estado, avisando))

    /** Se dibuja el documento y sigue todo su recorrido: firmas, registro, aviso y, al acabar, su `alCompletarse`. Si hay que esperar una firma, el expediente se queda en su `estadoDeEspera` y lo demás sigue cuando llega. */
    fun emite(documento: Documento<T>): Destino<T> = nuevo(Destino.Emite(documento))

    /** Vuelve a [estado] para que se rehaga algo: [motivo] se le avisa (o queda en las notas si es de la oficina), lo ve en la pantalla y se borra cuando lo atiende. Todo eso lo hace el marco: no se escribe ningún [Aviso]. */
    fun devuelveA(estado: State, motivo: KFunction1<T, String?>): Destino<T> = nuevo(Destino.DevuelveA(estado, motivo))

    /** La única manera de cerrar sin emitir nada. No se le dice a nadie si no se pone [avisando]; [porque] solo sale en el recorrido, para quien lo revise. */
    fun cierraSinDocumento(estado: State, porque: String, avisando: Aviso? = null): Destino<T> = nuevo(Destino.CierraSinDocumento(estado, porque, avisando))

    /** Se borra el expediente. Solo para el evento DELETE. */
    fun borra(): Destino<T> = nuevo(Destino.Borra())

    /** Un destino por cada valor de un campo que ya se ha pedido. [rama] se ejecuta al leer el trámite, una vez por cada valor posible, no con el que se ha elegido. */
    open fun <V : Enum<V>> segun(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T> = ramifica(campo, rama)

    fun si(condicion: Condicion<T>, entonces: Destino<T>, siNo: Destino<T>): Destino<T> = nuevo(Destino.Si(condicion, guion.marcaUsado(entonces), guion.marcaUsado(siNo)))

    /** Para el valor con el que no se emite el documento: «al devolver no hay resolución que completar». */
    fun aquiNoSeLlega(): Destino<T> = nuevo(Destino.AquiNoSeLlega())

    internal fun <V : Enum<V>> ramifica(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T> {
        @Suppress("UNCHECKED_CAST")
        val valores = campo.tipoJava().enumConstants as Array<V>
        return nuevo(Destino.Segun(campo, valores.associate { it to guion.marcaUsado(rama(it)) }))
    }

    internal fun nuevo(destino: Destino<T>): Destino<T> = destino.also { guion.destinosSinUsar[it] = donde }
}

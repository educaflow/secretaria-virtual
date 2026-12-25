package com.educaflow.tramites.marco

import com.educaflow.subsystem.common.db.CargoCodigo
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.subsystem.tramitador.tramitacion.eventmanager.State
import kotlin.reflect.KFunction1

/**
 * Un correo y un SMS, además de los que el marco manda solo. Detrás del [texto] va lo que se haya escrito en el campo [con]: el motivo del rechazo.
 *
 * Es para quien presentó la solicitud (en papel, para el interesado, que no puede abrir el expediente) o, si se dice [a], para quienes tengan ese cargo en el centro.
 */
class Aviso(val asunto: String, val texto: String, con: KFunction1<*, String?>? = null, internal val a: CargoCodigo? = null) {
    internal val motivo = con?.nombreDelCampo()
}

/** En qué acaba un botón o un documento. Es un dato, no una acción: el marco lo lee para comprobarlo y contarlo, y lo cumple cuando toca. */
sealed class Destino<T : ExpedienteResoluble> {

    internal abstract fun cumple(actuacion: Actuacion<T>)

    internal open val aviso: Aviso? = null

    /** Los destinos en los que puede acabar, quitando las condiciones. */
    internal open fun hojas(): List<Destino<T>> = listOf(this)

    internal class VaA<T : ExpedienteResoluble>(val estado: State, override val aviso: Aviso?) : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.pasaA(estado, aviso)
    }

    internal class Emite<T : ExpedienteResoluble>(val documento: Documento<T>) : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.emite(documento)
    }

    internal class Devuelve<T : ExpedienteResoluble>(val estado: State, val porque: KFunction1<T, String?>) : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.devuelveA(estado, porque)
    }

    internal class CierraSinDocumento<T : ExpedienteResoluble>(val estado: State, val porque: String, override val aviso: Aviso?) : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.pasaA(estado, aviso)
    }

    internal class Borra<T : ExpedienteResoluble> : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.borra()
    }

    /** El documento que se estaba firmando se descarta y se vuelve al estado desde el que se emitió. No se escribe: lo pone el marco en «Atrás» y en el rechazo. */
    internal class AlOrigen<T : ExpedienteResoluble>(val documento: Documento<T>) : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.vuelveAlOrigen(documento)
    }

    /** Llega una firma que se estaba esperando. Tampoco se escribe. */
    internal class Firmado<T : ExpedienteResoluble>(val documento: Documento<T>, val firma: Firma<T>) : Destino<T>() {
        override fun cumple(actuacion: Actuacion<T>) = actuacion.recogeLaFirma(documento, firma)
    }

    /** Una rama a la que nunca se llega. Si el repaso ve que sí se puede llegar, es un error. */
    internal class NoPuedeSer<T : ExpedienteResoluble> : Destino<T>() {
        override fun hojas() = emptyList<Destino<T>>()

        override fun cumple(actuacion: Actuacion<T>) = noSePuedeSeguir(actuacion.expediente, "se ha llegado a algo que no estaba previsto")
    }

    internal class Segun<T : ExpedienteResoluble>(val campo: KFunction1<T, Enum<*>?>, val ramas: Map<Enum<*>, Destino<T>>) : Destino<T>() {
        val nombreCampo = campo.nombreDelCampo()

        /** Con el campo vacío no se va por ninguna rama. */
        fun vale(valor: Enum<*>) = Condicion<T>("$nombreCampo es $valor", null, setOf(nombreCampo), nombreCampo, admite = setOf(valor), todos = ramas.keys) { campo(it) === valor }

        override fun hojas() = ramas.values.flatMap { it.hojas() }

        override fun cumple(actuacion: Actuacion<T>) {
            val rama = ramas[campo(actuacion.expediente)] ?: noSePuedeSeguir(actuacion.expediente, "falta por decidir %s", nombreCampo)
            rama.cumple(actuacion)
        }
    }

    internal class Si<T : ExpedienteResoluble>(val condicion: Condicion<T>, val entonces: Destino<T>, val siNo: Destino<T>) : Destino<T>() {
        override fun hojas() = entonces.hojas() + siNo.hojas()

        override fun cumple(actuacion: Actuacion<T>) = (if (condicion.seCumple(actuacion.expediente)) entonces else siNo).cumple(actuacion)
    }
}

/** Los destinos que se pueden escribir. Un botón o un documento acaba en **uno**: el que escriba y no sea el último lo rechaza el repaso. */
@Lenguaje
open class Salidas<T : ExpedienteResoluble> internal constructor(internal val guion: Guion<T>, internal val donde: String) {

    /** El expediente pasa a [estado], que no puede ser un final. Si le toca a alguien de fuera de la oficina, se le avisa solo. */
    fun vaA(estado: State, avisando: Aviso? = null): Destino<T> = nuevo(Destino.VaA(estado, avisando))

    /** Se dibuja el documento y sigue todo su recorrido: firmas, registro, aviso y, al acabar, su `alCompletarse`. */
    fun emite(documento: Documento<T>): Destino<T> = nuevo(Destino.Emite(documento))

    /** Vuelve a [estado] para que se rehaga algo: [porque] se le avisa (o queda en las notas si es de la oficina), lo ve en la pantalla y se borra cuando lo atiende. */
    fun devuelve(estado: State, porque: KFunction1<T, String?>): Destino<T> = nuevo(Destino.Devuelve(estado, porque))

    /** La única manera de cerrar sin emitir nada. No se le dice a nadie si no se pone [avisando]; [porque] solo sale en el recorrido, para quien lo revise. */
    fun cierraSinDocumento(estado: State, porque: String, avisando: Aviso? = null): Destino<T> = nuevo(Destino.CierraSinDocumento(estado, porque, avisando))

    /** Se borra el expediente. Solo para el evento DELETE. */
    fun borra(): Destino<T> = nuevo(Destino.Borra())

    /** Un destino por cada valor de un campo que ya se ha pedido. */
    open fun <V : Enum<V>> segun(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T> = ramifica(campo, rama)

    fun si(condicion: Condicion<T>, entonces: Destino<T>, siNo: Destino<T>): Destino<T> = nuevo(Destino.Si(condicion, guion.usa(entonces), guion.usa(siNo)))

    /** Para el valor con el que no se emite el documento: «al devolver no hay resolución que completar». */
    fun noPuedeSer(): Destino<T> = nuevo(Destino.NoPuedeSer())

    internal fun <V : Enum<V>> ramifica(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T> {
        @Suppress("UNCHECKED_CAST")
        val valores = campo.tipoJava().enumConstants as Array<V>
        return nuevo(Destino.Segun(campo, valores.associate { it to guion.usa(rama(it)) }))
    }

    internal fun nuevo(destino: Destino<T>): Destino<T> = destino.also { guion.sueltos[it] = donde }
}

/** Un `prepara` y cuándo se hace. */
internal class Preparativo<T : ExpedienteResoluble>(val seHace: Condicion<T>, val calculo: (T) -> Unit) {

    /** Lo ha escrito un Tramite.kt, no el marco. */
    val esDelTramite = calculo.javaClass.name.esDeUnTramite()
}

/** Lo que hace un botón: qué pide, qué calcula antes de nada y en qué acaba. */
class Accion<T : ExpedienteResoluble> internal constructor(guion: Guion<T>, donde: String) : Salidas<T>(guion, donde) {

    internal val preguntas = mutableListOf<Pregunta<T>>()
    internal val decisiones = mutableListOf<String>()
    internal val preparativos = mutableListOf<Preparativo<T>>()
    private val rama = mutableListOf<Condicion<T>>()

    fun pide(pide: Pide<T>.() -> Unit) = Pide(guion, preguntas, rama.toList()).pide()

    /** Código propio del trámite: se ejecuta con lo pedido ya comprobado y ANTES de dibujar, firmar o registrar nada; dentro de una rama, solo si se va por ella. No hay otro sitio donde escribir en el expediente. */
    fun prepara(calculo: (T) -> Unit) {
        preparativos += Preparativo(rama.toList().todas(), calculo)
    }

    /** Dentro de un botón, lo que se pide y lo que se prepara en una rama es solo de esa rama, igual que en [decide]. */
    override fun <V : Enum<V>> segun(campo: KFunction1<T, V?>, rama: (V) -> Destino<T>): Destino<T> = porRamas(campo, rama)

    /** Pide el campo y dice en qué acaba cada uno de sus valores. Lo que se pide dentro de un valor solo se pide con él, y si no es él se vacía. */
    fun <V : Enum<V>> decide(campo: KFunction1<T, V?>, alElegir: (V) -> Destino<T>): Destino<T> {
        pide { campo(campo) }
        decisiones += campo.nombreDelCampo()
        return porRamas(campo, alElegir)
    }

    private fun <V : Enum<V>> porRamas(campo: KFunction1<T, V?>, alElegir: (V) -> Destino<T>) = ramifica(campo) { valor ->
        rama += cuando(campo, valor)
        alElegir(valor).also { rama.removeLast() }
    }
}

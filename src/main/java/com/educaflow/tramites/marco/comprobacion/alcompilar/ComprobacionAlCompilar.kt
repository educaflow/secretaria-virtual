package com.educaflow.tramites.marco.comprobacion.alcompilar

import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.comprobacion.ComprobacionDelGuion
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDeAvisos
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDeCamposVacios
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDeFichaYCodigo
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.ComprobacionDePaneles
import com.educaflow.tramites.marco.comprobacion.alcompilar.internal.EnsayoDelCodigo
import com.educaflow.tramites.marco.guion.Guion
import java.nio.file.Path

/** Todo lo que se mira de un trámite al compilar: su guion, los ficheros escritos a mano que lo acompañan y, si eso está bien, que su código conteste. */
internal class ComprobacionAlCompilar<T : ExpedienteResoluble>(private val guion: Guion<T>, carpeta: Path) {

    private val fuentes = ComprobacionDeFichaYCodigo(guion, carpeta)
    private val caminos = ComprobacionDeCamposVacios(guion)
    private val ensayo by lazy { EnsayoDelCodigo(guion, caminos) }
    private val paneles = PanelesEscritosAMano(carpeta.resolve("views.xml"))
    private val repasoDePaneles = ComprobacionDePaneles(guion, paneles)
    private val repasoDeAvisos = ComprobacionDeAvisos(guion, paneles)

    /** El código del trámite no se ejecuta hasta que lo demás está bien: con un guion a medias fallaría por eso. */
    private val fallos by lazy { (ComprobacionDelGuion.fallos(guion) + caminos.fallos() + fuentes.fallos() + repasoDePaneles.fallos() + repasoDeAvisos.fallos()).ifEmpty { ensayo.fallos() } }

    fun fallos(): List<String> = fallos

    /** Lo que solo puede resolver quien lee el recorrido. */
    fun dudas(): List<String> = caminos.dudas() + repasoDeAvisos.dudas()

    /** Lo que no impide generar. Las del ensayo, solo si no hay fallos: pedirlas es ejecutar el código del trámite. */
    fun advertencias(): List<String> {
        val sinEnsayar = if (fallos.isEmpty()) ensayo.advertencias() else emptyList()
        return sinEnsayar.map { "sin ensayar porque consulta la aplicación: $it" } + repasoDePaneles.advertencias()
    }

    fun quienTramita(): String = fuentes.quienTramita()
}

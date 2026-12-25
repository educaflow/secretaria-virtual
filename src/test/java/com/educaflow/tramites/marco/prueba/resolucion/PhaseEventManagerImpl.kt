package com.educaflow.tramites.marco.prueba.resolucion

import com.educaflow.subsystem.firmas.db.TareaFirma
import com.educaflow.subsystem.firmas.service.TareaFirmaNotifier
import com.educaflow.tramites.marco.prueba.Fase
import com.educaflow.tramites.marco.prueba.enCurso

/** La que queda apuntada en la tarea de firma, y a la que se avisa cuando se firma. */
internal class PhaseEventManagerImpl : Fase("RESOLUCION"), TareaFirmaNotifier {
    override fun notify(tareaFirma: TareaFirma, callBackData: Any) = enCurso.recibeLaFirma(tareaFirma, callBackData)
}

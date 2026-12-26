package com.educaflow.tramites.marco

import com.axelor.meta.CallMethod
import com.axelor.rpc.ActionRequest
import com.axelor.rpc.ActionResponse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Todas las pantallas generadas llaman a esta acción al abrirse: si nombra una clase o un método que no existe, se quedan sin botones. */
class AccionDeLasPantallasTest {

    @Test
    fun laAccion_llamaAUnMetodoQueExisteYSePuedeLlamar() {
        val llamada = llamadaDe("tramites-loQuePuede-action")

        val metodo = Class.forName(llamada.getAttribute("class")).getMethod(llamada.getAttribute("method"), ActionRequest::class.java, ActionResponse::class.java)

        assertTrue(metodo.isAnnotationPresent(CallMethod::class.java), "A $metodo le falta @CallMethod")
    }

    private fun llamadaDe(accion: String): Element {
        val acciones = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/java/com/educaflow/tramites/shared/system-template-views.xml")).getElementsByTagName("action-method")
        val laAccion = (0 until acciones.length).map { acciones.item(it) as Element }.single { it.getAttribute("name") == accion }
        return laAccion.getElementsByTagName("call").item(0) as Element
    }
}

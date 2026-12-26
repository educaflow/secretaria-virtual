package com.educaflow.tramites.marco

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

class TramitesTest {

    @Test
    fun todos_encuentraUnoPorCadaTramiteKt() {
        val ficheros = File("src/main/java/com/educaflow/tramites").walk().count { it.name == "Tramite.kt" }

        assertEquals(ficheros, GeneradorDeTramites.todos.size)
    }

    /**
     * Si solo falla esto, un fichero generado no es el que saldría ahora. Regenerar lo pone en verde **siempre**, también cuando lo que está mal es el marco: si no ha tocado `Tramite.kt`, lo ha cambiado el marco: revise el diff.
     *
     * Lee, ejecuta con expedientes inventados y compara con lo generado cada Tramite.kt de la aplicación.
     */
    @Test
    fun exigeQueTodoEsteAlDia_niHayFallosNiFicherosGeneradosDesfasados() {
        assertDoesNotThrow { GeneradorDeTramites.exigeQueTodoEsteAlDia() }
    }
}

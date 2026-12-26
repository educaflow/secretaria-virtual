package com.educaflow.tramites.marco.guion

import com.axelor.db.mapper.Mapper
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble
import com.educaflow.tramites.marco.vocabulario.Condicion
import com.educaflow.tramites.marco.vocabulario.alReves
import com.educaflow.tramites.marco.vocabulario.enFrase
import com.educaflow.tramites.marco.vocabulario.nunca
import com.educaflow.tramites.marco.vocabulario.todas
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.w3c.dom.NodeList
import javax.xml.parsers.DocumentBuilderFactory

/** Un campo del expediente que escribe la plantilla de un documento, y cuándo se ve el párrafo en el que está. */
internal class CampoImpreso<T : ExpedienteResoluble>(val campo: String, val siSeVe: Condicion<T>)

/** Si la plantilla ya cuenta con que el campo puede faltar, `visible="self.motivo != null"` o `${self.motivo ?: '-'}`, no hay que mirarlo [nunca]. */
internal fun <T : ExpedienteResoluble> camposQueImprime(modelo: Class<T>, plantilla: String): List<CampoImpreso<T>> {
    val xml = modelo.takeIf { plantilla.endsWith(".xml") }?.getResourceAsStream(plantilla) ?: return emptyList()
    val elementos = xml.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it) }.getElementsByTagName("*")
    return elementos.lista().filterIsInstance<Element>().flatMap { elemento -> impresosEn(elemento, modelo) }.distinctBy { it.campo to it.siSeVe.enFrase }
}

private fun <T : ExpedienteResoluble> impresosEn(elemento: Element, modelo: Class<T>): List<CampoImpreso<T>> {
    val visibles = generateSequence<Node>(elemento) { it.parentNode }.filterIsInstance<Element>().map { it.getAttribute("visible") }.filter { it.isNotEmpty() }.toList()
    return expresionesDe(elemento).flatMap { expresion -> camposDe(expresion).map { it to ('?' in expresion || visibles.any { visible -> it in camposDe(visible) }) } }.map { (campo, yaSeCuenta) ->
        CampoImpreso(campo, if (yaSeCuenta) nunca else visibles.map { seVe(it, modelo) }.todas())
    }
}

private fun expresionesDe(elemento: Element): List<String> {
    val textos = elemento.childNodes.lista().filter { it.nodeType == Node.TEXT_NODE }.map { it.nodeValue }
    return textos.flatMap { texto -> Regex("\\$\\{([^}]*)}").findAll(texto).map { it.groupValues[1] } } + elemento.getAttribute("nombreCampo")
}

private fun camposDe(expresion: String) = Regex("\\bself\\.(\\w+)").findAll(expresion).map { it.groupValues[1] }.toSet()

private fun NodeList.lista() = (0 until length).map { item(it) }

/** De `self.decision == paquete.Decision.DENEGAR` y de `self.urgente == true` se sabe cuándo se cumplen; de lo demás, no. */
private fun <T : ExpedienteResoluble> seVe(visible: String, modelo: Class<T>): Condicion<T> {
    val (campo, comparacion, valor) = Regex("\\s*self\\.(\\w+)\\s*([=!]=)\\s*([\\w.]+)\\s*").matchEntire(visible)?.destructured ?: return Condicion(visible, null) { true }
    val tipo = Mapper.of(modelo).getProperty(campo)?.javaType
    val valores: List<Any> = if (tipo?.isEnum == true) tipo.enumConstants.toList() else if (tipo == java.lang.Boolean::class.java) listOf(true, false) else emptyList()
    val pedido = valores.find { it.toString() == valor.substringAfterLast('.') } ?: return Condicion(visible, null) { true }
    val condicion = Condicion<T>("$campo es $pedido", null, setOf(campo), campo, setOf(pedido), if (tipo!!.isEnum) valores.toSet() + null else valores.toSet()) { Mapper.of(modelo).get(it, campo) == pedido }
    return if (comparacion == "==") condicion else condicion.alReves()
}

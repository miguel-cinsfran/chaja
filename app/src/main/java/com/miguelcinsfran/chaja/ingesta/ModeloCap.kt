package com.miguelcinsfran.chaja.ingesta

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.time.Instant
import javax.xml.parsers.DocumentBuilderFactory

class ErrorFormatoCap(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa)

data class EntradaRssCap(
    val titulo: String,
    val enlace: String,
    val identificador: String,
    val fechaPublicacion: Instant?
)

data class PuntoCap(
    val latitud: Double,
    val longitud: Double
)

// El polígono queda como lista de puntos en el orden del documento CAP; si el
// aviso trae varios, se concatenan en ese orden.
data class AvisoCap(
    val identificadorOficial: String,
    val remitente: String,
    val enviado: Instant,
    val estado: String,
    val tipoMensaje: String,
    val categoria: String,
    val evento: String,
    val respuesta: String,
    val urgencia: String,
    val severidad: String,
    val certeza: String,
    val inicio: Instant,
    val fin: Instant,
    val encabezado: String,
    val descripcion: String,
    val instruccion: String,
    val contacto: String,
    val zona: String,
    val poligono: List<PuntoCap>,
    val referencia: String
)

internal object LectorXmlCap {

    fun documento(xml: String): Document {
        if (xml.isBlank()) {
            throw ErrorFormatoCap("El documento XML está vacío.")
        }
        return try {
            fabrica().newDocumentBuilder().parse(InputSource(StringReader(xml)))
        } catch (e: ErrorFormatoCap) {
            throw e
        } catch (e: Exception) {
            throw ErrorFormatoCap("El documento XML no es válido.", e)
        }
    }

    // Sin DOCTYPE ni entidades externas: el XML llega de la red y no se acepta
    // que pida recursos fuera del propio texto.
    private fun fabrica(): DocumentBuilderFactory {
        val fabrica = DocumentBuilderFactory.newInstance()
        fabrica.isNamespaceAware = true
        val funciones = listOf(
            "http://apache.org/xml/features/disallow-doctype-decl" to true,
            "http://xml.org/sax/features/external-general-entities" to false,
            "http://xml.org/sax/features/external-parameter-entities" to false,
            "http://apache.org/xml/features/nonvalidating/load-external-dtd" to false
        )
        for ((nombre, valor) in funciones) {
            try {
                fabrica.setFeature(nombre, valor)
            } catch (e: Exception) {
                // No todos los parsers aceptan todas las funciones; se sigue
                // con las que sí acepta en lugar de fallar el documento entero.
            }
        }
        fabrica.isXIncludeAware = false
        fabrica.isExpandEntityReferences = false
        return fabrica
    }

    fun nombreLocal(elemento: Element): String {
        return elemento.localName ?: elemento.tagName.substringAfter(":")
    }

    fun hijos(elemento: Element, nombre: String): List<Element> {
        val encontrados = mutableListOf<Element>()
        val nodos = elemento.childNodes
        for (i in 0 until nodos.length) {
            val nodo = nodos.item(i)
            if (nodo is Element && nombreLocal(nodo) == nombre) {
                encontrados.add(nodo)
            }
        }
        return encontrados
    }

    fun descendientes(elemento: Element, nombre: String): List<Element> {
        val encontrados = mutableListOf<Element>()
        if (nombreLocal(elemento) == nombre) {
            encontrados.add(elemento)
        }
        val nodos = elemento.childNodes
        for (i in 0 until nodos.length) {
            val nodo = nodos.item(i)
            if (nodo is Element) {
                encontrados.addAll(descendientes(nodo, nombre))
            }
        }
        return encontrados
    }

    fun textoDirecto(elemento: Element, nombre: String): String? {
        return hijos(elemento, nombre).firstOrNull()?.textContent
    }
}

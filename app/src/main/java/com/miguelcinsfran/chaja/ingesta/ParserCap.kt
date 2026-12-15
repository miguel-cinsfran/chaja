package com.miguelcinsfran.chaja.ingesta

import org.w3c.dom.Element
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

object ParserCap {

    fun parsear(xml: String): AvisoCap {
        val documento = LectorXmlCap.documento(xml)
        val raiz = documento.documentElement
            ?: throw ErrorFormatoCap("El documento CAP no tiene raíz.")
        val info = elegirInfo(raiz)
        val areas = LectorXmlCap.hijos(info, "area")
        if (areas.isEmpty()) {
            throw ErrorFormatoCap("Falta el campo area en el documento CAP.")
        }

        return AvisoCap(
            identificadorOficial = obligatorio(
                LectorXmlCap.textoDirecto(raiz, "identifier"), "identifier"
            ),
            remitente = obligatorio(
                LectorXmlCap.textoDirecto(raiz, "sender"), "sender"
            ),
            enviado = instante(
                obligatorio(LectorXmlCap.textoDirecto(raiz, "sent"), "sent"), "sent"
            ),
            estado = obligatorio(
                LectorXmlCap.textoDirecto(raiz, "status"), "status"
            ),
            tipoMensaje = obligatorio(
                LectorXmlCap.textoDirecto(raiz, "msgType"), "msgType"
            ),
            categoria = opcional(LectorXmlCap.textoDirecto(info, "category")),
            evento = obligatorio(
                LectorXmlCap.textoDirecto(info, "event"), "event"
            ),
            respuesta = opcional(LectorXmlCap.textoDirecto(info, "responseType")),
            urgencia = opcional(LectorXmlCap.textoDirecto(info, "urgency")),
            severidad = obligatorio(
                LectorXmlCap.textoDirecto(info, "severity"), "severity"
            ),
            certeza = opcional(LectorXmlCap.textoDirecto(info, "certainty")),
            inicio = instante(
                obligatorio(LectorXmlCap.textoDirecto(info, "onset"), "onset"), "onset"
            ),
            fin = instante(
                obligatorio(LectorXmlCap.textoDirecto(info, "expires"), "expires"), "expires"
            ),
            encabezado = opcional(LectorXmlCap.textoDirecto(info, "headline")),
            descripcion = opcional(LectorXmlCap.textoDirecto(info, "description")),
            instruccion = opcional(LectorXmlCap.textoDirecto(info, "instruction")),
            contacto = opcional(LectorXmlCap.textoDirecto(info, "contact")),
            zona = obligatorio(
                LectorXmlCap.textoDirecto(areas.first(), "areaDesc"), "areaDesc"
            ),
            poligono = poligono(areas),
            referencia = opcional(LectorXmlCap.textoDirecto(raiz, "references"))
        )
    }

    private fun elegirInfo(raiz: Element): Element {
        val infos = LectorXmlCap.hijos(raiz, "info")
        if (infos.isEmpty()) {
            throw ErrorFormatoCap("Falta el campo info en el documento CAP.")
        }
        // Se toma el primer bloque en español; la muestra de la DMH trae uno solo.
        return infos.firstOrNull { info ->
            val idioma = LectorXmlCap.textoDirecto(info, "language")?.trim().orEmpty()
            idioma.startsWith("es", ignoreCase = true)
        } ?: infos.first()
    }

    private fun poligono(areas: List<Element>): List<PuntoCap> {
        val puntos = mutableListOf<PuntoCap>()
        for (area in areas) {
            for (poligono in LectorXmlCap.hijos(area, "polygon")) {
                val texto = poligono.textContent.trim()
                if (texto.isBlank()) {
                    continue
                }
                for (token in texto.split(Regex("\\s+"))) {
                    val partes = token.split(",")
                    if (partes.size != 2) {
                        throw ErrorFormatoCap("El polígono del aviso CAP no se puede interpretar.")
                    }
                    try {
                        puntos.add(PuntoCap(partes[0].toDouble(), partes[1].toDouble()))
                    } catch (e: NumberFormatException) {
                        throw ErrorFormatoCap("El polígono del aviso CAP no se puede interpretar.", e)
                    }
                }
            }
        }
        return puntos
    }

    private fun obligatorio(valor: String?, campo: String): String {
        val texto = valor?.trim()
        if (texto.isNullOrBlank()) {
            throw ErrorFormatoCap("Falta el campo $campo en el documento CAP.")
        }
        return texto
    }

    private fun opcional(valor: String?): String {
        return valor?.trim().orEmpty()
    }

    private fun instante(texto: String, campo: String): Instant {
        return try {
            OffsetDateTime.parse(texto).toInstant()
        } catch (e: DateTimeParseException) {
            throw ErrorFormatoCap("La fecha $campo no se puede interpretar.", e)
        }
    }
}

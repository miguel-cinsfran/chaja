package com.miguelcinsfran.chaja.ingesta

import org.w3c.dom.Element
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object IndiceRssCap {

    fun parsear(xml: String): List<EntradaRssCap> {
        val documento = LectorXmlCap.documento(xml)
        val raiz = documento.documentElement
            ?: throw ErrorFormatoCap("El índice RSS no tiene raíz.")
        return LectorXmlCap.descendientes(raiz, "item").map { item ->
            val identificador = LectorXmlCap.textoDirecto(item, "guid")?.trim().orEmpty()
            if (identificador.isBlank()) {
                throw ErrorFormatoCap("Una entrada del índice RSS no tiene identificador.")
            }
            val enlace = LectorXmlCap.textoDirecto(item, "link")?.trim().orEmpty()
            if (enlace.isBlank()) {
                throw ErrorFormatoCap("Una entrada del índice RSS no tiene enlace.")
            }
            EntradaRssCap(
                titulo = LectorXmlCap.textoDirecto(item, "title")?.trim().orEmpty(),
                enlace = enlace,
                identificador = identificador,
                fechaPublicacion = fechaPublicacion(item)
            )
        }
    }

    private fun fechaPublicacion(item: Element): Instant? {
        val texto = LectorXmlCap.textoDirecto(item, "pubDate")?.trim()
        if (texto.isNullOrBlank()) {
            return null
        }
        return try {
            ZonedDateTime.parse(texto, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
        } catch (e: DateTimeParseException) {
            null
        }
    }
}

package com.miguelcinsfran.chaja.ingesta

import com.miguelcinsfran.chaja.LugaresParaguay
import org.jsoup.Jsoup
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class AvisoDmh(
    val fenomeno: String,
    val fechaEmision: Instant,
    val zonaCobertura: String,
    val departamentos: List<String>,
    val texto: String
)

class ErrorFormatoDmh(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa)

object ParserDmh {

    private val espacios = Regex("\\s+")
    private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val formatoHora = DateTimeFormatter.ofPattern("HH:mm:ss")
    private val zonaAmericaAsuncion = ZoneId.of("America/Asuncion")

    fun parsearOpcional(html: String): AvisoDmh? {
        // El texto del cuerpo no incluye los comentarios, así que la frase de
        // ausencia solo cuenta cuando está visible en la página.
        if (Jsoup.parse(html).body().text().contains("No hay aviso meteorológico vigente.")) {
            return null
        }
        return parsear(html)
    }

    fun parsear(html: String): AvisoDmh {
        if (html.isBlank()) {
            throw ErrorFormatoDmh("La página de avisos está vacía.")
        }
        val documento = Jsoup.parse(html)
        // Los comentarios no son elementos, así que el bloque comentado de la
        // página queda fuera de esta búsqueda por etiquetas visibles.
        val bloques = documento.select("h1, h2, h3, h4, h5, h6, p")
            .map { normalizarEspacios(it.text()) }

        val fenomeno = valorObligatorio(bloques, "Fenómeno esperado")
        val fechaTexto = valorObligatorio(bloques, "Fecha")
        val horaTexto = normalizarEspacios(
            valorObligatorio(bloques, "Hora de emisión").replace(Regex("H\\.O\\.P\\.?"), "")
        )
        val zonaCobertura = valorObligatorio(bloques, "Zona de cobertura")
        val departamentosTexto = valorObligatorio(bloques, "Departamentos afectados")

        val indiceHora = bloques.indexOfFirst { esEtiqueta(it, "Hora de emisión") }
        val indiceZona = bloques.indexOfFirst { esEtiqueta(it, "Zona de cobertura") }
        if (indiceHora < 0 || indiceZona < 0 || indiceZona <= indiceHora) {
            throw ErrorFormatoDmh("La página no tiene la estructura de un aviso de la DMH.")
        }
        val texto = bloques.subList(indiceHora + 1, indiceZona)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .let { normalizarEspacios(it) }
        if (texto.isBlank()) {
            throw ErrorFormatoDmh("Falta el texto del aviso en la página de la DMH.")
        }

        val departamentos = reconocerDepartamentos(departamentosTexto)
        if (departamentos.isEmpty()) {
            throw ErrorFormatoDmh("La página de la DMH no nombra ningún departamento reconocido.")
        }

        val fechaEmision = try {
            val fecha = LocalDate.parse(fechaTexto, formatoFecha)
            val hora = LocalTime.parse(horaTexto, formatoHora)
            LocalDateTime.of(fecha, hora).atZone(zonaAmericaAsuncion).toInstant()
        } catch (e: DateTimeParseException) {
            throw ErrorFormatoDmh("La fecha o la hora de emisión no se pueden interpretar.", e)
        }

        return AvisoDmh(
            fenomeno = fenomeno,
            fechaEmision = fechaEmision,
            zonaCobertura = zonaCobertura,
            departamentos = departamentos,
            texto = texto
        )
    }

    private fun valorObligatorio(bloques: List<String>, etiqueta: String): String {
        val valor = bloques.firstOrNull { esEtiqueta(it, etiqueta) }
            ?.removePrefix("$etiqueta:")
            ?.let { normalizarEspacios(it) }
        if (valor.isNullOrBlank()) {
            throw ErrorFormatoDmh("Falta el campo $etiqueta en la página de la DMH.")
        }
        return valor
    }

    private fun esEtiqueta(bloque: String, etiqueta: String): Boolean {
        return bloque.startsWith("$etiqueta:")
    }

    private fun reconocerDepartamentos(texto: String): List<String> {
        val textoNormalizado = Normalizer.normalize(texto, Normalizer.Form.NFC)
        return LugaresParaguay.todos.filter { lugar ->
            val termino = if (lugar == "Asunción (capital)") "Asunción" else lugar
            val terminoNormalizado = Normalizer.normalize(termino, Normalizer.Form.NFC)
            textoNormalizado.contains(terminoNormalizado, ignoreCase = true)
        }
    }

    private fun normalizarEspacios(texto: String): String {
        return texto.replace(espacios, " ").trim()
    }
}

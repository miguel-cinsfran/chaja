package com.miguelcinsfran.chaja.ingesta

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ErrorDescargaDmh(val codigoHttp: Int? = null, causa: Throwable? = null) : Exception(
    if (codigoHttp != null) {
        "La página de avisos de la DMH respondió con el código $codigoHttp."
    } else {
        "No se pudo descargar la página de avisos de la DMH."
    },
    causa
)

object ClienteDmh {

    const val URL_AVISOS = "https://www.meteorologia.gov.py/avisos/"
    const val AGENTE = "chaja/0.1.0-beta.1 (Android)"
    const val ACEPTA_HTML = "text/html,application/xhtml+xml"
    const val ACEPTA_CAP = "application/rss+xml, application/xml, text/xml"
    const val TIEMPO_CONEXION_MS = 10_000
    const val TIEMPO_LECTURA_MS = 20_000

    fun descargar(url: String = URL_AVISOS, acepta: String = ACEPTA_HTML): String {
        var conexion: HttpURLConnection? = null
        try {
            conexion = URL(url).openConnection() as? HttpURLConnection
                ?: throw ErrorDescargaDmh()
            val conexionHttp = conexion
            conexionHttp.requestMethod = "GET"
            conexionHttp.connectTimeout = TIEMPO_CONEXION_MS
            conexionHttp.readTimeout = TIEMPO_LECTURA_MS
            conexionHttp.setRequestProperty("User-Agent", AGENTE)
            conexionHttp.setRequestProperty("Accept", acepta)
            val codigo = conexionHttp.responseCode
            if (codigo !in 200..299) {
                throw ErrorDescargaDmh(codigoHttp = codigo)
            }
            return conexionHttp.inputStream.readBytes().toString(Charsets.UTF_8)
        } catch (e: ErrorDescargaDmh) {
            throw e
        } catch (e: IOException) {
            throw ErrorDescargaDmh(causa = e)
        } finally {
            conexion?.disconnect()
        }
    }
}

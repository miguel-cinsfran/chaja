package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.ClienteDmh
import com.miguelcinsfran.chaja.ingesta.ErrorDescargaDmh
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.net.ServerSocket

internal class PeticionCapturada {
    var metodo: String? = null
    var ruta: String? = null
    var userAgent: String? = null
    var accept: String? = null
}

internal fun conServidorLocal(
    cuerpo: ByteArray,
    codigo: Int = 200,
    bloque: (String, PeticionCapturada) -> Unit
) {
    val captura = PeticionCapturada()
    val servidor = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    servidor.createContext("/") { intercambio ->
        captura.metodo = intercambio.requestMethod
        captura.ruta = intercambio.requestURI.path
        captura.userAgent = intercambio.requestHeaders.getFirst("User-Agent")
        captura.accept = intercambio.requestHeaders.getFirst("Accept")
        intercambio.responseHeaders.set("Content-Type", "text/html; charset=utf-8")
        intercambio.sendResponseHeaders(codigo, cuerpo.size.toLong())
        intercambio.responseBody.use { it.write(cuerpo) }
    }
    servidor.start()
    try {
        bloque("http://127.0.0.1:${servidor.address.port}/avisos/", captura)
    } finally {
        servidor.stop(0)
    }
}

class ClienteDmhTest {

    @Test
    fun constantesCoincidenConLoFijado() {
        assertEquals("https://www.meteorologia.gov.py/avisos/", ClienteDmh.URL_AVISOS)
        assertEquals("chaja/0.1.0-beta.1 (Android)", ClienteDmh.AGENTE)
        assertEquals(10_000, ClienteDmh.TIEMPO_CONEXION_MS)
        assertEquals(20_000, ClienteDmh.TIEMPO_LECTURA_MS)
    }

    @Test
    fun descargaConGetUserAgentAcceptYDevuelveElCuerpoEnUtf8() {
        val cuerpo = "Fenómeno esperado: Concepción, ñandú."

        var texto: String? = null
        var capturaRef: PeticionCapturada? = null
        conServidorLocal(cuerpo.toByteArray(Charsets.UTF_8)) { url, captura ->
            texto = ClienteDmh.descargar(url)
            capturaRef = captura
        }

        assertEquals(cuerpo, texto)
        assertEquals("GET", capturaRef!!.metodo)
        assertEquals("/avisos/", capturaRef!!.ruta)
        assertEquals("chaja/0.1.0-beta.1 (Android)", capturaRef!!.userAgent)
        assertEquals("text/html,application/xhtml+xml", capturaRef!!.accept)
    }

    @Test
    fun respuesta500ProduceErrorDescargaConElCodigoHttp() {
        val error = assertThrows(ErrorDescargaDmh::class.java) {
            conServidorLocal("error".toByteArray(Charsets.UTF_8), codigo = 500) { url, _ ->
                ClienteDmh.descargar(url)
            }
        }

        assertEquals(500, error.codigoHttp)
    }

    @Test
    fun conexionRechazadaProduceErrorDescargaSinCodigoHttpYConCausa() {
        val puerto = ServerSocket(0).use { it.localPort }

        val error = assertThrows(ErrorDescargaDmh::class.java) {
            ClienteDmh.descargar("http://127.0.0.1:$puerto/avisos/")
        }

        assertNull(error.codigoHttp)
        assertTrue(error.cause != null)
    }
}

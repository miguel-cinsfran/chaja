package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.ClienteDmh
import com.miguelcinsfran.chaja.ingesta.ErrorDescargaDmh
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ClienteCapTest {

    @Test
    fun constantesDeAceptacionCoincidenConLoFijado() {
        assertEquals("text/html,application/xhtml+xml", ClienteDmh.ACEPTA_HTML)
        assertEquals("application/rss+xml, application/xml, text/xml", ClienteDmh.ACEPTA_CAP)
    }

    @Test
    fun descargaCapConGetRutaAgenteAcceptCapYDevuelveElCuerpoEnUtf8() {
        val cuerpo = "<alert> Fenómeno esperado: Concepción, ñandú. </alert>"

        var texto: String? = null
        var capturaRef: PeticionCapturada? = null
        conServidorLocal(cuerpo.toByteArray(Charsets.UTF_8)) { url, captura ->
            texto = ClienteDmh.descargar(url, ClienteDmh.ACEPTA_CAP)
            capturaRef = captura
        }

        assertEquals(cuerpo, texto)
        assertEquals("GET", capturaRef!!.metodo)
        assertEquals("/avisos/", capturaRef!!.ruta)
        assertEquals("chaja/0.1.0-beta.1 (Android)", capturaRef!!.userAgent)
        assertEquals("application/rss+xml, application/xml, text/xml", capturaRef!!.accept)
    }

    @Test
    fun respuesta500ConAcceptCapProduceErrorDescargaConElCodigoHttp() {
        val error = assertThrows(ErrorDescargaDmh::class.java) {
            conServidorLocal("error".toByteArray(Charsets.UTF_8), codigo = 500) { url, _ ->
                ClienteDmh.descargar(url, ClienteDmh.ACEPTA_CAP)
            }
        }

        assertEquals(500, error.codigoHttp)
    }
}

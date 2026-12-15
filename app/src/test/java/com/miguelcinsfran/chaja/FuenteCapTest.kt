package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.ErrorDescargaDmh
import com.miguelcinsfran.chaja.ingesta.ErrorFormatoCap
import com.miguelcinsfran.chaja.ingesta.FuenteCap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FuenteCapTest {

    @Test
    fun obtenerPidePrimeroElIndiceYDescargaLosEnlacesEnOrden() {
        val rss = recurso("/cap/rss-2026-12-15.xml")
        val cap = recurso("/cap/cap-2026-12-13.xml")
        val llamadas = mutableListOf<String>()

        val avisos = FuenteCap.obtener { url ->
            llamadas.add(url)
            if (url == "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml") {
                rss
            } else {
                cap
            }
        }

        assertEquals(7, avisos.size)
        assertEquals("urn:oid:2.49.0.1.600.0.2026.12.13.12.42.8", avisos[0].identificadorOficial)
        assertEquals(
            listOf(
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-12-42-08.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-11-46-28.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-10-03-05-13.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-10-03-03-26.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-07-18-25-41.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-07-18-23-18.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-11-30-19-44-43.xml"
            ),
            llamadas
        )
    }

    @Test
    fun errorDeDescargaSePropagaYSeDetieneSinDevolverListaParcial() {
        val rss = recurso("/cap/rss-2026-12-15.xml")
        val llamadas = mutableListOf<String>()

        assertThrows(ErrorDescargaDmh::class.java) {
            FuenteCap.obtener { url ->
                llamadas.add(url)
                if (url == "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml") {
                    rss
                } else if (url == "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-12-42-08.xml") {
                    recurso("/cap/cap-2026-12-13.xml")
                } else {
                    throw ErrorDescargaDmh(codigoHttp = 500)
                }
            }
        }

        assertEquals(
            listOf(
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-12-42-08.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-11-46-28.xml"
            ),
            llamadas
        )
    }

    @Test
    fun xmlInvalidoSePropagaYSeDetieneSinDevolverListaParcial() {
        val rss = recurso("/cap/rss-2026-12-15.xml")
        val llamadas = mutableListOf<String>()

        assertThrows(ErrorFormatoCap::class.java) {
            FuenteCap.obtener { url ->
                llamadas.add(url)
                if (url == "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml") {
                    rss
                } else if (url == "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-12-42-08.xml") {
                    recurso("/cap/cap-2026-12-13.xml")
                } else {
                    "<cap:alert>"
                }
            }
        }

        assertEquals(
            listOf(
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/rss.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-12-42-08.xml",
                "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-11-46-28.xml"
            ),
            llamadas
        )
    }

    private fun recurso(ruta: String): String {
        return javaClass.getResourceAsStream(ruta)!!.readBytes().toString(Charsets.UTF_8)
    }
}

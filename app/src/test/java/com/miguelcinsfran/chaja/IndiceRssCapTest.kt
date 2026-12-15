package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.ErrorFormatoCap
import com.miguelcinsfran.chaja.ingesta.IndiceRssCap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class IndiceRssCapTest {

    @Test
    fun muestraRealDevuelveSieteEntradasConLaPrimeraUrl() {
        val xml = javaClass.getResourceAsStream("/cap/rss-2026-12-15.xml")!!.readBytes().toString(Charsets.UTF_8)

        val entradas = IndiceRssCap.parsear(xml)

        assertEquals(7, entradas.size)
        assertEquals("Sistemas de tormentas", entradas[0].titulo)
        assertEquals(
            "https://cap-sources.s3.amazonaws.com/py-dmh-es/2026-12-13-12-42-08.xml",
            entradas[0].enlace
        )
        assertEquals("urn:oid:2.49.0.1.600.0.2026.12.13.12.42.8", entradas[0].identificador)
        assertEquals(Instant.parse("2026-12-13T12:42:08Z"), entradas[0].fechaPublicacion)
    }

    @Test
    fun siFaltaGuidOLinkLanza() {
        assertThrows(ErrorFormatoCap::class.java) {
            IndiceRssCap.parsear(rss(guid = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            IndiceRssCap.parsear(rss(link = null))
        }
    }

    @Test
    fun siPubDateNoSePuedeParsearSeIgnora() {
        val entradas = IndiceRssCap.parsear(rss(pubDate = "no es una fecha"))

        assertEquals(1, entradas.size)
        assertNull(entradas[0].fechaPublicacion)
    }

    @Test
    fun siElXmlEsInvalidoLanza() {
        assertThrows(ErrorFormatoCap::class.java) {
            IndiceRssCap.parsear("<rss><channel><item>")
        }
    }

    private fun rss(
        guid: String? = "urn:oid:2.49.0.1.600.0.2026.12.13.12.42.8",
        link: String? = "https://ejemplo.test/aviso.xml",
        pubDate: String? = "Sun, 13 Dec 2026 12:42:08 +0000"
    ): String {
        val guidXml = if (guid == null) "" else "<guid>$guid</guid>"
        val linkXml = if (link == null) "" else "<link>$link</link>"
        val pubDateXml = if (pubDate == null) "" else "<pubDate>$pubDate</pubDate>"
        return """
            <rss version="2.0"><channel>
            <item><title>Sistemas de tormentas</title>$linkXml$guidXml$pubDateXml</item>
            </channel></rss>
        """.trimIndent()
    }
}

package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.ErrorFormatoCap
import com.miguelcinsfran.chaja.ingesta.ParserCap
import com.miguelcinsfran.chaja.ingesta.PuntoCap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ParserCapTest {

    @Test
    fun muestraRealDevuelveElAvisoCapConSusCamposExactos() {
        val xml = javaClass.getResourceAsStream("/cap/cap-2026-12-13.xml")!!.readBytes().toString(Charsets.UTF_8)

        val aviso = ParserCap.parsear(xml)

        assertEquals("urn:oid:2.49.0.1.600.0.2026.12.13.12.42.8", aviso.identificadorOficial)
        assertEquals("pronosticos@meteorologia.gov.py", aviso.remitente)
        assertEquals(Instant.parse("2026-12-13T12:42:08Z"), aviso.enviado)
        assertEquals("Actual", aviso.estado)
        assertEquals("Alert", aviso.tipoMensaje)
        assertEquals("Met", aviso.categoria)
        assertEquals("Lluvia, granizo y tormentas electricas", aviso.evento)
        assertEquals("Prepare", aviso.respuesta)
        assertEquals("Expected", aviso.urgencia)
        assertEquals("Severe", aviso.severidad)
        assertEquals("Likely", aviso.certeza)
        assertEquals(Instant.parse("2026-12-13T11:50:00Z"), aviso.inicio)
        assertEquals(Instant.parse("2026-12-16T06:00:00Z"), aviso.fin)
        assertEquals("Sistemas de tormentas", aviso.encabezado)
        assertTrue(aviso.descripcion.contains("• Lluvias: Acumulados de entre 60 y 100 mm"))
        assertTrue(aviso.descripcion.contains("\n• Vientos:"))
        assertFalse(aviso.descripcion == aviso.encabezado)
        assertTrue(aviso.instruccion.contains("sen.gov.py"))
        assertEquals("pronosticos@meteorologia.gov.py", aviso.contacto)
        assertEquals("Mapa 1 - Naranja", aviso.zona)
        assertFalse(aviso.poligono.isEmpty())
        assertEquals(PuntoCap(-24.3463, -54.2597), aviso.poligono[0])
        assertEquals("", aviso.referencia)
    }

    @Test
    fun fechasConZSeConviertenAInstant() {
        val aviso = ParserCap.parsear(
            cap(
                sent = "2026-12-13T12:42:08Z",
                onset = "2026-12-13T11:50:00Z",
                expires = "2026-12-16T06:00:00Z",
                descripcion = "Primera línea.\nSegunda línea."
            )
        )

        assertEquals(Instant.parse("2026-12-13T12:42:08Z"), aviso.enviado)
        assertEquals(Instant.parse("2026-12-13T11:50:00Z"), aviso.inicio)
        assertEquals(Instant.parse("2026-12-16T06:00:00Z"), aviso.fin)
        assertEquals("Primera línea.\nSegunda línea.", aviso.descripcion)
        assertEquals(listOf(PuntoCap(-24.0, -54.0), PuntoCap(-24.1, -54.1)), aviso.poligono)
    }

    @Test
    fun siFaltaUnCampoObligatorioLanza() {
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(identifier = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(sender = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(sent = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(status = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(msgType = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(event = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(severity = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(onset = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(expires = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(area = null))
        }
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear(cap(info = false))
        }
    }

    @Test
    fun siElXmlEsInvalidoLanza() {
        assertThrows(ErrorFormatoCap::class.java) {
            ParserCap.parsear("<cap:alert>")
        }
    }

    private fun cap(
        identifier: String? = "urn:oid:2.49.0.1.600.0.2026.12.13.12.42.8",
        sender: String? = "pronosticos@meteorologia.gov.py",
        sent: String? = "2026-12-13T09:42:08-03:00",
        status: String? = "Actual",
        msgType: String? = "Alert",
        event: String? = "Lluvia, granizo y tormentas electricas",
        severity: String? = "Severe",
        onset: String? = "2026-12-13T08:50:00-03:00",
        expires: String? = "2026-12-16T03:00:00-03:00",
        area: String? = "<cap:area><cap:areaDesc>Zona de prueba</cap:areaDesc>" +
            "<cap:polygon>-24.0,-54.0 -24.1,-54.1</cap:polygon></cap:area>",
        info: Boolean = true,
        descripcion: String = "Primera línea."
    ): String {
        fun etiqueta(nombre: String, valor: String?): String {
            return if (valor == null) "" else "<cap:$nombre>$valor</cap:$nombre>"
        }
        val infoXml = if (!info) {
            ""
        } else {
            """
            <cap:info>
            <cap:language>es</cap:language>
            <cap:category>Met</cap:category>
            ${etiqueta("event", event)}
            <cap:responseType>Prepare</cap:responseType>
            <cap:urgency>Expected</cap:urgency>
            ${etiqueta("severity", severity)}
            <cap:certainty>Likely</cap:certainty>
            ${etiqueta("onset", onset)}
            ${etiqueta("expires", expires)}
            <cap:headline>Sistemas de tormentas</cap:headline>
            <cap:description>$descripcion</cap:description>
            <cap:instruction>- Disponible en https://www.sen.gov.py/.</cap:instruction>
            <cap:contact>pronosticos@meteorologia.gov.py</cap:contact>
            ${area ?: ""}
            </cap:info>
            """.trimIndent()
        }
        return """
            <cap:alert xmlns:cap="urn:oasis:names:tc:emergency:cap:1.2">
            ${etiqueta("identifier", identifier)}
            ${etiqueta("sender", sender)}
            ${etiqueta("sent", sent)}
            ${etiqueta("status", status)}
            ${etiqueta("msgType", msgType)}
            $infoXml
            </cap:alert>
        """.trimIndent()
    }
}

package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.ErrorFormatoDmh
import com.miguelcinsfran.chaja.ingesta.ParserDmh
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class ParserDmhTest {

    @Test
    fun muestraRealDevuelveElAvisoConSusCamposExactos() {
        val html = javaClass.getResourceAsStream("/dmh/avisos-2026-12-15.html")!!.readBytes().toString(Charsets.UTF_8)

        val aviso = ParserDmh.parsear(html)

        assertEquals(
            "Lluvias intensas con tormentas eléctricas moderadas a fuertes y ráfagas de vientos moderadas a fuertes.",
            aviso.fenomeno
        )
        assertEquals(Instant.parse("2026-12-15T13:34:07Z"), aviso.fechaEmision)
        assertEquals("Norte de la región Oriental y noreste de la Occidental.", aviso.zonaCobertura)
        assertEquals(listOf("Alto Paraguay", "Amambay", "Concepción"), aviso.departamentos)
        assertEquals(
            "Celdas de tormentas continúan afectando a la zona de cobertura, por lo que es probable que se generen fenómenos de tiempo severo de forma puntual el resto de la mañana de hoy, martes 15.",
            aviso.texto
        )
    }

    @Test
    fun parsearOpcionalConLaMuestraVigenteDevuelveElMismoAvisoQueParsear() {
        val html = javaClass.getResourceAsStream("/dmh/avisos-2026-12-15.html")!!.readBytes().toString(Charsets.UTF_8)

        val aviso = ParserDmh.parsearOpcional(html)

        assertEquals(ParserDmh.parsear(html), aviso)
    }

    @Test
    fun parsearOpcionalSinAvisoVigenteDevuelveNull() {
        val html = javaClass.getResourceAsStream("/dmh/avisos-sin-vigencia-2026-12-15.html")!!.readBytes()
            .toString(Charsets.UTF_8)

        assertNull(ParserDmh.parsearOpcional(html))
    }

    @Test
    fun parsearOpcionalConHtmlVacioLanzaErrorFormatoDmh() {
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsearOpcional("")
        }
    }

    @Test
    fun fraseDeAusenciaSoloEnUnComentarioNoCuentaComoAusencia() {
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsearOpcional(
                "<html><body><!-- No hay aviso meteorológico vigente. --><p>Hola mundo.</p></body></html>"
            )
        }
    }

    @Test
    fun departamentosSeReconocenEnElOrdenDeLaListaSinRepetidosYAsuncionEsLaCapital() {
        val aviso = ParserDmh.parsear(
            html(departamentos = "Concepción, Asunción, norte de Amambay, Concepción, Alto Paraguay.")
        )

        assertEquals(
            listOf("Asunción (capital)", "Alto Paraguay", "Amambay", "Concepción"),
            aviso.departamentos
        )
    }

    @Test
    fun ignoraLosComentariosDeLaPagina() {
        val falso = """
            <!--
            <h3>Fenómeno esperado: Fenómeno falso.</h3>
            <p><strong>Fecha:</strong> 01/01/2000</p>
            <p><strong>Hora de emisión:</strong> 00:00:00 H.O.P.</p>
            <p>Texto falso.</p>
            <p><strong>Zona de cobertura:</strong> Zona falsa.</p>
            <p><strong>Departamentos afectados:</strong> Central.</p>
            -->
        """.trimIndent()

        val aviso = ParserDmh.parsear(falso + html())

        assertEquals("Lluvias intensas.", aviso.fenomeno)
        assertEquals(Instant.parse("2026-12-15T13:34:07Z"), aviso.fechaEmision)
        assertEquals("Celdas de tormentas.", aviso.texto)
        assertEquals(listOf("Concepción"), aviso.departamentos)
    }

    @Test
    fun sinDepartamentosReconocidosFalla() {
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsear(html(departamentos = "Un lugar que no existe."))
        }
    }

    @Test
    fun siFaltaUnCampoObligatorioFalla() {
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsear(html(zona = null))
        }
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsear(html(fenomeno = ""))
        }
    }

    @Test
    fun siLaFechaOLaHoraNoSePuedenInterpretarFalla() {
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsear(html(fecha = "no es una fecha"))
        }
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsear(html(hora = "sin hora"))
        }
    }

    @Test
    fun siLaPaginaNoTieneLaEstructuraDeUnAvisoFalla() {
        assertThrows(ErrorFormatoDmh::class.java) {
            ParserDmh.parsear("<html><body><p>Hola mundo.</p></body></html>")
        }
    }

    private fun html(
        fenomeno: String = "Lluvias intensas.",
        fecha: String = "15/12/2026",
        hora: String = "10:34:07 H.O.P.",
        texto: String = "Celdas de tormentas.",
        zona: String? = "Norte.",
        departamentos: String = "Concepción."
    ): String {
        val zonaHtml = if (zona == null) "" else "<p><strong>Zona de cobertura:</strong> $zona</p>"
        return """
            <html><body>
            <h3>Fenómeno esperado: $fenomeno</h3>
            <div>
            <p><strong>Fecha:</strong> $fecha</p>
            <p><strong>Hora de emisión:</strong> $hora</p>
            <p>$texto</p>
            $zonaHtml
            <p><strong>Departamentos afectados:</strong> $departamentos</p>
            </div>
            </body></html>
        """.trimIndent()
    }
}

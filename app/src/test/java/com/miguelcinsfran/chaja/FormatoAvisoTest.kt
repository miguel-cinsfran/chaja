package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.aviso.FormatoAviso
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class FormatoAvisoTest {

    private val instante = Instant.parse("2026-12-15T14:00:00Z")

    @Test
    fun fechaConocidaEnAmericaAsuncion() {
        assertEquals(
            "15/12/2026 11:00",
            FormatoAviso.fecha(instante, ZoneId.of("America/Asuncion"))
        )
    }

    @Test
    fun fechaEnUtc() {
        assertEquals(
            "15/12/2026 14:00",
            FormatoAviso.fecha(instante, ZoneId.of("UTC"))
        )
    }

    @Test
    fun elMismoInstanteCambiaConLaZona() {
        assertEquals(
            "15/12/2026 11:00",
            FormatoAviso.fecha(instante, ZoneId.of("America/Asuncion"))
        )
        assertEquals(
            "15/12/2026 14:00",
            FormatoAviso.fecha(instante, ZoneId.of("UTC"))
        )
    }
}

package com.miguelcinsfran.chaja

import org.junit.Assert.assertEquals
import org.junit.Test

class NavegacionTest {

    @Test
    fun destinosSonAvisosConfiguracionAyudaEnEseOrden() {
        assertEquals(
            listOf("Avisos", "Configuración", "Ayuda"),
            Destino.entries.map { it.titulo }
        )
    }
}

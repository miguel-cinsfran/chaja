package com.miguelcinsfran.chaja

import org.junit.Assert.assertEquals
import org.junit.Test

class NavegacionTest {

    @Test
    fun destinosSonAvisosConfiguracionAyudaEnEseOrden() {
        assertEquals(
            listOf(R.string.titulo_avisos, R.string.titulo_configuracion, R.string.titulo_ayuda),
            Destino.entries.map { it.tituloRes }
        )
    }
}

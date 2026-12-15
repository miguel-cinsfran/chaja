package com.miguelcinsfran.chaja

import org.junit.Assert.assertEquals
import org.junit.Test

class LugaresTest {

    @Test
    fun listaDeLugaresEsLaCapitalYLos17Departamentos() {
        val esperados = listOf(
            "Asunción (capital)",
            "Alto Paraguay",
            "Alto Paraná",
            "Amambay",
            "Boquerón",
            "Caaguazú",
            "Caazapá",
            "Canindeyú",
            "Central",
            "Concepción",
            "Cordillera",
            "Guairá",
            "Itapúa",
            "Misiones",
            "Ñeembucú",
            "Paraguarí",
            "Presidente Hayes",
            "San Pedro"
        )
        assertEquals(18, LugaresParaguay.todos.size)
        assertEquals(18, LugaresParaguay.todos.distinct().size)
        assertEquals("Asunción (capital)", LugaresParaguay.todos.first())
        assertEquals(esperados, LugaresParaguay.todos)
    }
}

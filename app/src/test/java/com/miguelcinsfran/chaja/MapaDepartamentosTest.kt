package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ubicacion.MapaDepartamentos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class MapaDepartamentosTest {

    @Test
    fun empaquetadoTiene18Departamentos() {
        val lista = MapaDepartamentos.parsearGeoJson(leerEmpaquetado())
        assertEquals(18, lista.size)
        assertEquals(LugaresParaguay.todos.toSet(), lista.map { it.nombre }.toSet())
    }

    @Test
    fun cincoCiudadesResuelvenASuDepartamento() {
        val lista = MapaDepartamentos.parsearGeoJson(leerEmpaquetado())
        val casos = listOf(
            Triple(-25.28, -57.63, "Asunción (capital)"),
            Triple(-25.34, -57.51, "Central"),
            Triple(-27.33, -55.87, "Itapúa"),
            Triple(-22.34, -60.04, "Boquerón"),
            Triple(-23.41, -57.43, "Concepción")
        )
        casos.forEach { (latitud, longitud, esperado) ->
            assertEquals(esperado, MapaDepartamentos.departamentoDe(lista, latitud, longitud))
        }
    }

    @Test
    fun puntosFueraDeParaguayDevuelvenNull() {
        val lista = MapaDepartamentos.parsearGeoJson(leerEmpaquetado())
        assertNull(MapaDepartamentos.departamentoDe(lista, 0.0, -70.0))
        assertNull(MapaDepartamentos.departamentoDe(lista, -25.28, -40.0))
    }

    @Test
    fun poligonoConHuecoNoAsignaElHueco() {
        val texto = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": { "shapeName": "CENTRAL" },
                  "geometry": {
                    "type": "Polygon",
                    "coordinates": [
                      [[0, 0], [10, 0], [10, 10], [0, 10], [0, 0]],
                      [[4, 4], [6, 4], [6, 6], [4, 6], [4, 4]]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val lista = MapaDepartamentos.parsearGeoJson(texto)
        assertEquals("Central", MapaDepartamentos.departamentoDe(lista, 2.0, 2.0))
        assertNull(MapaDepartamentos.departamentoDe(lista, 5.0, 5.0))
    }

    @Test
    fun multipoligonoResuelveCualquieraDeSusPartes() {
        val texto = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": { "shapeName": "ITAPUA" },
                  "geometry": {
                    "type": "MultiPolygon",
                    "coordinates": [
                      [[[20, 0], [30, 0], [30, 10], [20, 10], [20, 0]]],
                      [[[40, 0], [50, 0], [50, 10], [40, 10], [40, 0]]]
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val lista = MapaDepartamentos.parsearGeoJson(texto)
        assertEquals("Itapúa", MapaDepartamentos.departamentoDe(lista, 5.0, 25.0))
        assertEquals("Itapúa", MapaDepartamentos.departamentoDe(lista, 5.0, 45.0))
        assertNull(MapaDepartamentos.departamentoDe(lista, 5.0, 35.0))
    }

    private fun leerEmpaquetado(): String {
        val desdeRaiz = "app/src/main/assets/limites/py-adm1.geojson"
        val desdeApp = "src/main/assets/limites/py-adm1.geojson"
        var directorio: File? = File(System.getProperty("user.dir")).canonicalFile
        while (directorio != null) {
            val porRaiz = File(directorio, desdeRaiz)
            if (porRaiz.isFile) {
                return porRaiz.readText(Charsets.UTF_8)
            }
            val porApp = File(directorio, desdeApp)
            if (porApp.isFile) {
                return porApp.readText(Charsets.UTF_8)
            }
            directorio = directorio.parentFile
        }
        throw AssertionError(
            "No se encontró py-adm1.geojson buscando hacia arriba desde ${System.getProperty("user.dir")}."
        )
    }
}

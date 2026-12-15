package com.miguelcinsfran.chaja.ubicacion

import org.json.JSONArray
import org.json.JSONObject

const val ARCHIVO_LIMITES = "limites/py-adm1.geojson"

data class Punto(val longitud: Double, val latitud: Double)

// Cada polígono es una lista de anillos: el primero es el exterior y el
// resto son huecos.
data class DepartamentoLimite(
    val nombre: String,
    val poligonos: List<List<List<Punto>>>
)

object MapaDepartamentos {

    private val nombresPorShapeName = mapOf(
        "ASUNCION" to "Asunción (capital)",
        "ALTO PARAGUAY" to "Alto Paraguay",
        "ALTO PARANA" to "Alto Paraná",
        "AMAMBAY" to "Amambay",
        "BOQUERON" to "Boquerón",
        "CAAGUAZU" to "Caaguazú",
        "CAAZAPA" to "Caazapá",
        "CANINDEYU" to "Canindeyú",
        "CENTRAL" to "Central",
        "CONCEPCION" to "Concepción",
        "CORDILLERA" to "Cordillera",
        "GUAIRA" to "Guairá",
        "ITAPUA" to "Itapúa",
        "MISIONES" to "Misiones",
        "ÑEEMBUCU" to "Ñeembucú",
        "PARAGUARI" to "Paraguarí",
        "PRESIDENTE HAYES" to "Presidente Hayes",
        "SAN PEDRO" to "San Pedro"
    )

    fun parsearGeoJson(texto: String): List<DepartamentoLimite> {
        val features = JSONObject(texto).getJSONArray("features")
        return List(features.length()) { indice ->
            val feature = features.getJSONObject(indice)
            val shapeName = feature.getJSONObject("properties").getString("shapeName")
            val nombre = nombresPorShapeName[shapeName]
                ?: throw IllegalArgumentException("shapeName sin mapeo: $shapeName")
            val geometria = feature.getJSONObject("geometry")
            val poligonos = when (val tipo = geometria.getString("type")) {
                "Polygon" -> listOf(parsearPoligono(geometria.getJSONArray("coordinates")))
                "MultiPolygon" -> {
                    val coordenadas = geometria.getJSONArray("coordinates")
                    List(coordenadas.length()) { parsearPoligono(coordenadas.getJSONArray(it)) }
                }
                else -> throw IllegalArgumentException("Tipo de geometría no soportado: $tipo")
            }
            DepartamentoLimite(nombre, poligonos)
        }
    }

    fun departamentoDe(
        lista: List<DepartamentoLimite>,
        latitud: Double,
        longitud: Double
    ): String? {
        return lista.firstOrNull { limite ->
            limite.poligonos.any { poligono ->
                contiene(poligono.first(), latitud, longitud) &&
                    poligono.drop(1).none { hueco -> contiene(hueco, latitud, longitud) }
            }
        }?.nombre
    }

    private fun parsearPoligono(coordenadas: JSONArray): List<List<Punto>> {
        return List(coordenadas.length()) { indiceAnillo ->
            val anillo = coordenadas.getJSONArray(indiceAnillo)
            List(anillo.length()) { indicePunto ->
                val punto = anillo.getJSONArray(indicePunto)
                Punto(punto.getDouble(0), punto.getDouble(1))
            }
        }
    }

    private fun contiene(anillo: List<Punto>, latitud: Double, longitud: Double): Boolean {
        if (estaSobreElBorde(anillo, latitud, longitud)) {
            return false
        }
        var dentro = false
        var anterior = anillo.last()
        for (actual in anillo) {
            val cruza = (actual.latitud > latitud) != (anterior.latitud > latitud)
            if (cruza) {
                val longitudDelCruce = (anterior.longitud - actual.longitud) *
                    (latitud - actual.latitud) / (anterior.latitud - actual.latitud) +
                    actual.longitud
                if (longitud < longitudDelCruce) {
                    dentro = !dentro
                }
            }
            anterior = actual
        }
        return dentro
    }

    private fun estaSobreElBorde(anillo: List<Punto>, latitud: Double, longitud: Double): Boolean {
        var anterior = anillo.last()
        for (actual in anillo) {
            val productoCruzado = (latitud - actual.latitud) * (anterior.longitud - actual.longitud) -
                (longitud - actual.longitud) * (anterior.latitud - actual.latitud)
            val entreExtremos =
                longitud >= minOf(actual.longitud, anterior.longitud) &&
                    longitud <= maxOf(actual.longitud, anterior.longitud) &&
                    latitud >= minOf(actual.latitud, anterior.latitud) &&
                    latitud <= maxOf(actual.latitud, anterior.latitud)
            if (productoCruzado == 0.0 && entreExtremos) {
                return true
            }
            anterior = actual
        }
        return false
    }
}

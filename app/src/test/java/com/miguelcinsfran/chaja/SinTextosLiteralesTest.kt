package com.miguelcinsfran.chaja

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SinTextosLiteralesTest {

    @Test
    fun sinLiteralesConLetrasEnControles() {
        val archivo = buscarArchivo("Controles.kt")
        val ofensores = literalesConLetras(archivo.readText(Charsets.UTF_8))
        assertTrue(
            "Controles.kt tiene literales de texto con letras en las líneas: " +
                ofensores.joinToString(", ") { it.first.toString() } +
                ". Deben estar en strings.xml y leerse con stringResource.",
            ofensores.isEmpty()
        )
    }

    @Test
    fun sinLiteralesConLetrasEnAvisos() {
        val archivo = buscarArchivo("Avisos.kt")
        val ofensores = literalesConLetras(archivo.readText(Charsets.UTF_8))
        assertTrue(
            "Avisos.kt tiene literales de texto con letras en las líneas: " +
                ofensores.joinToString(", ") { it.first.toString() } +
                ". Deben estar en strings.xml y leerse con stringResource.",
            ofensores.isEmpty()
        )
    }

    @Test
    fun sinLiteralesConLetrasEnConfiguracion() {
        val archivo = buscarArchivo("Configuracion.kt")
        val ofensores = literalesConLetras(archivo.readText(Charsets.UTF_8))
        assertTrue(
            "Configuracion.kt tiene literales de texto con letras en las líneas: " +
                ofensores.joinToString(", ") { it.first.toString() } +
                ". Deben estar en strings.xml y leerse con stringResource.",
            ofensores.isEmpty()
        )
    }

    @Test
    fun sinLiteralesConLetrasEnIconosAnimados() {
        val archivo = buscarArchivo("IconosAnimados.kt")
        val ofensores = literalesConLetras(archivo.readText(Charsets.UTF_8))
        assertTrue(
            "IconosAnimados.kt tiene literales de texto con letras en las líneas: " +
                ofensores.joinToString(", ") { it.first.toString() } +
                ". Deben estar en strings.xml y leerse con stringResource.",
            ofensores.isEmpty()
        )
    }

    @Test
    fun sinLiteralesConLetrasEnMascotaChaja() {
        val archivo = buscarArchivo("MascotaChaja.kt")
        val ofensores = literalesConLetras(archivo.readText(Charsets.UTF_8))
        assertTrue(
            "MascotaChaja.kt tiene literales de texto con letras en las líneas: " +
                ofensores.joinToString(", ") { it.first.toString() } +
                ". Deben estar en strings.xml y leerse con stringResource.",
            ofensores.isEmpty()
        )
    }

    private fun buscarArchivo(nombre: String): File {
        val desdeRaiz = "app/src/main/java/com/miguelcinsfran/chaja/$nombre"
        val desdeApp = "src/main/java/com/miguelcinsfran/chaja/$nombre"
        var directorio: File? = File(System.getProperty("user.dir")).canonicalFile
        while (directorio != null) {
            val porRaiz = File(directorio, desdeRaiz)
            if (porRaiz.isFile) {
                return porRaiz
            }
            val porApp = File(directorio, desdeApp)
            if (porApp.isFile) {
                return porApp
            }
            directorio = directorio.parentFile
        }
        throw AssertionError(
            "No se encontró $nombre buscando hacia arriba desde ${System.getProperty("user.dir")}."
        )
    }

    private fun literalesConLetras(texto: String): List<Pair<Int, String>> {
        val encontrados = mutableListOf<Pair<Int, String>>()
        var linea = 1
        var i = 0
        while (i < texto.length) {
            val c = texto[i]
            when {
                c == '\n' -> {
                    linea++
                    i++
                }
                c == '/' && i + 1 < texto.length && texto[i + 1] == '/' -> {
                    while (i < texto.length && texto[i] != '\n') {
                        i++
                    }
                }
                c == '/' && i + 1 < texto.length && texto[i + 1] == '*' -> {
                    i += 2
                    while (i + 1 < texto.length && !(texto[i] == '*' && texto[i + 1] == '/')) {
                        if (texto[i] == '\n') {
                            linea++
                        }
                        i++
                    }
                    i += 2
                }
                c == '"' && texto.startsWith("\"\"\"", i) -> {
                    val lineaInicio = linea
                    val contenido = StringBuilder()
                    i += 3
                    while (i < texto.length && !texto.startsWith("\"\"\"", i)) {
                        if (texto[i] == '\n') {
                            linea++
                        }
                        contenido.append(texto[i])
                        i++
                    }
                    i += 3
                    if (tieneLetrasFueraDePlantillas(contenido.toString())) {
                        encontrados.add(lineaInicio to contenido.toString())
                    }
                }
                c == '"' -> {
                    val lineaInicio = linea
                    val contenido = StringBuilder()
                    i++
                    while (i < texto.length && texto[i] != '"') {
                        if (texto[i] == '\\' && i + 1 < texto.length) {
                            contenido.append(texto[i + 1])
                            i += 2
                        } else {
                            if (texto[i] == '\n') {
                                linea++
                            }
                            contenido.append(texto[i])
                            i++
                        }
                    }
                    i++
                    if (tieneLetrasFueraDePlantillas(contenido.toString())) {
                        encontrados.add(lineaInicio to contenido.toString())
                    }
                }
                c == '\'' -> {
                    i++
                    while (i < texto.length && texto[i] != '\'') {
                        if (texto[i] == '\\' && i + 1 < texto.length) {
                            i++
                        }
                        if (i < texto.length && texto[i] == '\n') {
                            linea++
                        }
                        i++
                    }
                    i++
                }
                else -> i++
            }
        }
        return encontrados
    }

    private fun tieneLetrasFueraDePlantillas(contenido: String): Boolean {
        val sinPlantillas = contenido
            .replace(Regex("\\$\\{[^}]*\\}"), "")
            .replace(Regex("\\$[A-Za-z_][A-Za-z0-9_]*"), "")
        return sinPlantillas.any { it.isLetter() }
    }
}

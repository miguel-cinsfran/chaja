package com.miguelcinsfran.chaja

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ConjuncionYTest {

    @Test
    fun departamentosYConservaElEspacioAntesYDespuesAlLeerloAndroid() {
        val contenido = buscarStrings().readText(Charsets.UTF_8)
        val raw = Regex("""<string name="departamentos_y">(.*?)</string>""")
            .find(contenido)?.groupValues?.get(1)
            ?: throw AssertionError("Falta departamentos_y en strings.xml.")
        assertEquals(" y ", valorQueVeAndroid(raw))
    }

    private fun buscarStrings(): File {
        val ruta = "app/src/main/res/values/strings.xml"
        var directorio: File? = File(System.getProperty("user.dir")).canonicalFile
        while (directorio != null) {
            val candidato = File(directorio, ruta)
            if (candidato.isFile) {
                return candidato
            }
            directorio = directorio.parentFile
        }
        throw AssertionError(
            "No se encontró strings.xml buscando hacia arriba desde ${System.getProperty("user.dir")}."
        )
    }

    private fun valorQueVeAndroid(raw: String): String {
        val sinBordes = raw.trim()
        val entreComillas = sinBordes.length >= 2 && sinBordes.first() == '"' && sinBordes.last() == '"'
        val texto = if (entreComillas) sinBordes.substring(1, sinBordes.length - 1) else sinBordes
        return texto.replace("\\u0020", " ")
    }
}

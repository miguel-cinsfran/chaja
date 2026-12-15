package com.miguelcinsfran.chaja

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.pow

class PaletaTest {

    private fun luminosidad(argb: ULong): Double {
        fun canal(porcentaje: ULong): Double {
            val valor = porcentaje.toDouble() / 255.0
            return if (valor <= 0.03928) valor / 12.92 else ((valor + 0.055) / 1.055).pow(2.4)
        }
        val roja = canal((argb shr 16) and 0xFFu)
        val verde = canal((argb shr 8) and 0xFFu)
        val azul = canal(argb and 0xFFu)
        return 0.2126 * roja + 0.7152 * verde + 0.0722 * azul
    }

    private fun contraste(primero: ULong, segundo: ULong): Double {
        val unal = luminosidad(primero)
        val otra = luminosidad(segundo)
        val mayor = maxOf(unal, otra)
        val menor = minOf(unal, otra)
        return (mayor + 0.05) / (menor + 0.05)
    }

    @Test
    fun paresDeTextoCumplenCuatroCinco() {
        // Pares reales de texto de la paleta: cada color «sobre» contra el
        // fondo donde realmente se lee. El contorno variante no entra porque
        // es solo un divisor decorativo, sin texto ni información.
        val pares = listOf(
            Triple("SobreSuperficie sobre Superficie", Paleta.SobreSuperficie, Paleta.Superficie),
            Triple("SobreSuperficie sobre Fondo", Paleta.SobreSuperficie, Paleta.Fondo),
            Triple("SobreSuperficieVariante sobre Superficie", Paleta.SobreSuperficieVariante, Paleta.Superficie),
            Triple("SobreSuperficieVariante sobre Fondo", Paleta.SobreSuperficieVariante, Paleta.Fondo),
            Triple("Primario sobre Superficie", Paleta.Primario, Paleta.Superficie),
            Triple("Primario sobre Fondo", Paleta.Primario, Paleta.Fondo),
            Triple("SobrePrimario sobre Primario", Paleta.SobrePrimario, Paleta.Primario),
            Triple("SobreContenedorSecundario sobre ContenedorSecundario", Paleta.SobreContenedorSecundario, Paleta.ContenedorSecundario),
            Triple("SobreSuperficie sobre ContenedorSecundario", Paleta.SobreSuperficie, Paleta.ContenedorSecundario),
            Triple("Error sobre Superficie", Paleta.Error, Paleta.Superficie),
            Triple("Error sobre Fondo", Paleta.Error, Paleta.Fondo),
            Triple("SobreError sobre Error", Paleta.SobreError, Paleta.Error)
        )
        for ((nombre, texto, fondo) in pares) {
            val valor = contraste(texto, fondo)
            assertTrue(
                "El par $nombre da ${"%.2f".format(valor)}:1 y no llega a 4,5:1",
                valor >= 4.5
            )
        }
    }

    @Test
    fun contornoCumpleTres() {
        val pares = listOf(
            Triple("Contorno sobre Superficie", Paleta.Contorno, Paleta.Superficie),
            Triple("Contorno sobre Fondo", Paleta.Contorno, Paleta.Fondo)
        )
        for ((nombre, linea, fondo) in pares) {
            val valor = contraste(linea, fondo)
            if (valor < 3.0) {
                fail("El par $nombre da ${"%.2f".format(valor)}:1 y no llega a 3:1")
            }
        }
    }
}

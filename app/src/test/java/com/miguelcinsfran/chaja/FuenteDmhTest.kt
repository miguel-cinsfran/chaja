package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.ingesta.ErrorFormatoDmh
import com.miguelcinsfran.chaja.ingesta.FuenteDmh
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class FuenteDmhTest {

    @Test
    fun obtenerConLaMuestraRealDevuelveLosCamposExactos() {
        val muestra = javaClass.getResourceAsStream("/dmh/avisos-2026-12-15.html")!!.readBytes()

        var avisoRef: AvisoDmh? = null
        conServidorLocal(muestra) { url, _ ->
            avisoRef = FuenteDmh.obtener(url)
        }
        val aviso = avisoRef!!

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
    fun obtenerSinAvisoVigentePropagaNull() {
        val muestra = javaClass.getResourceAsStream("/dmh/avisos-sin-vigencia-2026-12-15.html")!!.readBytes()

        var avisoRef: AvisoDmh? = AvisoDmh(
            fenomeno = "Sentinela.",
            fechaEmision = Instant.parse("2026-12-15T13:34:07Z"),
            zonaCobertura = "Norte.",
            departamentos = listOf("Central"),
            texto = "Texto."
        )
        conServidorLocal(muestra) { url, _ ->
            avisoRef = FuenteDmh.obtener(url)
        }

        assertNull(avisoRef)
    }

    @Test
    fun cuerpoConHtmlInvalidoPropagaErrorFormatoDmh() {
        val invalido = "<html><body><p>Hola mundo.</p></body></html>"

        assertThrows(ErrorFormatoDmh::class.java) {
            conServidorLocal(invalido.toByteArray(Charsets.UTF_8)) { url, _ ->
                FuenteDmh.obtener(url)
            }
        }
    }
}

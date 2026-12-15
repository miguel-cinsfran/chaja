package com.miguelcinsfran.chaja

import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import com.miguelcinsfran.chaja.registro.Conciliacion
import com.miguelcinsfran.chaja.registro.EstadoAviso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ConciliacionTest {

    @Test
    fun primerAvisoEsNuevoConClaveHuellaYCamposDelModelo() {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        val resultado = Conciliacion.conciliar(emptyList(), listOf(entrante()), ahora)

        assertEquals(1, resultado.avisos.size)
        val aviso = resultado.avisos.single()
        assertTrue("Clave sin formato esperado: ${aviso.clave}", aviso.clave.matches(Regex("dmh-avisos:[0-9a-f]{24}")))
        assertEquals("dmh-avisos", aviso.fuente)
        assertNull(aviso.identificadorOficial)
        assertEquals("Lluvias intensas.", aviso.fenomeno)
        assertEquals("Norte.", aviso.zonaCobertura)
        assertEquals(listOf("Amambay", "Concepción"), aviso.departamentos)
        assertEquals(Instant.parse("2026-12-15T13:34:07Z"), aviso.fechaEmision)
        assertEquals("Celdas de tormentas.", aviso.texto)
        assertEquals(EstadoAviso.NUEVO, aviso.estado)
        assertTrue("Huella sin formato esperado: ${aviso.huella}", aviso.huella.matches(Regex("sha256:[0-9a-f]{64}")))
        assertEquals(ahora, aviso.primeraVezVisto)
        assertEquals(ahora, aviso.ultimaVezVisto)
        assertNull(aviso.ultimaVezNotificado)
        assertEquals(aviso.fechaEmision, aviso.vigenciaInicio)
        assertNull(aviso.vigenciaFin)
        assertEquals(listOf(aviso.clave), resultado.clavesNuevas)
    }

    @Test
    fun segundaLecturaIgualConservaClaveHuellaYEstadoYSoloMueveLaUltimaVezVisto() {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val primero = Conciliacion.conciliar(emptyList(), listOf(entrante()), ahora1).avisos.single()

        val resultado = Conciliacion.conciliar(listOf(primero), listOf(entrante()), ahora2)

        assertEquals(1, resultado.avisos.size)
        val aviso = resultado.avisos.single()
        assertEquals(primero.clave, aviso.clave)
        assertEquals(primero.huella, aviso.huella)
        assertEquals(primero.estado, aviso.estado)
        assertEquals(primero.primeraVezVisto, aviso.primeraVezVisto)
        assertEquals(ahora2, aviso.ultimaVezVisto)
        assertTrue(resultado.clavesNuevas.isEmpty())
    }

    @Test
    fun cambioDeContenidoConservaLaClaveCambiaLaHuellaYPasaAActualizadoSinNotificar() {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val primero = Conciliacion.conciliar(emptyList(), listOf(entrante()), ahora1).avisos.single()

        val resultado = Conciliacion.conciliar(
            listOf(primero),
            listOf(entrante(texto = "Celdas de tormentas continúan por la tarde.")),
            ahora2
        )

        assertEquals(1, resultado.avisos.size)
        val aviso = resultado.avisos.single()
        assertEquals(primero.clave, aviso.clave)
        assertNotEquals(primero.huella, aviso.huella)
        assertEquals(EstadoAviso.ACTUALIZADO, aviso.estado)
        assertEquals("Celdas de tormentas continúan por la tarde.", aviso.texto)
        assertEquals(primero.primeraVezVisto, aviso.primeraVezVisto)
        assertEquals(ahora2, aviso.ultimaVezVisto)
        assertNull(aviso.vigenciaFin)
        assertTrue(resultado.clavesNuevas.isEmpty())
    }

    @Test
    fun laNormalizacionNoCambiaLaHuellaNiElEstado() {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T15:00:00Z")
        val primero = Conciliacion.conciliar(emptyList(), listOf(entrante()), ahora1).avisos.single()

        val resultado = Conciliacion.conciliar(
            listOf(primero),
            listOf(
                entrante(
                    fenomeno = "  LLUVIAS   intensas.  ",
                    zonaCobertura = "  NORTE. ",
                    texto = "CELDAS   DE   TORMENTAS."
                )
            ),
            ahora2
        )

        val aviso = resultado.avisos.single()
        assertEquals(primero.huella, aviso.huella)
        assertEquals(primero.estado, aviso.estado)
        assertEquals(ahora2, aviso.ultimaVezVisto)
        assertTrue(resultado.clavesNuevas.isEmpty())
    }

    @Test
    fun activoAusentePasaAFinalizadoUnaSolaVezConservandoLaUltimaVezVisto() {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T16:00:00Z")
        val ahora3 = Instant.parse("2026-12-15T17:00:00Z")
        val primero = Conciliacion.conciliar(emptyList(), listOf(entrante()), ahora1).avisos.single()

        val finalizado = Conciliacion.conciliar(listOf(primero), emptyList(), ahora2)

        assertEquals(1, finalizado.avisos.size)
        val avisoFinalizado = finalizado.avisos.single()
        assertEquals(EstadoAviso.FINALIZADO, avisoFinalizado.estado)
        assertEquals(ahora2, avisoFinalizado.vigenciaFin)
        assertEquals(ahora1, avisoFinalizado.ultimaVezVisto)
        assertEquals(primero.clave, avisoFinalizado.clave)
        assertTrue(finalizado.clavesNuevas.isEmpty())

        val otraVez = Conciliacion.conciliar(finalizado.avisos, emptyList(), ahora3)
        val avisoOtraVez = otraVez.avisos.single()
        assertEquals(EstadoAviso.FINALIZADO, avisoOtraVez.estado)
        assertEquals(ahora2, avisoOtraVez.vigenciaFin)
        assertEquals(ahora1, avisoOtraVez.ultimaVezVisto)
    }

    @Test
    fun reaparicionDespuesDeFinalizadoAbreUnaClaveNueva() {
        val ahora1 = Instant.parse("2026-12-15T14:00:00Z")
        val ahora2 = Instant.parse("2026-12-15T16:00:00Z")
        val ahora3 = Instant.parse("2026-12-15T18:00:00Z")
        val primero = Conciliacion.conciliar(emptyList(), listOf(entrante()), ahora1).avisos.single()
        val finalizado = Conciliacion.conciliar(listOf(primero), emptyList(), ahora2).avisos.single()

        val resultado = Conciliacion.conciliar(listOf(finalizado), listOf(entrante()), ahora3)

        assertEquals(2, resultado.avisos.size)
        val conservado = resultado.avisos.single { it.clave == primero.clave }
        assertEquals(EstadoAviso.FINALIZADO, conservado.estado)
        assertEquals(ahora2, conservado.vigenciaFin)
        val nuevo = resultado.avisos.single { it.estado == EstadoAviso.NUEVO }
        assertNotEquals(primero.clave, nuevo.clave)
        assertEquals(ahora3, nuevo.primeraVezVisto)
        assertEquals(ahora3, nuevo.ultimaVezVisto)
        assertEquals(listOf(nuevo.clave), resultado.clavesNuevas)
    }

    @Test
    fun dosEntrantesConLaMismaFirmaEnLaMismaCorridaFalla() {
        val ahora = Instant.parse("2026-12-15T14:00:00Z")

        assertThrows(IllegalArgumentException::class.java) {
            Conciliacion.conciliar(
                emptyList(),
                listOf(entrante(), entrante(texto = "Otro texto.")),
                ahora
            )
        }
    }

    @Test
    fun elOrdenEsPorFechaDeEmisionDescendenteYPorClaveAscendente() {
        val ahora = Instant.parse("2026-12-15T20:00:00Z")
        val temprano = entrante(fenomeno = "Lluvias intensas.")
        val tardio = entrante(
            fenomeno = "Vientos fuertes.",
            departamentos = listOf("Central"),
            fechaEmision = Instant.parse("2026-12-15T18:34:07Z")
        )
        val tempranoOtro = entrante(
            fenomeno = "Tormentas eléctricas.",
            departamentos = listOf("Central")
        )

        val resultado = Conciliacion.conciliar(emptyList(), listOf(temprano, tardio, tempranoOtro), ahora)

        assertEquals("Vientos fuertes.", resultado.avisos.first().fenomeno)
        val clavesConLaMismaFecha = resultado.avisos.drop(1).map { it.clave }
        assertEquals(clavesConLaMismaFecha.sorted(), clavesConLaMismaFecha)
    }

    private fun entrante(
        fenomeno: String = "Lluvias intensas.",
        zonaCobertura: String = "Norte.",
        departamentos: List<String> = listOf("Amambay", "Concepción"),
        fechaEmision: Instant = Instant.parse("2026-12-15T13:34:07Z"),
        texto: String = "Celdas de tormentas."
    ): AvisoDmh {
        return AvisoDmh(
            fenomeno = fenomeno,
            fechaEmision = fechaEmision,
            zonaCobertura = zonaCobertura,
            departamentos = departamentos,
            texto = texto
        )
    }
}

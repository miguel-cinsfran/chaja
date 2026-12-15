package com.miguelcinsfran.chaja.registro

import com.miguelcinsfran.chaja.LugaresParaguay
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import java.security.MessageDigest
import java.text.Normalizer
import java.time.Instant
import java.util.Locale

data class ResultadoConciliacion(
    val avisos: List<Aviso>,
    val clavesNuevas: List<String>
)

object Conciliacion {

    private const val FUENTE = "dmh-avisos"
    private val espacios = Regex("\\s+")

    fun conciliar(previos: List<Aviso>, entrantes: List<AvisoDmh>, ahora: Instant): ResultadoConciliacion {
        val firmasEntrantes = entrantes.map { firma(FUENTE, it.fenomeno, it.departamentos) }
        if (firmasEntrantes.size != firmasEntrantes.distinct().size) {
            throw IllegalArgumentException(
                "Hay dos avisos entrantes con la misma firma de episodio en la misma corrida."
            )
        }

        val activosPorFirma = mutableMapOf<String, Aviso>()
        for (previo in previos) {
            if (previo.estado == EstadoAviso.FINALIZADO) continue
            val firmaPrevio = firma(previo.fuente, previo.fenomeno, previo.departamentos)
            if (!activosPorFirma.containsKey(firmaPrevio)) {
                activosPorFirma[firmaPrevio] = previo
            }
        }

        val resultado = mutableListOf<Aviso>()
        val clavesNuevas = mutableListOf<String>()
        val clavesConservadas = mutableSetOf<String>()

        for ((indice, entrante) in entrantes.withIndex()) {
            val firmaEntrante = firmasEntrantes[indice]
            val departamentos = departamentosCanonicos(entrante.departamentos)
            val huellaNueva = huella(
                fenomeno = entrante.fenomeno,
                zonaCobertura = entrante.zonaCobertura,
                departamentos = entrante.departamentos,
                fechaEmision = entrante.fechaEmision,
                texto = entrante.texto
            )
            val activo = activosPorFirma[firmaEntrante]
            if (activo == null) {
                val clave = claveNueva(firmaEntrante, ahora)
                resultado.add(
                    Aviso(
                        clave = clave,
                        fuente = FUENTE,
                        identificadorOficial = null,
                        fenomeno = entrante.fenomeno,
                        zonaCobertura = entrante.zonaCobertura,
                        departamentos = departamentos,
                        fechaEmision = entrante.fechaEmision,
                        texto = entrante.texto,
                        estado = EstadoAviso.NUEVO,
                        huella = huellaNueva,
                        primeraVezVisto = ahora,
                        ultimaVezVisto = ahora,
                        ultimaVezNotificado = null,
                        vigenciaInicio = entrante.fechaEmision,
                        vigenciaFin = null
                    )
                )
                clavesNuevas.add(clave)
            } else {
                clavesConservadas.add(activo.clave)
                if (huellaNueva == activo.huella) {
                    resultado.add(activo.copy(ultimaVezVisto = ahora))
                } else {
                    resultado.add(
                        activo.copy(
                            fenomeno = entrante.fenomeno,
                            zonaCobertura = entrante.zonaCobertura,
                            departamentos = departamentos,
                            fechaEmision = entrante.fechaEmision,
                            texto = entrante.texto,
                            estado = EstadoAviso.ACTUALIZADO,
                            huella = huellaNueva,
                            ultimaVezVisto = ahora,
                            vigenciaInicio = entrante.fechaEmision,
                            vigenciaFin = null
                        )
                    )
                }
            }
        }

        for (previo in previos) {
            if (previo.clave in clavesConservadas) continue
            if (previo.estado == EstadoAviso.FINALIZADO) {
                resultado.add(previo)
            } else {
                resultado.add(
                    previo.copy(
                        estado = EstadoAviso.FINALIZADO,
                        vigenciaFin = ahora
                    )
                )
            }
        }

        val ordenados = resultado.sortedWith(
            compareByDescending<Aviso> { it.fechaEmision }.thenBy { it.clave }
        )
        return ResultadoConciliacion(avisos = ordenados, clavesNuevas = clavesNuevas)
    }

    private fun firma(fuente: String, fenomeno: String, departamentos: List<String>): String {
        val partes = listOf(fuente, normalizar(fenomeno)) +
            departamentosCanonicos(departamentos).map { normalizar(it) }
        return partes.joinToString("\n")
    }

    private fun huella(
        fenomeno: String,
        zonaCobertura: String,
        departamentos: List<String>,
        fechaEmision: Instant,
        texto: String
    ): String {
        val partes = listOf(normalizar(fenomeno), normalizar(zonaCobertura)) +
            departamentosCanonicos(departamentos).map { normalizar(it) } +
            listOf(fechaEmision.toString(), normalizar(texto))
        return "sha256:" + sha256Hex(partes.joinToString("\n"))
    }

    private fun claveNueva(firma: String, primeraVezVisto: Instant): String {
        val material = firma + "\n" + primeraVezVisto.toString()
        return "dmh-avisos:" + sha256Hex(material).substring(0, 24)
    }

    private fun departamentosCanonicos(departamentos: List<String>): List<String> {
        return departamentos.distinct().sortedBy { departamento ->
            val indice = LugaresParaguay.todos.indexOf(departamento)
            if (indice >= 0) indice else Int.MAX_VALUE
        }
    }

    private fun normalizar(texto: String): String {
        val nfc = Normalizer.normalize(texto, Normalizer.Form.NFC)
        return nfc.trim().replace(espacios, " ").lowercase(Locale.ROOT)
    }

    private fun sha256Hex(texto: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(texto.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xFF) }
    }
}

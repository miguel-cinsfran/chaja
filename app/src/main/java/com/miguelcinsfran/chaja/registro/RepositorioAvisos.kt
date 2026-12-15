package com.miguelcinsfran.chaja.registro

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.miguelcinsfran.chaja.ingesta.AvisoDmh
import java.time.Instant

class RepositorioAvisos(private val base: BaseDatos) {

    suspend fun sincronizar(entrantes: List<AvisoDmh>, ahora: Instant): ResultadoConciliacion {
        val previos = base.avisoDao().todos().map { it.aAviso() }
        val resultado = Conciliacion.conciliar(previos, entrantes, ahora)
        base.useWriterConnection { conexion ->
            conexion.immediateTransaction {
                base.avisoDao().guardar(resultado.avisos.map { it.aEntity() })
            }
        }
        return resultado
    }

    suspend fun todos(): List<Aviso> {
        return base.avisoDao().todos().map { it.aAviso() }
    }

    suspend fun marcarNotificadas(claves: Collection<String>, ahora: Instant): Int {
        if (claves.isEmpty()) return 0
        return base.avisoDao().marcarNotificadas(claves.toList(), ahora.toEpochMilli())
    }

    private fun Aviso.aEntity(): AvisoEntity {
        return AvisoEntity(
            clave = clave,
            fuente = fuente,
            identificadorOficial = identificadorOficial,
            fenomeno = fenomeno,
            zonaCobertura = zonaCobertura,
            departamentos = departamentos.joinToString("\n"),
            fechaEmision = fechaEmision.toEpochMilli(),
            texto = texto,
            estado = estado.name,
            huella = huella,
            primeraVezVisto = primeraVezVisto.toEpochMilli(),
            ultimaVezVisto = ultimaVezVisto.toEpochMilli(),
            ultimaVezNotificado = ultimaVezNotificado?.toEpochMilli(),
            vigenciaInicio = vigenciaInicio.toEpochMilli(),
            vigenciaFin = vigenciaFin?.toEpochMilli()
        )
    }

    private fun AvisoEntity.aAviso(): Aviso {
        return Aviso(
            clave = clave,
            fuente = fuente,
            identificadorOficial = identificadorOficial,
            fenomeno = fenomeno,
            zonaCobertura = zonaCobertura,
            departamentos = if (departamentos.isEmpty()) emptyList() else departamentos.split("\n"),
            fechaEmision = Instant.ofEpochMilli(fechaEmision),
            texto = texto,
            estado = EstadoAviso.valueOf(estado),
            huella = huella,
            primeraVezVisto = Instant.ofEpochMilli(primeraVezVisto),
            ultimaVezVisto = Instant.ofEpochMilli(ultimaVezVisto),
            ultimaVezNotificado = ultimaVezNotificado?.let { Instant.ofEpochMilli(it) },
            vigenciaInicio = Instant.ofEpochMilli(vigenciaInicio),
            vigenciaFin = vigenciaFin?.let { Instant.ofEpochMilli(it) }
        )
    }
}

package com.miguelcinsfran.chaja.registro

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "avisos")
data class AvisoEntity(
    @PrimaryKey val clave: String,
    val fuente: String,
    val identificadorOficial: String?,
    val fenomeno: String,
    val zonaCobertura: String,
    val departamentos: String,
    val fechaEmision: Long,
    val texto: String,
    val estado: String,
    val huella: String,
    val primeraVezVisto: Long,
    val ultimaVezVisto: Long,
    val ultimaVezNotificado: Long?,
    val vigenciaInicio: Long,
    val vigenciaFin: Long?
)

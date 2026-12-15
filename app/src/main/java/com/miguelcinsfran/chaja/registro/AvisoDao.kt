package com.miguelcinsfran.chaja.registro

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AvisoDao {

    @Query("SELECT * FROM avisos ORDER BY fechaEmision DESC, clave ASC")
    suspend fun todos(): List<AvisoEntity>

    @Query("SELECT * FROM avisos ORDER BY fechaEmision DESC, clave ASC")
    fun observarTodos(): Flow<List<AvisoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(avisos: List<AvisoEntity>)

    @Query("UPDATE avisos SET ultimaVezNotificado = :instante WHERE clave IN (:claves) AND ultimaVezNotificado IS NULL")
    suspend fun marcarNotificadas(claves: List<String>, instante: Long): Int
}

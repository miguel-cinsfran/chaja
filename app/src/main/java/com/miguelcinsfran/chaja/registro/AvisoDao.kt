package com.miguelcinsfran.chaja.registro

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AvisoDao {

    @Query("SELECT * FROM avisos ORDER BY fechaEmision DESC, clave ASC")
    suspend fun todos(): List<AvisoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(avisos: List<AvisoEntity>)
}

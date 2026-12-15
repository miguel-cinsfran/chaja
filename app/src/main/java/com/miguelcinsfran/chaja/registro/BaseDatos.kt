package com.miguelcinsfran.chaja.registro

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [AvisoEntity::class], version = 1, exportSchema = false)
abstract class BaseDatos : RoomDatabase() {

    abstract fun avisoDao(): AvisoDao
}

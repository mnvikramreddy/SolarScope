package com.solarscope.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.solarscope.core.database.dao.LocationDao
import com.solarscope.core.database.entity.LocationEntity

@Database(entities = [LocationEntity::class], version = 1, exportSchema = false)
abstract class SolarDatabase : RoomDatabase() {
    abstract fun locationDao(): LocationDao
}

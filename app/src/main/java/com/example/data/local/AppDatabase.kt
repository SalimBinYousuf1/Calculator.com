package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter
    fun fromHistoryType(value: HistoryType): String = value.name

    @TypeConverter
    fun toHistoryType(value: String): HistoryType = HistoryType.valueOf(value)
}

@Database(
    entities = [HistoryEntity::class, CurrencyRateEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun currencyRateDao(): CurrencyRateDao
}

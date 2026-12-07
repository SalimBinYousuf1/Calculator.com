package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currency_rate")
data class CurrencyRateEntity(
    @PrimaryKey val code: String,
    val name: String,
    val rateToBase: String,
    val base: String,
    val fetchedAt: Long,
    val source: String,
    val isBuiltIn: Boolean = false
)

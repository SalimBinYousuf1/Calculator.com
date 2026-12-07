package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class HistoryType {
    CALCULATION,
    CONVERSION
}

@Entity(
    tableName = "history",
    indices = [Index(value = ["createdAt"])]
)
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: HistoryType,
    val expression: String,
    val result: String,
    val displayResult: String,
    val angleMode: String,
    val createdAt: Long
)

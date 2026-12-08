package com.example.data.repository

import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntity
import com.example.data.local.HistoryType
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val historyDao: HistoryDao) {

    fun observeHistory(filter: HistoryType? = null): Flow<List<HistoryEntity>> =
        if (filter == null) historyDao.observeAll() else historyDao.observeByType(filter)

    suspend fun saveCalculation(
        expression: String,
        result: String,
        displayResult: String,
        angleMode: String
    ) {
        historyDao.insertAndTrim(
            HistoryEntity(
                type = HistoryType.CALCULATION,
                expression = expression,
                result = result,
                displayResult = displayResult,
                angleMode = angleMode,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveConversion(
        expression: String,
        result: String,
        displayResult: String
    ) {
        historyDao.insertAndTrim(
            HistoryEntity(
                type = HistoryType.CONVERSION,
                expression = expression,
                result = result,
                displayResult = displayResult,
                angleMode = "DEG",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun restoreEntry(entry: HistoryEntity) {
        historyDao.insertAndTrim(entry)
    }

    suspend fun deleteById(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearByType(type: HistoryType) {
        historyDao.clearByType(type)
    }

    suspend fun clearAll() {
        historyDao.clearAll()
    }
}

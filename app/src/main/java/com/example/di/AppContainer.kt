package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.prefs.SettingsStore
import com.example.data.remote.RateSource
import com.example.data.repository.CurrencyRepository
import com.example.data.repository.HistoryRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "calculator.db"
        ).build()
    }

    val settingsStore: SettingsStore by lazy {
        SettingsStore(appContext)
    }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.historyDao())
    }

    val rateSource: RateSource by lazy {
        RateSource()
    }

    val currencyRepository: CurrencyRepository by lazy {
        CurrencyRepository(
            context = appContext,
            dao = database.currencyRateDao(),
            rateSource = rateSource
        )
    }
}

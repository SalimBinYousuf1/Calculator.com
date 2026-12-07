package com.example.data.repository

import android.content.Context
import com.example.core.currency.CountryCurrencyCatalog
import com.example.core.currency.CurrencyInfo
import com.example.data.local.CurrencyRateDao
import com.example.data.local.CurrencyRateEntity
import com.example.data.remote.RateSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.math.BigDecimal

class CurrencyRepository(
    private val context: Context,
    private val dao: CurrencyRateDao,
    private val rateSource: RateSource
) {
    val rates: Flow<List<CurrencyInfo>> = dao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            val bd = entity.rateToBase.toBigDecimalOrNull() ?: return@mapNotNull null
            CurrencyInfo(
                code = entity.code,
                name = entity.name,
                rateToBase = bd,
                base = entity.base,
                fetchedAt = entity.fetchedAt,
                source = entity.source,
                isBuiltIn = entity.isBuiltIn
            )
        }
    }

    suspend fun ensureSeeded() {
        val existing = dao.getAllOnce()
        val builtIn = loadBuiltInRates()
        if (existing.isEmpty()) {
            if (builtIn.isNotEmpty()) {
                dao.replaceAll(builtIn)
            }
        } else if (builtIn.isNotEmpty()) {
            // Merge any newly added world currencies into existing cached database without wiping fresh rates
            val existingCodes = existing.map { it.code }.toSet()
            val missing = builtIn.filter { it.code !in existingCodes }
            if (missing.isNotEmpty()) {
                dao.insertAll(missing)
            }
        }
    }

    suspend fun refreshRates(): Result<Long> {
        val existing = dao.getAllOnce().associateBy { it.code }
        val builtIn = loadBuiltInRates().associateBy { it.code }
        val result = rateSource.fetchLatestRates()
        return result.map { fetched ->
            val mergedCodes = (existing.keys + builtIn.keys + fetched.rates.keys).distinct()
            val entities = mergedCodes.mapNotNull { code ->
                val liveRate = fetched.rates[code]
                val prev = existing[code] ?: builtIn[code]
                val displayName = CountryCurrencyCatalog.nameFor(code)
                    ?: fetched.currencyNames[code]
                    ?: prev?.name
                    ?: code

                if (liveRate != null) {
                    CurrencyRateEntity(
                        code = code,
                        name = displayName,
                        rateToBase = liveRate.toPlainString(),
                        base = fetched.base,
                        fetchedAt = fetched.fetchedAt,
                        source = fetched.source,
                        isBuiltIn = false
                    )
                } else {
                    prev?.copy(name = displayName)
                }
            }
            dao.replaceAll(entities)
            fetched.fetchedAt
        }
    }

    private suspend fun loadBuiltInRates(): List<CurrencyRateEntity> = withContext(Dispatchers.IO) {
        val jsonText = context.assets.open("builtin_rates.json").bufferedReader().use { it.readText() }
        val root = JSONObject(jsonText)
        val base = root.getString("base")
        val fetchedAt = root.getLong("fetchedAt")
        val source = root.getString("source")
        val ratesObj = root.getJSONObject("rates")
        val list = mutableListOf<CurrencyRateEntity>()
        val keys = ratesObj.keys()
        while (keys.hasNext()) {
            val code = keys.next()
            val entry = ratesObj.getJSONObject(code)
            val name = CountryCurrencyCatalog.nameFor(code) ?: entry.getString("name")
            val rate = entry.getString("rate")
            if (rate.toBigDecimalOrNull()?.let { it > BigDecimal.ZERO } == true) {
                list.add(
                    CurrencyRateEntity(
                        code = code,
                        name = name,
                        rateToBase = rate,
                        base = base,
                        fetchedAt = fetchedAt,
                        source = source,
                        isBuiltIn = true
                    )
                )
            }
        }
        list
    }
}

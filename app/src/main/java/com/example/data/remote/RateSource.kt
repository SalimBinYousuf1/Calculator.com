package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

data class FetchedRates(
    val base: String,
    val fetchedAt: Long,
    val source: String,
    val rates: Map<String, BigDecimal>,
    val currencyNames: Map<String, String>
)

/**
 * Fetches live currency rates with full global country coverage (open.er-api.com + ECB Frankfurter fallback).
 * Never called automatically by calculations, unit conversions, history, or settings.
 * Called ONLY when the user taps Refresh or when Auto Refresh policy explicitly permits.
 */
class RateSource(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchLatestRates(): Result<FetchedRates> = withContext(Dispatchers.IO) {
        runCatching {
            val globalRates = runCatching { fetchOpenExchangeRates() }.getOrNull()
            val ecbRates = runCatching { fetchFrankfurterRates() }.getOrNull()

            when {
                globalRates != null && ecbRates != null -> {
                    val merged = LinkedHashMap<String, BigDecimal>(globalRates.rates.size + ecbRates.rates.size)
                    merged.putAll(globalRates.rates)
                    merged.putAll(ecbRates.rates)
                    FetchedRates(
                        base = "EUR",
                        fetchedAt = System.currentTimeMillis(),
                        source = "Global & ECB Exchange Rates",
                        rates = merged,
                        currencyNames = ecbRates.currencyNames
                    )
                }
                globalRates != null -> globalRates
                ecbRates != null -> ecbRates
                else -> error("Unable to reach rate servers")
            }
        }
    }

    private fun fetchOpenExchangeRates(): FetchedRates {
        val req = Request.Builder()
            .url("https://open.er-api.com/v6/latest/EUR")
            .build()
        val body = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string() ?: error("Empty response")
        }
        val json = JSONObject(body)
        if (json.optString("result") != "success") error("API error")
        val ratesJson = json.getJSONObject("rates")
        val rates = linkedMapOf<String, BigDecimal>()
        rates["EUR"] = BigDecimal.ONE
        val keys = ratesJson.keys()
        while (keys.hasNext()) {
            val code = keys.next().uppercase()
            val bd = ratesJson.optString(code).toBigDecimalOrNull()
                ?: ratesJson.optDouble(code, Double.NaN).takeIf { !it.isNaN() }?.let { BigDecimal.valueOf(it) }
            if (bd != null && bd > BigDecimal.ZERO) {
                rates[code] = bd
            }
        }
        return FetchedRates(
            base = "EUR",
            fetchedAt = System.currentTimeMillis(),
            source = "ExchangeRate-API Open Access",
            rates = rates,
            currencyNames = emptyMap()
        )
    }

    private fun fetchFrankfurterRates(): FetchedRates {
        val latestReq = Request.Builder()
            .url("https://api.frankfurter.app/latest?from=EUR")
            .build()
        val latestBody = client.newCall(latestReq).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string() ?: error("Empty response")
        }

        val currenciesReq = Request.Builder()
            .url("https://api.frankfurter.app/currencies")
            .build()
        val namesMap = runCatching {
            client.newCall(currenciesReq).execute().use { resp ->
                if (!resp.isSuccessful) emptyMap()
                else {
                    val json = JSONObject(resp.body?.string().orEmpty())
                    buildMap {
                        val keys = json.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            put(k, json.getString(k))
                        }
                    }
                }
            }
        }.getOrDefault(emptyMap())

        val json = JSONObject(latestBody)
        val base = json.optString("base", "EUR")
        val ratesJson = json.getJSONObject("rates")
        val rates = linkedMapOf<String, BigDecimal>()
        rates[base] = BigDecimal.ONE
        val keys = ratesJson.keys()
        while (keys.hasNext()) {
            val code = keys.next()
            val valueStr = ratesJson.optString(code)
            val bd = valueStr.toBigDecimalOrNull()
            if (bd != null && bd > BigDecimal.ZERO) {
                rates[code] = bd
            }
        }

        return FetchedRates(
            base = base,
            fetchedAt = System.currentTimeMillis(),
            source = "European Central Bank (ECB)",
            rates = rates,
            currencyNames = namesMap
        )
    }
}

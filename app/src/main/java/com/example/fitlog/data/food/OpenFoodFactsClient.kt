package com.example.fitlog.data.food

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class OpenFoodFactsClient {

    suspend fun searchPolishProducts(query: String): Result<List<FoodProduct>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.length < 2) return@runCatching emptyList()
                val encoded = URLEncoder.encode(trimmed, "UTF-8")

                // KROK 1: Szybkie wyszukiwanie w Search-a-licious (zwraca lekką listę hits z kodami)
                val searchUrlPl = "https://search.openfoodfacts.org/search" +
                        "?q=$encoded&langs=pl&page_size=12&fields=code,product_name,brands"
                val searchUrlAny = "https://search.openfoodfacts.org/search" +
                        "?q=$encoded&page_size=12&fields=code,product_name,brands"

                val searchJson = runCatching { fetchJson(searchUrlPl) }.getOrNull()
                    ?: fetchJson(searchUrlAny)

                val hits = parseLightweightHits(searchJson)
                if (hits.isEmpty()) return@runCatching emptyList()

                val topCodes = hits.map { it.code }.distinct().take(10)

                // KROK 2A: Dociągnięcie makro dla wszystkich kodów w 1 zapytaniu zbiorczym API v2
                val batchUrl = "https://world.openfoodfacts.org/api/v2/search" +
                        "?code=${topCodes.joinToString(",")}" +
                        "&fields=code,product_name,product_name_pl,brands,nutriments&page_size=12"

                val batchProducts = runCatching {
                    parseProductsArray(fetchJson(batchUrl))
                }.getOrDefault(emptyList())

                if (batchProducts.isNotEmpty()) {
                    return@runCatching batchProducts
                }

                // KROK 2B (awaryjny): Równoległe pobranie top 5 produktów z /api/v2/product/{code}.json
                coroutineScope {
                    topCodes.take(5).map { code ->
                        async { fetchProductByBarcode(code).getOrNull() }
                    }.awaitAll().filterNotNull()
                }
            }
        }

    suspend fun fetchProductByBarcode(barcode: String): Result<FoodProduct?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanCode = barcode.filter(Char::isDigit)
                if (cleanCode.length < 6) return@runCatching null

                val urlStr = "https://world.openfoodfacts.org/api/v2/product/$cleanCode.json" +
                        "?fields=code,product_name,product_name_pl,brands,nutriments"

                val body = fetchJson(urlStr)
                val root = JSONObject(body)
                if (root.optInt("status", 0) != 1) return@runCatching null
                val item = root.optJSONObject("product") ?: return@runCatching null
                parseSingleProduct(item, fallbackId = "barcode_$cleanCode")
            }
        }

    private fun fetchJson(urlStr: String): String {
        val connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("User-Agent", "FitLogMD/1.0 (Android; fitlogmd-app@example.com)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private data class SearchHit(val code: String, val name: String)

    private fun parseLightweightHits(jsonString: String): List<SearchHit> {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("hits") ?: return emptyList()
        val list = mutableListOf<SearchHit>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val code = obj.optString("code").filter(Char::isDigit)
            if (code.length < 6) continue
            val name = obj.optString("product_name").trim()
            list.add(SearchHit(code = code, name = name))
        }
        return list
    }

    private fun parseProductsArray(jsonString: String): List<FoodProduct> {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("products") ?: return emptyList()
        val result = mutableListOf<FoodProduct>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            parseSingleProduct(item, fallbackId = "off_$i")?.let { result.add(it) }
        }
        return result
    }

    private fun parseSingleProduct(item: JSONObject, fallbackId: String): FoodProduct? {
        val namePl = item.optString("product_name_pl").trim()
        val nameFallback = item.optString("product_name").trim()
        val name = namePl.ifBlank { nameFallback }
        if (name.isBlank()) return null

        val nutriments = item.optJSONObject("nutriments") ?: return null
        val kcalRaw = nutriments.optDouble("energy-kcal_100g", Double.NaN)
        val kcal = if (!kcalRaw.isNaN()) {
            kcalRaw.toInt()
        } else {
            val kj = nutriments.optDouble("energy_100g", Double.NaN)
            if (!kj.isNaN()) (kj / 4.184).toInt() else return null
        }

        val protein = nutriments.optDouble("proteins_100g", 0.0).toFloat().coerceAtLeast(0f)
        val carbs = nutriments.optDouble("carbohydrates_100g", 0.0).toFloat().coerceAtLeast(0f)
        val fat = nutriments.optDouble("fat_100g", 0.0).toFloat().coerceAtLeast(0f)

        val brandRaw = item.opt("brands")
        val brand = when (brandRaw) {
            is JSONArray -> brandRaw.optString(0, "").trim()
            is String -> brandRaw.substringBefore(",").trim()
            else -> ""
        }
        val code = item.optString("code").ifBlank { fallbackId }

        return FoodProduct(
            id = "off_$code",
            name = name,
            brand = brand,
            kcalPer100g = kcal.coerceAtLeast(0),
            proteinPer100g = protein,
            carbsPer100g = carbs,
            fatPer100g = fat,
            defaultPortionG = 100,
            isOnline = true
        )
    }
}
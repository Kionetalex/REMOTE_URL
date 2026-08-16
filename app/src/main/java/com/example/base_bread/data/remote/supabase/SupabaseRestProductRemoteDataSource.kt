package com.example.base_bread.data.remote.supabase

import com.example.base_bread.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class SupabaseRestProductRemoteDataSource @Inject constructor() : SupabaseProductRemoteDataSource {

    override suspend fun upsertProducts(products: List<ProductRemote>) = withContext(Dispatchers.IO) {
        if (products.isEmpty() || !isConfigured()) return@withContext

        val endpoint = "${baseUrl()}/api/products"
        val payload = JSONArray().apply {
            products.forEach { put(it.toJson()) }
        }.toString()

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        connection.outputStream.use { it.write(payload.toByteArray()) }
        val code = connection.responseCode
        if (code !in 200..299) {
            val errorText = runCatching { connection.errorStream?.bufferedReader()?.readText() }.getOrNull()
            throw IllegalStateException("Remote upsert failed: HTTP $code ${errorText.orEmpty()}")
        }
        connection.disconnect()
    }

    override suspend fun fetchProductsUpdatedSince(updatedAfterEpochMs: Long): List<ProductRemote> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext emptyList()

            val endpoint = "${baseUrl()}/api/products?since=$updatedAfterEpochMs"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                val errorText = runCatching { connection.errorStream?.bufferedReader()?.readText() }.getOrNull()
                throw IllegalStateException("Remote fetch failed: HTTP $code ${errorText.orEmpty()}")
            }

            val body = connection.inputStream.bufferedReader().readText()
            connection.disconnect()

            val array = JSONArray(body)
            buildList {
                for (i in 0 until array.length()) {
                    add(array.getJSONObject(i).toRemote())
                }
            }
        }

    private fun isConfigured(): Boolean {
        return BuildConfig.API_BASE_URL.isNotBlank()
    }

    private fun baseUrl(): String = BuildConfig.API_BASE_URL.trim().removeSuffix("/")

    private fun ProductRemote.toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            put("brand", brand)
            put("image_url", imageUrl)
            put("registered_at_epoch_ms", registeredAtEpochMs)
            put("qty_sold", qtySold)
            put("category", category)
            put("sku", sku)
            put("barcode", barcode)
            put("stock_current", stockCurrent)
            put("stock_min", stockMin)
            put("sale_price", salePrice)
            put("created_at_epoch_ms", createdAtEpochMs)
            put("updated_at_epoch_ms", updatedAtEpochMs)
            put("deleted_at_epoch_ms", deletedAtEpochMs)
        }
    }

    private fun JSONObject.toRemote(): ProductRemote {
        return ProductRemote(
            id = getString("id"),
            name = getString("name"),
            brand = getString("brand"),
            imageUrl = optStringOrNull("image_url"),
            registeredAtEpochMs = optLongEpoch("registered_at_epoch_ms"),
            qtySold = optInt("qty_sold", 0),
            category = getString("category"),
            sku = getString("sku"),
            barcode = optStringOrNull("barcode"),
            stockCurrent = optInt("stock_current", 0),
            stockMin = optInt("stock_min", 0),
            salePrice = optDouble("sale_price", 0.0),
            createdAtEpochMs = optLongEpoch("created_at_epoch_ms"),
            updatedAtEpochMs = optLongEpoch("updated_at_epoch_ms"),
            deletedAtEpochMs = optLongEpochNullable("deleted_at_epoch_ms")
        )
    }

    private fun JSONObject.optStringOrNull(field: String): String? {
        if (isNull(field)) return null
        val value = optString(field, "")
        return value.ifBlank { null }
    }

    private fun JSONObject.optLongEpoch(field: String): Long {
        return when {
            has(field) && !isNull(field) -> try {
                getLong(field)
            } catch (e: Exception) {
                optLong(field, 0L)
            }
            else -> 0L
        }
    }

    private fun JSONObject.optLongEpochNullable(field: String): Long? {
        return if (has(field) && !isNull(field)) runCatching { getLong(field) }.getOrNull() else null
    }
}

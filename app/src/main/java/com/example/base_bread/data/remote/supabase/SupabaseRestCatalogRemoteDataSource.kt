package com.example.base_bread.data.remote.supabase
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
class SupabaseRestCatalogRemoteDataSource @Inject constructor() : SupabaseCatalogRemoteDataSource {

    override suspend fun upsertSuppliers(suppliers: List<SupplierRemote>) = withContext(Dispatchers.IO) {
        if (suppliers.isEmpty() || !isConfigured()) return@withContext
        postJsonArray(
            path = "/api/suppliers",
            body = JSONArray().apply { suppliers.forEach { put(it.toJson()) } }
        )
    }

    override suspend fun fetchSuppliersUpdatedSince(updatedAfterEpochMs: Long): List<SupplierRemote> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext emptyList()
            val body = get("${baseUrl()}/api/suppliers?since=$updatedAfterEpochMs")
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getJSONObject(i).toSupplierRemote())
                }
            }
        }

    override suspend fun upsertProductSupplierPrices(rows: List<ProductSupplierPriceRemote>) =
        withContext(Dispatchers.IO) {
            if (rows.isEmpty() || !isConfigured()) return@withContext
            postJsonArray(
                path = "/api/product-supplier-prices",
                body = JSONArray().apply { rows.forEach { put(it.toJson()) } }
            )
        }

    override suspend fun fetchProductSupplierPricesUpdatedSince(updatedAfterEpochMs: Long): List<ProductSupplierPriceRemote> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext emptyList()
            val body = get("${baseUrl()}/api/product-supplier-prices?since=$updatedAfterEpochMs")
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getJSONObject(i).toPspRemote())
                }
            }
        }

    private fun isConfigured(): Boolean = BuildConfig.API_BASE_URL.isNotBlank()

    private fun baseUrl(): String = BuildConfig.API_BASE_URL.trim().removeSuffix("/")

    private fun postJsonArray(path: String, body: JSONArray) {
        val endpoint = "${baseUrl()}$path"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        connection.outputStream.use { it.write(body.toString().toByteArray()) }
        val code = connection.responseCode
        if (code !in 200..299) {
            val err = runCatching { connection.errorStream?.bufferedReader()?.readText() }.getOrNull()
            throw IllegalStateException("Remote catalog upsert failed: HTTP $code ${err.orEmpty()}")
        }
        connection.disconnect()
    }

    private fun get(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        val code = connection.responseCode
        if (code !in 200..299) {
            val err = runCatching { connection.errorStream?.bufferedReader()?.readText() }.getOrNull()
            throw IllegalStateException("Remote catalog fetch failed: HTTP $code ${err.orEmpty()}")
        }
        val body = connection.inputStream.bufferedReader().readText()
        connection.disconnect()
        return body
    }

    private fun SupplierRemote.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("contact_name", contactName)
        put("phone", phone)
        put("email", email)
        put("created_at_epoch_ms", createdAtEpochMs)
        put("updated_at_epoch_ms", updatedAtEpochMs)
    }

    private fun JSONObject.toSupplierRemote(): SupplierRemote = SupplierRemote(
        id = getString("id"),
        name = getString("name"),
        contactName = optStringOrNull("contact_name"),
        phone = optStringOrNull("phone"),
        email = optStringOrNull("email"),
        createdAtEpochMs = optLongEpoch("created_at_epoch_ms"),
        updatedAtEpochMs = optLongEpoch("updated_at_epoch_ms")
    )

    private fun ProductSupplierPriceRemote.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("product_id", productId)
        put("supplier_id", supplierId)
        put("purchase_price", purchasePrice)
        put("currency", currency)
        put("updated_at_epoch_ms", updatedAtEpochMs)
    }

    private fun JSONObject.toPspRemote(): ProductSupplierPriceRemote = ProductSupplierPriceRemote(
        id = getString("id"),
        productId = getString("product_id"),
        supplierId = getString("supplier_id"),
        purchasePrice = optDouble("purchase_price", 0.0),
        currency = optString("currency", "PEN"),
        updatedAtEpochMs = optLongEpoch("updated_at_epoch_ms")
    )

    private fun JSONObject.optStringOrNull(field: String): String? {
        if (isNull(field)) return null
        val v = optString(field, "")
        return v.ifBlank { null }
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
}

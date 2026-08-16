package com.example.base_bread.data.remote.supabase

import com.example.base_bread.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class SupabaseRestReportsRemoteDataSource @Inject constructor() : SupabaseReportsRemoteDataSource {

    override suspend fun getTopSellingByMonth(year: Int, month: Int, limit: Int): List<RpcTopSellingDto> =
        postRpc(
            rpcName = "rpc_top_selling_by_month",
            body = JSONObject()
                .put("p_year", year)
                .put("p_month", month)
                .put("p_limit", limit)
        ) { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RpcTopSellingDto(
                            productId = o.getString("product_id"),
                            productName = o.getString("product_name"),
                            totalSold = o.optInt("total_sold", 0),
                            totalRevenue = o.optDouble("total_revenue", 0.0)
                        )
                    )
                }
            }
        }

    override suspend fun getMonthlySalesComparison(year: Int): List<RpcMonthlySalesDto> =
        postRpc(
            rpcName = "rpc_monthly_sales_comparison",
            body = JSONObject().put("p_year", year)
        ) { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RpcMonthlySalesDto(
                            month = o.optInt("month", 0),
                            totalUnits = o.optInt("total_units", 0),
                            totalRevenue = o.optDouble("total_revenue", 0.0)
                        )
                    )
                }
            }
        }

    override suspend fun getLowStockProducts(): List<RpcLowStockDto> =
        postRpc(
            rpcName = "rpc_low_stock_products",
            body = JSONObject()
        ) { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RpcLowStockDto(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            brand = o.getString("brand"),
                            sku = o.getString("sku"),
                            category = o.getString("category"),
                            stockCurrent = o.optInt("stock_current", 0),
                            stockMin = o.optInt("stock_min", 0),
                            shortage = o.optInt("shortage", 0)
                        )
                    )
                }
            }
        }

    private suspend fun <T> postRpc(
        rpcName: String,
        body: JSONObject,
        mapper: (JSONArray) -> T
    ): T = withContext(Dispatchers.IO) {
        require(BuildConfig.API_BASE_URL.isNotBlank()) { "API_BASE_URL vacío" }

        val endpoint = "${BuildConfig.API_BASE_URL.trimEnd('/')}/api/reports/$rpcName"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        connection.outputStream.use { it.write(body.toString().toByteArray()) }

        val code = connection.responseCode
        val response = if (code in 200..299) {
            connection.inputStream.bufferedReader().readText()
        } else {
            val error = connection.errorStream?.bufferedReader()?.readText().orEmpty()
            throw IllegalStateException("RPC $rpcName falló HTTP $code: $error")
        }
        connection.disconnect()

        mapper(JSONArray(response))
    }
}

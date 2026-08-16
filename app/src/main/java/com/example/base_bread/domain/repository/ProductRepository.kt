package com.example.base_bread.domain.repository

import com.example.base_bread.data.local.entity.ProductEntity
import com.example.base_bread.data.local.model.TopSellingItem
import com.example.base_bread.domain.model.MonthlySalesPoint
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun observeProducts(
        query: String,
        brand: String?,
        category: String?
    ): Flow<List<ProductEntity>>

    fun observeLowStock(): Flow<List<ProductEntity>>
    fun observeTopSellingByMonth(year: String, month: String, limit: Int = 10): Flow<List<TopSellingItem>>
    fun observeTopSellingByYear(year: String, limit: Int = 10): Flow<List<TopSellingItem>>

    suspend fun upsertProduct(product: ProductEntity)

    suspend fun softDeleteProduct(productId: String)
    suspend fun getProductByBarcodeOrSku(code: String): ProductEntity?
    suspend fun addStockToProduct(productId: String, quantity: Int)
    suspend fun recordSaleForProduct(productId: String, quantity: Int)
    suspend fun syncWithRemote()
    suspend fun fetchRemoteMonthlyComparison(year: Int): List<MonthlySalesPoint>
    fun observeLocalMonthlyComparison(year: Int): Flow<List<MonthlySalesPoint>>
}

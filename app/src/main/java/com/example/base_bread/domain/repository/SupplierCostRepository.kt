package com.example.base_bread.domain.repository

import com.example.base_bread.data.local.entity.SupplierEntity
import com.example.base_bread.data.local.model.ProductSupplierOfferRow
import kotlinx.coroutines.flow.Flow

interface SupplierCostRepository {
    fun observeAllSuppliers(): Flow<List<SupplierEntity>>
    fun observePurchaseOffersForProduct(productId: String): Flow<List<ProductSupplierOfferRow>>
    suspend fun addOrUpdatePurchasePrice(
        productId: String,
        supplierName: String,
        purchasePrice: Double,
        currency: String = "PEN"
    )
}

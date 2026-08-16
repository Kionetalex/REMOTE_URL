package com.example.base_bread.data.remote.supabase

data class ProductSupplierPriceRemote(
    val id: String,
    val productId: String,
    val supplierId: String,
    val purchasePrice: Double,
    val currency: String,
    val updatedAtEpochMs: Long
)

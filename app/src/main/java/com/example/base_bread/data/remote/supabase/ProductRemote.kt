package com.example.base_bread.data.remote.supabase

data class ProductRemote(
    val id: String,
    val name: String,
    val brand: String,
    val imageUrl: String?,
    val registeredAtEpochMs: Long,
    val qtySold: Int,
    val category: String,
    val sku: String,
    val barcode: String?,
    val stockCurrent: Int,
    val stockMin: Int,
    val salePrice: Double,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val deletedAtEpochMs: Long?
)

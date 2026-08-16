package com.example.base_bread.data.local.model

import androidx.room.ColumnInfo

data class ProductSupplierOfferRow(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "productId") val productId: String,
    @ColumnInfo(name = "supplierId") val supplierId: String,
    @ColumnInfo(name = "supplierName") val supplierName: String,
    @ColumnInfo(name = "purchasePrice") val purchasePrice: Double,
    @ColumnInfo(name = "currency") val currency: String
)

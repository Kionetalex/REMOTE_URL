package com.example.base_bread.data.remote.supabase

data class RpcTopSellingDto(
    val productId: String,
    val productName: String,
    val totalSold: Int,
    val totalRevenue: Double
)

data class RpcMonthlySalesDto(
    val month: Int,
    val totalUnits: Int,
    val totalRevenue: Double
)

data class RpcLowStockDto(
    val id: String,
    val name: String,
    val brand: String,
    val sku: String,
    val category: String,
    val stockCurrent: Int,
    val stockMin: Int,
    val shortage: Int
)

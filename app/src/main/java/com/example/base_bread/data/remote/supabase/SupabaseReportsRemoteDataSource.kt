package com.example.base_bread.data.remote.supabase

interface SupabaseReportsRemoteDataSource {
    suspend fun getTopSellingByMonth(year: Int, month: Int, limit: Int = 10): List<RpcTopSellingDto>
    suspend fun getMonthlySalesComparison(year: Int): List<RpcMonthlySalesDto>
    suspend fun getLowStockProducts(): List<RpcLowStockDto>
}

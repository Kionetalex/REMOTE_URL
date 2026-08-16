package com.example.base_bread.data.remote.supabase

interface SupabaseProductRemoteDataSource {
    suspend fun upsertProducts(products: List<ProductRemote>)
    suspend fun fetchProductsUpdatedSince(updatedAfterEpochMs: Long): List<ProductRemote>
}

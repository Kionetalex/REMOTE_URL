package com.example.base_bread.data.remote.supabase

interface SupabaseCatalogRemoteDataSource {
    suspend fun upsertSuppliers(suppliers: List<SupplierRemote>)
    suspend fun fetchSuppliersUpdatedSince(updatedAfterEpochMs: Long): List<SupplierRemote>
    suspend fun upsertProductSupplierPrices(rows: List<ProductSupplierPriceRemote>)
    suspend fun fetchProductSupplierPricesUpdatedSince(updatedAfterEpochMs: Long): List<ProductSupplierPriceRemote>
}

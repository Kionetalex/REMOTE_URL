package com.example.base_bread.data.remote.supabase

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementación temporal.
 * Reemplazar por una implementación real usando supabase-kt o PostgREST HTTP.
 */
@Singleton
class NoOpSupabaseProductRemoteDataSource @Inject constructor() : SupabaseProductRemoteDataSource {
    override suspend fun upsertProducts(products: List<ProductRemote>) = Unit

    override suspend fun fetchProductsUpdatedSince(updatedAfterEpochMs: Long): List<ProductRemote> {
        return emptyList()
    }
}

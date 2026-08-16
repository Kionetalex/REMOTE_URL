package com.example.base_bread.core.di

import com.example.base_bread.data.remote.supabase.SupabaseCatalogRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseRestCatalogRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseRestProductRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseRestReportsRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseProductRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseReportsRemoteDataSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RemoteModule {

    @Binds
    @Singleton
    abstract fun bindSupabaseRemoteDataSource(
        impl: SupabaseRestProductRemoteDataSource
    ): SupabaseProductRemoteDataSource

    @Binds
    @Singleton
    abstract fun bindReportsRemoteDataSource(
        impl: SupabaseRestReportsRemoteDataSource
    ): SupabaseReportsRemoteDataSource

    @Binds
    @Singleton
    abstract fun bindCatalogRemoteDataSource(
        impl: SupabaseRestCatalogRemoteDataSource
    ): SupabaseCatalogRemoteDataSource
}

package com.example.base_bread.core.di

import com.example.base_bread.data.repository.ProductRepositoryImpl
import com.example.base_bread.data.repository.SupplierCostRepositoryImpl
import com.example.base_bread.domain.repository.ProductRepository
import com.example.base_bread.domain.repository.SupplierCostRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(
        impl: ProductRepositoryImpl
    ): ProductRepository

    @Binds
    @Singleton
    abstract fun bindSupplierCostRepository(
        impl: SupplierCostRepositoryImpl
    ): SupplierCostRepository
}

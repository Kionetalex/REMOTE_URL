package com.example.base_bread.core.di

import com.example.base_bread.core.barcode.BarcodeScanner
import com.example.base_bread.core.barcode.NoOpBarcodeScanner
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BarcodeModule {
    @Binds
    @Singleton
    abstract fun bindBarcodeScanner(impl: NoOpBarcodeScanner): BarcodeScanner
}

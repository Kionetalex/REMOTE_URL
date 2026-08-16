package com.example.base_bread.core.di

import android.content.Context
import androidx.room.Room
import com.example.base_bread.core.database.AppDatabase
import com.example.base_bread.data.local.dao.ProductDao
import com.example.base_bread.data.local.dao.ProductSupplierPriceDao
import com.example.base_bread.data.local.dao.SalesDao
import com.example.base_bread.data.local.dao.SupplierDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "base_bread.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideProductDao(db: AppDatabase): ProductDao = db.productDao()

    @Provides
    fun provideSupplierDao(db: AppDatabase): SupplierDao = db.supplierDao()

    @Provides
    fun provideProductSupplierPriceDao(db: AppDatabase): ProductSupplierPriceDao =
        db.productSupplierPriceDao()

    @Provides
    fun provideSalesDao(db: AppDatabase): SalesDao = db.salesDao()
}

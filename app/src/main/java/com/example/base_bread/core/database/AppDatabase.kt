package com.example.base_bread.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.base_bread.core.database.converters.InstantConverters
import com.example.base_bread.data.local.dao.ProductDao
import com.example.base_bread.data.local.dao.ProductSupplierPriceDao
import com.example.base_bread.data.local.dao.SalesDao
import com.example.base_bread.data.local.dao.SupplierDao
import com.example.base_bread.data.local.entity.ProductEntity
import com.example.base_bread.data.local.entity.ProductSupplierPriceEntity
import com.example.base_bread.data.local.entity.SalesRecordEntity
import com.example.base_bread.data.local.entity.SupplierEntity

@Database(
    entities = [
        ProductEntity::class,
        SupplierEntity::class,
        ProductSupplierPriceEntity::class,
        SalesRecordEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(InstantConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun supplierDao(): SupplierDao
    abstract fun productSupplierPriceDao(): ProductSupplierPriceDao
    abstract fun salesDao(): SalesDao
}

package com.example.base_bread.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

@Entity(
    tableName = "products",
    indices = [
        Index(value = ["sku"], unique = true),
        Index(value = ["barcode"]),
        Index(value = ["name"]),
        Index(value = ["brand"]),
        Index(value = ["category"]),
        Index(value = ["stock_current", "stock_min"])
    ]
)
data class ProductEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "brand")
    val brand: String,
    @ColumnInfo(name = "image_url")
    val imageUrl: String? = null,
    @ColumnInfo(name = "registered_at")
    val registeredAt: Instant = Instant.now(),
    @ColumnInfo(name = "qty_sold")
    val qtySold: Int = 0,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "sku")
    val sku: String,
    @ColumnInfo(name = "barcode")
    val barcode: String? = null,
    @ColumnInfo(name = "stock_current")
    val stockCurrent: Int,
    @ColumnInfo(name = "stock_min")
    val stockMin: Int,
    @ColumnInfo(name = "sale_price")
    val salePrice: Double,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant = Instant.now(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant = Instant.now(),
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Instant? = null,
    @ColumnInfo(name = "sync_state")
    val syncState: String = "PENDING"
)

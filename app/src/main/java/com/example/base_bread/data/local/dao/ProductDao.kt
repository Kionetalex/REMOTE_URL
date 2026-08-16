package com.example.base_bread.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.base_bread.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface ProductDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<ProductEntity>)

    @Query("SELECT * FROM products WHERE deleted_at IS NULL ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT * FROM products
        WHERE deleted_at IS NULL
          AND (:query = '' OR name LIKE '%' || :query || '%' OR sku LIKE '%' || :query || '%' OR barcode LIKE '%' || :query || '%')
          AND (:brand IS NULL OR brand = :brand)
          AND (:category IS NULL OR category = :category)
        ORDER BY
          CASE WHEN stock_current <= stock_min THEN 0 ELSE 1 END,
          name ASC
        """
    )
    fun observeFiltered(
        query: String,
        brand: String?,
        category: String?
    ): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT * FROM products
        WHERE deleted_at IS NULL
          AND stock_current <= stock_min
        ORDER BY stock_current ASC
        """
    )
    fun observeLowStock(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE deleted_at IS NULL AND barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE deleted_at IS NULL AND sku = :sku LIMIT 1")
    suspend fun getBySku(sku: String): ProductEntity?

    @Query("UPDATE products SET deleted_at = :deletedAt, updated_at = :deletedAt, sync_state = 'PENDING' WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Instant)

    @Query("SELECT * FROM products WHERE sync_state != 'SYNCED'")
    suspend fun getPendingSync(): List<ProductEntity>

    @Query(
        """
        UPDATE products
        SET sync_state = 'SYNCED', updated_at = :syncedAt
        WHERE id IN (:ids)
        """
    )
    suspend fun markSynced(ids: List<String>, syncedAt: Instant)

    @Query(
        """
        SELECT * FROM products
        WHERE deleted_at IS NULL
          AND updated_at > :since
        ORDER BY updated_at ASC
        """
    )
    suspend fun getUpdatedSince(since: Instant): List<ProductEntity>
}

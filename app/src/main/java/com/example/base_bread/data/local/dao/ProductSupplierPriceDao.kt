package com.example.base_bread.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.base_bread.data.local.entity.ProductSupplierPriceEntity
import com.example.base_bread.data.local.model.ProductSupplierOfferRow
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductSupplierPriceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(price: ProductSupplierPriceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(prices: List<ProductSupplierPriceEntity>)

    @Query("SELECT * FROM product_supplier_prices WHERE product_id = :productId ORDER BY purchase_price ASC")
    fun observeByProduct(productId: String): Flow<List<ProductSupplierPriceEntity>>

    @Query(
        """
        SELECT
          psp.id AS id,
          psp.product_id AS productId,
          psp.supplier_id AS supplierId,
          s.name AS supplierName,
          psp.purchase_price AS purchasePrice,
          psp.currency AS currency
        FROM product_supplier_prices psp
        INNER JOIN suppliers s ON s.id = psp.supplier_id
        WHERE psp.product_id = :productId
        ORDER BY psp.purchase_price ASC
        """
    )
    fun observeOffersWithSupplier(productId: String): Flow<List<ProductSupplierOfferRow>>

    @Query(
        "SELECT * FROM product_supplier_prices WHERE product_id = :productId AND supplier_id = :supplierId LIMIT 1"
    )
    suspend fun getByProductAndSupplier(productId: String, supplierId: String): ProductSupplierPriceEntity?

    @Query("SELECT * FROM product_supplier_prices WHERE sync_state != 'SYNCED'")
    suspend fun getPendingSync(): List<ProductSupplierPriceEntity>

    @Query(
        """
        UPDATE product_supplier_prices
        SET sync_state = 'SYNCED', updated_at = :syncedAt
        WHERE id IN (:ids)
        """
    )
    suspend fun markSynced(ids: List<String>, syncedAt: Instant)
}

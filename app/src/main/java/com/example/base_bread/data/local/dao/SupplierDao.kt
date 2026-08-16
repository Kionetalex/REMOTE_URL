package com.example.base_bread.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.base_bread.data.local.entity.SupplierEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(supplier: SupplierEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(suppliers: List<SupplierEntity>)

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun observeAll(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): SupplierEntity?

    @Query("SELECT * FROM suppliers WHERE sync_state != 'SYNCED'")
    suspend fun getPendingSync(): List<SupplierEntity>

    @Query(
        """
        UPDATE suppliers
        SET sync_state = 'SYNCED', updated_at = :syncedAt
        WHERE id IN (:ids)
        """
    )
    suspend fun markSynced(ids: List<String>, syncedAt: Instant)
}

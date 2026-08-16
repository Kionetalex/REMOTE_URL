package com.example.base_bread.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.base_bread.data.local.entity.SalesRecordEntity
import com.example.base_bread.data.local.model.MonthlySalesAggregate
import com.example.base_bread.data.local.model.TopSellingItem
import kotlinx.coroutines.flow.Flow

@Dao
interface SalesDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: SalesRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<SalesRecordEntity>)

    @Query(
        """
        SELECT s.product_id AS productId, p.name AS productName, SUM(s.quantity) AS totalSold
        FROM sales_records s
        INNER JOIN products p ON p.id = s.product_id
        WHERE strftime('%Y', datetime(s.sold_at / 1000, 'unixepoch')) = :year
          AND strftime('%m', datetime(s.sold_at / 1000, 'unixepoch')) = :month
        GROUP BY s.product_id, p.name
        ORDER BY totalSold DESC
        LIMIT :limit
        """
    )
    fun observeTopSellingByMonth(year: String, month: String, limit: Int = 10): Flow<List<TopSellingItem>>

    @Query(
        """
        SELECT s.product_id AS productId, p.name AS productName, SUM(s.quantity) AS totalSold
        FROM sales_records s
        INNER JOIN products p ON p.id = s.product_id
        WHERE strftime('%Y', datetime(s.sold_at / 1000, 'unixepoch')) = :year
        GROUP BY s.product_id, p.name
        ORDER BY totalSold DESC
        LIMIT :limit
        """
    )
    fun observeTopSellingByYear(year: String, limit: Int = 10): Flow<List<TopSellingItem>>

    @Query(
        """
        SELECT
          CAST(strftime('%m', datetime(s.sold_at / 1000, 'unixepoch')) AS INTEGER) AS month,
          COALESCE(SUM(s.quantity), 0) AS totalUnits,
          COALESCE(SUM(s.quantity * s.unit_price), 0) AS totalRevenue
        FROM sales_records s
        INNER JOIN products p ON p.id = s.product_id
        WHERE p.deleted_at IS NULL
          AND strftime('%Y', datetime(s.sold_at / 1000, 'unixepoch')) = :year
        GROUP BY month
        ORDER BY month ASC
        """
    )
    fun observeMonthlyComparison(year: String): Flow<List<MonthlySalesAggregate>>
}

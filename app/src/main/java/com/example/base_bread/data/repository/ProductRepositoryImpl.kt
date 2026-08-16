package com.example.base_bread.data.repository

import com.example.base_bread.data.local.dao.ProductDao
import com.example.base_bread.data.local.dao.ProductSupplierPriceDao
import com.example.base_bread.data.local.dao.SalesDao
import com.example.base_bread.data.local.dao.SupplierDao
import com.example.base_bread.data.local.entity.ProductEntity
import com.example.base_bread.data.local.entity.ProductSupplierPriceEntity
import com.example.base_bread.data.local.entity.SalesRecordEntity
import com.example.base_bread.data.local.entity.SupplierEntity
import com.example.base_bread.data.local.model.TopSellingItem
import com.example.base_bread.data.remote.supabase.ProductRemote
import com.example.base_bread.data.remote.supabase.ProductSupplierPriceRemote
import com.example.base_bread.data.remote.supabase.SupabaseCatalogRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseProductRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupabaseReportsRemoteDataSource
import com.example.base_bread.data.remote.supabase.SupplierRemote
import com.example.base_bread.core.sync.SyncStateStore
import com.example.base_bread.domain.model.MonthlySalesPoint
import com.example.base_bread.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import java.time.Instant

class ProductRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val supplierDao: SupplierDao,
    private val productSupplierPriceDao: ProductSupplierPriceDao,
    private val salesDao: SalesDao,
    private val remoteDataSource: SupabaseProductRemoteDataSource,
    private val catalogRemoteDataSource: SupabaseCatalogRemoteDataSource,
    private val reportsRemoteDataSource: SupabaseReportsRemoteDataSource,
    private val syncStateStore: SyncStateStore
) : ProductRepository {

    override fun observeProducts(
        query: String,
        brand: String?,
        category: String?
    ): Flow<List<ProductEntity>> = productDao.observeFiltered(query, brand, category)

    override fun observeLowStock(): Flow<List<ProductEntity>> = productDao.observeLowStock()

    override fun observeTopSellingByMonth(
        year: String,
        month: String,
        limit: Int
    ): Flow<List<TopSellingItem>> = salesDao.observeTopSellingByMonth(year, month, limit)

    override fun observeTopSellingByYear(
        year: String,
        limit: Int
    ): Flow<List<TopSellingItem>> = salesDao.observeTopSellingByYear(year, limit)

    override suspend fun upsertProduct(product: ProductEntity) {
        productDao.upsert(product)
    }

    override suspend fun softDeleteProduct(productId: String) {
        productDao.softDelete(productId, Instant.now())
    }

    override suspend fun getProductByBarcodeOrSku(code: String): ProductEntity? {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return null
        return productDao.getByBarcode(trimmed) ?: productDao.getBySku(trimmed)
    }

    override suspend fun addStockToProduct(productId: String, quantity: Int) {
        require(quantity > 0) { "La cantidad debe ser mayor que cero" }
        val current = productDao.getById(productId) ?: return
        productDao.upsert(
            current.copy(
                stockCurrent = current.stockCurrent + quantity,
                updatedAt = Instant.now(),
                syncState = "PENDING"
            )
        )
    }

    override suspend fun recordSaleForProduct(productId: String, quantity: Int) {
        require(quantity > 0) { "La cantidad debe ser mayor que cero" }
        val current = productDao.getById(productId) ?: return
        require(current.stockCurrent >= quantity) {
            "Stock insuficiente: hay ${current.stockCurrent} y se pidieron $quantity"
        }
        salesDao.insert(
            SalesRecordEntity(
                productId = productId,
                quantity = quantity,
                unitPrice = current.salePrice,
                soldAt = Instant.now()
            )
        )
        productDao.upsert(
            current.copy(
                stockCurrent = current.stockCurrent - quantity,
                qtySold = current.qtySold + quantity,
                updatedAt = Instant.now(),
                syncState = "PENDING"
            )
        )
    }

    override suspend fun syncWithRemote() {
        val syncedAt = Instant.now()

        val pendingSuppliers = supplierDao.getPendingSync()
        if (pendingSuppliers.isNotEmpty()) {
            catalogRemoteDataSource.upsertSuppliers(pendingSuppliers.map(::supplierToRemote))
            supplierDao.markSynced(pendingSuppliers.map { it.id }, syncedAt)
        }

        val pendingProducts = productDao.getPendingSync()
        if (pendingProducts.isNotEmpty()) {
            remoteDataSource.upsertProducts(pendingProducts.map(::toRemote))
            productDao.markSynced(
                ids = pendingProducts.map { it.id },
                syncedAt = syncedAt
            )
        }

        val pendingPrices = productSupplierPriceDao.getPendingSync()
        if (pendingPrices.isNotEmpty()) {
            catalogRemoteDataSource.upsertProductSupplierPrices(pendingPrices.map(::pspToRemote))
            productSupplierPriceDao.markSynced(pendingPrices.map { it.id }, syncedAt)
        }

        val lastSyncEpochMs = syncStateStore.getLastSyncEpochMs()
        val remoteProducts = remoteDataSource.fetchProductsUpdatedSince(lastSyncEpochMs)
        if (remoteProducts.isNotEmpty()) {
            productDao.upsertAll(remoteProducts.map(::toLocalSynced))
        }

        val remoteSuppliers = catalogRemoteDataSource.fetchSuppliersUpdatedSince(lastSyncEpochMs)
        if (remoteSuppliers.isNotEmpty()) {
            supplierDao.upsertAll(remoteSuppliers.map(::supplierFromRemote))
        }

        val remotePrices = catalogRemoteDataSource.fetchProductSupplierPricesUpdatedSince(lastSyncEpochMs)
        if (remotePrices.isNotEmpty()) {
            productSupplierPriceDao.upsertAll(remotePrices.map(::pspFromRemote))
        }

        syncStateStore.setLastSyncEpochMs(Instant.now().toEpochMilli())
    }

    override suspend fun fetchRemoteMonthlyComparison(year: Int): List<MonthlySalesPoint> {
        return reportsRemoteDataSource.getMonthlySalesComparison(year).map {
            MonthlySalesPoint(
                month = it.month,
                totalUnits = it.totalUnits,
                totalRevenue = it.totalRevenue
            )
        }
    }

    override fun observeLocalMonthlyComparison(year: Int): Flow<List<MonthlySalesPoint>> {
        return salesDao.observeMonthlyComparison(year.toString()).map { rows ->
            val monthMap = rows.associateBy { it.month }
            (1..12).map { month ->
                val row = monthMap[month]
                MonthlySalesPoint(
                    month = month,
                    totalUnits = row?.totalUnits ?: 0,
                    totalRevenue = row?.totalRevenue ?: 0.0
                )
            }
        }
    }

    private fun toRemote(product: ProductEntity): ProductRemote = ProductRemote(
        id = product.id,
        name = product.name,
        brand = product.brand,
        imageUrl = product.imageUrl,
        registeredAtEpochMs = product.registeredAt.toEpochMilli(),
        qtySold = product.qtySold,
        category = product.category,
        sku = product.sku,
        barcode = product.barcode,
        stockCurrent = product.stockCurrent,
        stockMin = product.stockMin,
        salePrice = product.salePrice,
        createdAtEpochMs = product.createdAt.toEpochMilli(),
        updatedAtEpochMs = product.updatedAt.toEpochMilli(),
        deletedAtEpochMs = product.deletedAt?.toEpochMilli()
    )

    private fun supplierToRemote(entity: SupplierEntity): SupplierRemote = SupplierRemote(
        id = entity.id,
        name = entity.name,
        contactName = entity.contactName,
        phone = entity.phone,
        email = entity.email,
        createdAtEpochMs = entity.createdAt.toEpochMilli(),
        updatedAtEpochMs = entity.updatedAt.toEpochMilli()
    )

    private fun supplierFromRemote(remote: SupplierRemote): SupplierEntity = SupplierEntity(
        id = remote.id,
        name = remote.name,
        contactName = remote.contactName,
        phone = remote.phone,
        email = remote.email,
        createdAt = Instant.ofEpochMilli(remote.createdAtEpochMs),
        updatedAt = Instant.ofEpochMilli(remote.updatedAtEpochMs),
        syncState = "SYNCED"
    )

    private fun pspToRemote(entity: ProductSupplierPriceEntity): ProductSupplierPriceRemote =
        ProductSupplierPriceRemote(
            id = entity.id,
            productId = entity.productId,
            supplierId = entity.supplierId,
            purchasePrice = entity.purchasePrice,
            currency = entity.currency,
            updatedAtEpochMs = entity.updatedAt.toEpochMilli()
        )

    private fun pspFromRemote(remote: ProductSupplierPriceRemote): ProductSupplierPriceEntity =
        ProductSupplierPriceEntity(
            id = remote.id,
            productId = remote.productId,
            supplierId = remote.supplierId,
            purchasePrice = remote.purchasePrice,
            currency = remote.currency,
            updatedAt = Instant.ofEpochMilli(remote.updatedAtEpochMs),
            syncState = "SYNCED"
        )

    private fun toLocalSynced(remote: ProductRemote): ProductEntity = ProductEntity(
        id = remote.id,
        name = remote.name,
        brand = remote.brand,
        imageUrl = remote.imageUrl,
        registeredAt = Instant.ofEpochMilli(remote.registeredAtEpochMs),
        qtySold = remote.qtySold,
        category = remote.category,
        sku = remote.sku,
        barcode = remote.barcode,
        stockCurrent = remote.stockCurrent,
        stockMin = remote.stockMin,
        salePrice = remote.salePrice,
        createdAt = Instant.ofEpochMilli(remote.createdAtEpochMs),
        updatedAt = Instant.ofEpochMilli(remote.updatedAtEpochMs),
        deletedAt = remote.deletedAtEpochMs?.let(Instant::ofEpochMilli),
        syncState = "SYNCED"
    )
}

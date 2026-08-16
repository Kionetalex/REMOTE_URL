package com.example.base_bread.data.repository

import com.example.base_bread.data.local.dao.ProductDao
import com.example.base_bread.data.local.dao.ProductSupplierPriceDao
import com.example.base_bread.data.local.dao.SupplierDao
import com.example.base_bread.data.local.entity.ProductSupplierPriceEntity
import com.example.base_bread.data.local.entity.SupplierEntity
import com.example.base_bread.data.local.model.ProductSupplierOfferRow
import com.example.base_bread.domain.repository.SupplierCostRepository
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SupplierCostRepositoryImpl @Inject constructor(
    private val supplierDao: SupplierDao,
    private val productSupplierPriceDao: ProductSupplierPriceDao,
    private val productDao: ProductDao
) : SupplierCostRepository {

    override fun observeAllSuppliers(): Flow<List<SupplierEntity>> = supplierDao.observeAll()

    override fun observePurchaseOffersForProduct(productId: String): Flow<List<ProductSupplierOfferRow>> =
        productSupplierPriceDao.observeOffersWithSupplier(productId)

    override suspend fun addOrUpdatePurchasePrice(
        productId: String,
        supplierName: String,
        purchasePrice: Double,
        currency: String
    ) {
        val name = supplierName.trim()
        require(name.isNotEmpty()) { "Nombre de proveedor vacío" }

        var supplier = supplierDao.getByName(name)
        if (supplier == null) {
            supplierDao.upsert(SupplierEntity(name = name, syncState = "PENDING"))
            supplier = supplierDao.getByName(name) ?: return
        }

        val match = productSupplierPriceDao.getByProductAndSupplier(productId, supplier.id)
        val rowId = match?.id ?: UUID.randomUUID().toString()

        productSupplierPriceDao.upsert(
            ProductSupplierPriceEntity(
                id = rowId,
                productId = productId,
                supplierId = supplier.id,
                purchasePrice = purchasePrice,
                currency = currency,
                updatedAt = Instant.now(),
                syncState = "PENDING"
            )
        )

        val product = productDao.getById(productId) ?: return
        productDao.upsert(
            product.copy(
                syncState = "PENDING",
                updatedAt = Instant.now()
            )
        )
    }
}

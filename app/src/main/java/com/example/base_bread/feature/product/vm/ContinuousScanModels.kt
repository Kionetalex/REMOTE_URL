package com.example.base_bread.feature.product.vm

import com.example.base_bread.data.local.entity.ProductEntity
import java.util.UUID

/** One row in the continuous-scan batch (qty editable in UI). */
data class ContinuousScanLine(
    val rowId: String = UUID.randomUUID().toString(),
    val scannedCode: String,
    /** Null when código no existe en catálogo. */
    val product: ProductEntity?,
    val quantity: Int = 1
)

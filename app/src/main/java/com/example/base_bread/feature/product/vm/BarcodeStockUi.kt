package com.example.base_bread.feature.product.vm

import com.example.base_bread.data.local.entity.ProductEntity

enum class BarcodeMovementKind {
    ENTRADA_INVENTARIO,
    VENTA
}

sealed interface BarcodeStockUi {
    data object Hidden : BarcodeStockUi
    data class NotFound(val code: String) : BarcodeStockUi
    data class Found(val product: ProductEntity, val scannedCode: String) : BarcodeStockUi
}

package com.example.base_bread.core.barcode

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoOpBarcodeScanner @Inject constructor() : BarcodeScanner {
    override suspend fun scan(): String? = null
}

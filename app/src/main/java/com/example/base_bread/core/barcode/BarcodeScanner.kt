package com.example.base_bread.core.barcode

interface BarcodeScanner {
    suspend fun scan(): String?
}

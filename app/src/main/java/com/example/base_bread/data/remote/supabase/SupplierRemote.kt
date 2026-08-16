package com.example.base_bread.data.remote.supabase

data class SupplierRemote(
    val id: String,
    val name: String,
    val contactName: String?,
    val phone: String?,
    val email: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

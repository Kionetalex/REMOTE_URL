package com.example.base_bread.core.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncStateStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("sync_state", Context.MODE_PRIVATE)

    fun getLastSyncEpochMs(): Long = prefs.getLong(KEY_LAST_SYNC_EPOCH_MS, 0L)

    fun setLastSyncEpochMs(value: Long) {
        prefs.edit().putLong(KEY_LAST_SYNC_EPOCH_MS, value).apply()
    }

    private companion object {
        const val KEY_LAST_SYNC_EPOCH_MS = "last_sync_epoch_ms"
    }
}

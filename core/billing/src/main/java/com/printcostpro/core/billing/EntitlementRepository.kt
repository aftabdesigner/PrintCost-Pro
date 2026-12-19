package com.printcostpro.core.billing

import com.printcostpro.core.database.prefs.AppPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EntitlementRepository @Inject constructor(
    private val preferences: AppPreferences,
) {
    private val livePro = MutableStateFlow<Boolean?>(null)

    val isPro: Flow<Boolean> = combine(preferences.isProCached, livePro) { cached, live ->
        live ?: cached
    }

    suspend fun update(entitled: Boolean) {
        livePro.value = entitled
        preferences.setProEntitled(entitled)
    }
}

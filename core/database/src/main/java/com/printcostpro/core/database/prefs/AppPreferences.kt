package com.printcostpro.core.database.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.printcostpro.core.common.di.IoDispatcher
import com.printcostpro.core.common.model.CurrencySettings
import com.printcostpro.core.common.model.UnitSystem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val localePrefs = context.getSharedPreferences("pressquote_locale", Context.MODE_PRIVATE)

    fun languageNow(): String = localePrefs.getString(LANGUAGE_SYNC, null)?.ifBlank { null } ?: "en"

    fun persistLanguageSync(code: String) {
        localePrefs.edit().putString(LANGUAGE_SYNC, code.ifBlank { "en" }).commit()
    }
    val currency: Flow<CurrencySettings> = dataStore.data.map { prefs ->
        CurrencySettings(
            code = prefs[CURRENCY_CODE] ?: "USD",
            symbol = prefs[CURRENCY_SYMBOL] ?: "$",
        )
    }

    val unitSystem: Flow<UnitSystem> = dataStore.data.map { prefs ->
        if (prefs[USE_CENTIMETERS] == true) UnitSystem.CENTIMETERS else UnitSystem.INCHES
    }

    val isProCached: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[PRO_ENTITLED] == true
    }

    val savedJobCountHint: Flow<Int> = dataStore.data.map { prefs ->
        prefs[FREE_JOB_COUNTER] ?: 0
    }

    val firstRunComplete: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[FIRST_RUN_COMPLETE] == true
    }

    val preferredMode: Flow<String> = dataStore.data.map { prefs ->
        prefs[PREFERRED_MODE] ?: "DTF_DTG"
    }

    val language: Flow<String> = dataStore.data.map { prefs ->
        val stored = prefs[LANGUAGE]
        if (!stored.isNullOrBlank()) {
            persistLanguageSync(stored)
            stored
        } else {
            languageNow()
        }
    }

    val theme: Flow<String> = dataStore.data.map { prefs ->
        prefs[THEME] ?: "System"
    }

    val quoteSerial: Flow<Int> = dataStore.data.map { prefs ->
        prefs[QUOTE_SERIAL] ?: 1
    }

    val draftJson: Flow<String?> = dataStore.data.map { prefs ->
        prefs[DRAFT_JSON]
    }

    val workingJobJson: Flow<String?> = dataStore.data.map { prefs ->
        prefs[WORKING_JOB_JSON]
    }

    val customJobJson: Flow<String?> = dataStore.data.map { prefs ->
        prefs[CUSTOM_JOB_JSON]
    }

    val pricedCurrency: Flow<String?> = dataStore.data.map { prefs ->
        prefs[PRICED_CURRENCY]
    }

    suspend fun setCurrency(code: String, symbol: String) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[CURRENCY_CODE] = code.ifBlank { "USD" }
            prefs[CURRENCY_SYMBOL] = symbol.ifBlank { "$" }
        }
    }

    suspend fun setUnitSystem(system: UnitSystem) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[USE_CENTIMETERS] = system == UnitSystem.CENTIMETERS
        }
    }

    suspend fun setProEntitled(entitled: Boolean) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[PRO_ENTITLED] = entitled
        }
    }

    suspend fun setSavedJobCount(count: Int) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[FREE_JOB_COUNTER] = count.coerceAtLeast(0)
        }
    }

    suspend fun setFirstRunComplete(complete: Boolean) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[FIRST_RUN_COMPLETE] = complete
        }
    }

    suspend fun setPreferredMode(mode: String) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[PREFERRED_MODE] = mode
        }
    }

    suspend fun setLanguage(code: String) = withContext(ioDispatcher) {
        val normalized = code.ifBlank { "en" }
        persistLanguageSync(normalized)
        dataStore.edit { prefs ->
            prefs[LANGUAGE] = normalized
        }
    }

    suspend fun setTheme(theme: String) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            prefs[THEME] = theme.ifBlank { "System" }
        }
    }

    suspend fun nextQuoteSerial(): Int = withContext(ioDispatcher) {
        var next = 1
        dataStore.edit { prefs ->
            next = (prefs[QUOTE_SERIAL] ?: 1)
            prefs[QUOTE_SERIAL] = next + 1
        }
        next
    }

    suspend fun peekQuoteSerial(): Int = withContext(ioDispatcher) {
        var current = 1
        dataStore.edit { prefs ->
            current = prefs[QUOTE_SERIAL] ?: 1
        }
        current
    }

    suspend fun advanceQuoteSerialPast(serial: Int) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            val current = prefs[QUOTE_SERIAL] ?: 1
            if (serial + 1 > current) prefs[QUOTE_SERIAL] = serial + 1
        }
    }

    suspend fun setDraftJson(json: String?) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            if (json.isNullOrBlank()) prefs.remove(DRAFT_JSON) else prefs[DRAFT_JSON] = json
        }
    }

    suspend fun setWorkingJobJson(json: String?) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            if (json.isNullOrBlank()) prefs.remove(WORKING_JOB_JSON) else prefs[WORKING_JOB_JSON] = json
        }
    }

    suspend fun setCustomJobJson(json: String?) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            if (json.isNullOrBlank()) prefs.remove(CUSTOM_JOB_JSON) else prefs[CUSTOM_JOB_JSON] = json
        }
    }

    suspend fun setPricedCurrency(code: String?) = withContext(ioDispatcher) {
        dataStore.edit { prefs ->
            if (code.isNullOrBlank()) prefs.remove(PRICED_CURRENCY) else prefs[PRICED_CURRENCY] = code
        }
    }

    private companion object {
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val USE_CENTIMETERS = booleanPreferencesKey("use_centimeters")
        val PRO_ENTITLED = booleanPreferencesKey("pro_entitled")
        val FREE_JOB_COUNTER = intPreferencesKey("free_job_counter")
        val FIRST_RUN_COMPLETE = booleanPreferencesKey("first_run_complete")
        val PREFERRED_MODE = stringPreferencesKey("preferred_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val QUOTE_SERIAL = intPreferencesKey("quote_serial")
        val DRAFT_JSON = stringPreferencesKey("draft_json")
        val WORKING_JOB_JSON = stringPreferencesKey("working_job_json")
        val CUSTOM_JOB_JSON = stringPreferencesKey("custom_job_json")
        val PRICED_CURRENCY = stringPreferencesKey("priced_currency")
        const val LANGUAGE_SYNC = "language"
    }
}

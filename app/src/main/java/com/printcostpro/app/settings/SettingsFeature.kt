package com.printcostpro.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.billing.BillingService
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.common.model.UnitSystem
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.ShopProfileRepository
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class SettingsUiState(
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val unitSystem: UnitSystem = UnitSystem.INCHES,
    val shop: ShopProfile = ShopProfile(),
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val shopProfileRepository: ShopProfileRepository,
    private val billingService: BillingService,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(preferences.currency, preferences.unitSystem, shopProfileRepository.observe()) { currency, units, shop ->
                SettingsUiState(
                    currencyCode = currency.code,
                    currencySymbol = currency.symbol,
                    unitSystem = units,
                    shop = shop,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun setCurrency(code: String, symbol: String) {
        viewModelScope.launch { preferences.setCurrency(code, symbol) }
    }

    fun setUnits(system: UnitSystem) {
        viewModelScope.launch { preferences.setUnitSystem(system) }
    }

    fun saveShop(shop: ShopProfile) {
        viewModelScope.launch { shopProfileRepository.save(shop) }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val restored = billingService.restorePurchases()
            _uiState.value = _uiState.value.copy(
                message = if (restored) "Pro purchase restored." else "No active Pro purchase found.",
            )
        }
    }
}

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onCurrency = viewModel::setCurrency,
        onUnits = viewModel::setUnits,
        onSaveShop = viewModel::saveShop,
        onRestore = viewModel::restorePurchases,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onCurrency: (String, String) -> Unit,
    onUnits: (UnitSystem) -> Unit,
    onSaveShop: (ShopProfile) -> Unit,
    onRestore: () -> Unit,
) {
    varShopState(state, onCurrency, onUnits, onSaveShop, onRestore)
}

@Composable
private fun varShopState(
    state: SettingsUiState,
    onCurrency: (String, String) -> Unit,
    onUnits: (UnitSystem) -> Unit,
    onSaveShop: (ShopProfile) -> Unit,
    onRestore: () -> Unit,
) {
    val shop = state.shop
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text("Currency", style = MaterialTheme.typography.titleMedium)
        TextFieldLine("Currency code", state.currencyCode, { onCurrency(it, state.currencySymbol) })
        TextFieldLine("Currency symbol", state.currencySymbol, { onCurrency(state.currencyCode, it) })
        Text("Units", style = MaterialTheme.typography.titleMedium)
        FilterChip(
            selected = state.unitSystem == UnitSystem.INCHES,
            onClick = { onUnits(UnitSystem.INCHES) },
            label = { Text("Inches") },
        )
        FilterChip(
            selected = state.unitSystem == UnitSystem.CENTIMETERS,
            onClick = { onUnits(UnitSystem.CENTIMETERS) },
            label = { Text("Centimeters") },
        )
        Text("Shop branding", style = MaterialTheme.typography.titleMedium)
        TextFieldLine("Shop name", shop.shopName, { onSaveShop(shop.copy(shopName = it)) })
        TextFieldLine("Contact name", shop.contactName, { onSaveShop(shop.copy(contactName = it)) })
        TextFieldLine("Phone", shop.phone, { onSaveShop(shop.copy(phone = it)) })
        TextFieldLine("Email", shop.email, { onSaveShop(shop.copy(email = it)) })
        TextFieldLine("Address", shop.address, { onSaveShop(shop.copy(address = it)) })
        NumericField("Default tax %", shop.taxPercent.toString(), { value ->
            onSaveShop(shop.copy(taxPercent = value.toDoubleOrNull() ?: 0.0))
        })
        TextFieldLine("Quote footer notes", shop.notes, { onSaveShop(shop.copy(notes = it)) })
        PrimaryAction("Restore purchases", onRestore)
        OutlinedButton(onClick = onRestore) { Text("Restore purchases") }
        Text("Privacy: job data stays on this device. Quotes are shared only when you export a PDF.")
        Text("Terms: PrintCost Pro provides estimating tools. Confirm prices before sending a customer quote.")
        val message = state.message
        if (message != null) Text(message)
    }
}

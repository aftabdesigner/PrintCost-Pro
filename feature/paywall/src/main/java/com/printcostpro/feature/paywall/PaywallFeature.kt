package com.printcostpro.feature.paywall

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.billing.BillingProducts
import com.printcostpro.core.billing.BillingService
import com.printcostpro.core.billing.EntitlementRepository
import com.printcostpro.core.billing.ProOffer
import com.printcostpro.core.designsystem.component.PrimaryAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class PaywallUiState(
    val reason: String = "",
    val offers: List<ProOffer> = emptyList(),
    val isPro: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    private val billingService: BillingService,
    entitlements: EntitlementRepository,
    private val analytics: FirebaseLogUtils,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PaywallUiState())
    val uiState: StateFlow<PaywallUiState> = _uiState.asStateFlow()

    init {
        analytics.logEvent(AnalyticsEvents.PRO_VIEW)
        viewModelScope.launch { billingService.start() }
        viewModelScope.launch {
            combine(billingService.offers, entitlements.isPro, billingService.lastError) { offers, pro, error ->
                PaywallUiState(offers = offers, isPro = pro, error = error)
            }.collect { incoming ->
                _uiState.value = incoming.copy(reason = _uiState.value.reason)
            }
        }
    }

    fun setReason(reason: String) {
        _uiState.value = _uiState.value.copy(reason = reason)
    }

    fun purchase(activity: Activity, productId: String) {
        analytics.logEvent(AnalyticsEvents.PRO_PURCHASE_CLICK, mapOf("sku" to productId))
        val launched = billingService.launchPurchase(activity, productId)
        if (launched) {
            analytics.logEvent(AnalyticsEvents.PURCHASE, mapOf("sku" to productId))
        }
    }

    fun restore() {
        viewModelScope.launch { billingService.restorePurchases() }
    }
}

@Composable
fun PaywallRoute(
    reason: String,
    onClose: () -> Unit,
    viewModel: PaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(reason) { viewModel.setReason(reason) }
    LaunchedEffect(state.isPro) { if (state.isPro) onClose() }
    PaywallScreen(
        state = state,
        onYearly = {
            val activity = context as? Activity
            if (activity != null) viewModel.purchase(activity, BillingProducts.PRO_YEARLY)
        },
        onMonthly = {
            val activity = context as? Activity
            if (activity != null) viewModel.purchase(activity, BillingProducts.PRO_MONTHLY)
        },
        onRestore = viewModel::restore,
        onClose = onClose,
    )
}

@Composable
fun PaywallScreen(
    state: PaywallUiState,
    onYearly: () -> Unit,
    onMonthly: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
) {
    val yearly = state.offers.firstOrNull { it.productId == BillingProducts.PRO_YEARLY }
    val monthly = state.offers.firstOrNull { it.productId == BillingProducts.PRO_MONTHLY }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("PrintCost Pro", style = MaterialTheme.typography.headlineMedium)
        Text(reasonCopy(state.reason), style = MaterialTheme.typography.bodyLarge)
        Text("• Custom shop logo and branding on every PDF")
        Text("• Unlimited saved jobs beyond the 5 free quotes")
        Text("• Gang sheet batch export")
        Text("No ads. Cancel anytime in Google Play.")
        PrimaryAction("Yearly  ${yearly?.priceLabel ?: BillingProducts.YEARLY_ANCHOR_PRICE}", onYearly)
        OutlinedButton(onClick = onMonthly) {
            Text("Monthly  ${monthly?.priceLabel ?: BillingProducts.MONTHLY_PLACEHOLDER_PRICE}")
        }
        OutlinedButton(onClick = onRestore) { Text("Restore purchases") }
        OutlinedButton(onClick = onClose) { Text("Not now") }
        val error = state.error
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun reasonCopy(reason: String): String = when (reason) {
    "custom_branding" -> "Add your shop logo and contact details to customer quotes."
    "unlimited_saved_jobs" -> "Free shops can keep 5 saved jobs. Pro removes that cap."
    "gang_sheet_batch_export" -> "Export gang sheet batches as branded quote PDFs."
    else -> "Unlock branded quotes and unlimited job history when you need them."
}

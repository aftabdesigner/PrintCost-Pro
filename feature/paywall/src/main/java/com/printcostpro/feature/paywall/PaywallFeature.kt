package com.printcostpro.feature.paywall

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.printcostpro.core.designsystem.component.PressQuoteBrandMark
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.AcidLime
import com.printcostpro.core.designsystem.theme.BarlowCondensed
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
    val yearlySelected: Boolean = true,
    val error: String? = null,
    val success: Boolean = false,
    val restoreEmpty: Boolean = false,
    val manage: Boolean = false,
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
                PaywallUiState(offers = offers, isPro = pro, error = error, yearlySelected = _uiState.value.yearlySelected, reason = _uiState.value.reason)
            }.collect { _uiState.value = it }
        }
    }

    fun setReason(reason: String) {
        _uiState.value = _uiState.value.copy(reason = reason)
    }

    fun selectYearly(yearly: Boolean) {
        _uiState.value = _uiState.value.copy(yearlySelected = yearly)
    }

    fun purchase(activity: Activity) {
        val sku = if (_uiState.value.yearlySelected) BillingProducts.PRO_YEARLY else BillingProducts.PRO_MONTHLY
        analytics.logEvent(AnalyticsEvents.PRO_PURCHASE_CLICK, mapOf("sku" to sku))
        val launched = billingService.launchPurchase(activity, sku)
        if (launched) {
            analytics.logEvent(AnalyticsEvents.PURCHASE, mapOf("sku" to sku))
        }
    }

    fun restore() {
        viewModelScope.launch {
            val restored = billingService.restorePurchases()
            _uiState.value = _uiState.value.copy(restoreEmpty = !restored, success = restored)
        }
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
    LaunchedEffect(state.isPro) { if (state.isPro && reason != "manage") viewModel.selectYearly(state.yearlySelected) }
    PaywallScreen(
        state = state,
        onSelectYearly = viewModel::selectYearly,
        onContinue = {
            val activity = context as? Activity
            if (activity != null) viewModel.purchase(activity)
        },
        onRestore = viewModel::restore,
        onClose = onClose,
    )
}

@Composable
fun PaywallScreen(
    state: PaywallUiState,
    onSelectYearly: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF111413))
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .pageEnter()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                PressQuoteBrandMark(size = 35.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "PRESSQUOTE",
                    color = Color.White,
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 29.sp,
                    maxLines = 1,
                )
            }
            TextButton(onClick = onClose) { Text("Close", color = Color.White) }
        }
        Text(
            reasonCopy(state.reason),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(AcidLime)
                .padding(16.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PressQuoteBrandMark(size = 28.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("PressQuote", color = Color(0xFF111413), style = MaterialTheme.typography.titleMedium)
                }
                Text("QUOTE", color = Color(0xFF193FEB), fontFamily = BarlowCondensed, style = MaterialTheme.typography.headlineMedium)
                Text("Classic DTF tee   × 50", color = Color(0xFF111413))
                Text("TOTAL   $583.50", color = Color(0xFF111413), style = MaterialTheme.typography.titleLarge)
            }
        }
        Text("Put your name on every quote", color = Color.White, style = MaterialTheme.typography.headlineMedium)
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            listOf(
                "Your logo, no app footer",
                "Unlimited quotes and recipes",
                "Batch costing for gang sheets",
                "Local backup and CSV export",
            ).forEach { perk ->
                Text("✓  $perk", color = Color(0xFFFAF9EF), style = MaterialTheme.typography.bodyLarge)
            }
        }
        PlanCard(
            title = "Yearly",
            price = "$49.99",
            subtitle = "About $4.17 per month",
            selected = state.yearlySelected,
            badge = "Best value",
            onClick = { onSelectYearly(true) },
        )
        PlanCard(
            title = "Monthly",
            price = "$5.99",
            subtitle = "Sample monthly price",
            selected = !state.yearlySelected,
            badge = null,
            onClick = { onSelectYearly(false) },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onRestore) { Text("Restore", color = Color(0xFF9DB7FF)) }
            Text("Privacy & terms", color = Color(0xFFC3C7BD), modifier = Modifier.padding(12.dp))
        }
        PrimaryAction(
            if (state.yearlySelected) "Continue · $49.99 / year →" else "Continue · $5.99 / month →",
            onContinue,
        )
        Text(
            "Manage renewal in Google Play.",
            color = Color(0xFFC3C7BD),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        val error = state.error
        if (error != null) Text(error, color = Color(0xFFFF95AC))
        if (state.restoreEmpty) {
            Text("No active plan found", color = Color.White)
            Text("Explore Pro without losing your saved work.", color = Color(0xFFC3C7BD))
        }
        if (state.success || state.isPro) {
            Text("Pro is ready", color = AcidLime, style = MaterialTheme.typography.headlineMedium)
            Text("Unlimited saves and branded quotes", color = Color.White)
        }
        if (state.reason == "manage") {
            Text("Manage Pro access", color = Color.White)
            Text("Free limits apply to new saves.", color = Color(0xFFC3C7BD))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    subtitle: String,
    selected: Boolean,
    badge: String?,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Color(0xFF20365A) else Color(0xFF1C211F))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (badge != null) {
                Text(
                    badge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(AcidLime)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    color = Color(0xFF111413),
                )
            }
        }
        Text(price, color = Color.White, fontFamily = BarlowCondensed, style = MaterialTheme.typography.headlineMedium)
        Text(subtitle, color = Color(0xFFC3C7BD))
        TextButton(onClick = onClick) { Text(if (selected) "Selected" else "Choose", color = AcidLime) }
    }
}

private fun reasonCopy(reason: String): String = when (reason) {
    "custom_branding" -> "Add your shop logo and contact details to customer quotes."
    "unlimited_saved_jobs" -> "Free shops can keep 5 saved jobs. Pro removes that cap."
    "gang_sheet_batch_export" -> "Export gang sheet batches as branded quote PDFs."
    else -> "Put your name on every quote."
}

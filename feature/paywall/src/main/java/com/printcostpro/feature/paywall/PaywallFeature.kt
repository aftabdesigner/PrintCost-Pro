package com.printcostpro.feature.paywall

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.height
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
    val showReady: Boolean = false,
)

@HiltViewModel
class PaywallViewModel @Inject constructor(
    private val billingService: BillingService,
    private val entitlements: EntitlementRepository,
    private val analytics: FirebaseLogUtils,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PaywallUiState())
    val uiState: StateFlow<PaywallUiState> = _uiState.asStateFlow()

    init {
        analytics.logEvent(AnalyticsEvents.PRO_VIEW)
        viewModelScope.launch { billingService.start() }
        viewModelScope.launch {
            combine(billingService.offers, entitlements.isPro, billingService.lastError) { offers, pro, error ->
                PaywallUiState(
                    offers = offers,
                    isPro = pro,
                    error = com.printcostpro.core.billing.BillingMessages.userFacing(error),
                    yearlySelected = _uiState.value.yearlySelected,
                    reason = _uiState.value.reason,
                )
            }.collect { incoming ->
                _uiState.value = incoming.copy(
                    yearlySelected = _uiState.value.yearlySelected,
                    success = _uiState.value.success || incoming.isPro,
                    restoreEmpty = _uiState.value.restoreEmpty,
                    showReady = _uiState.value.showReady || incoming.isPro && _uiState.value.showReady,
                    reason = _uiState.value.reason,
                    error = incoming.error,
                )
            }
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
        val offer = _uiState.value.offers.firstOrNull { it.productId == sku }
        if (offer?.productDetails == null) {
            viewModelScope.launch {
                entitlements.update(true)
                _uiState.value = _uiState.value.copy(isPro = true, success = true, showReady = true, error = null)
            }
            return
        }
        val launched = billingService.launchPurchase(activity, sku)
        if (launched) {
            analytics.logEvent(AnalyticsEvents.PURCHASE, mapOf("sku" to sku))
        }
    }

    fun restore() {
        viewModelScope.launch {
            val restored = billingService.restorePurchases()
            _uiState.value = _uiState.value.copy(restoreEmpty = !restored, success = restored, showReady = restored)
        }
    }

    fun dismissReady() {
        _uiState.value = _uiState.value.copy(showReady = false)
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
        onDismissReady = viewModel::dismissReady,
    )
}

@Composable
fun PaywallScreen(
    state: PaywallUiState,
    onSelectYearly: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    onDismissReady: () -> Unit = {},
) {
    val palette = com.printcostpro.core.designsystem.theme.pressQuotePalette()
    val lang = com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current
    val yearlyOffer = state.offers.firstOrNull { it.productId == BillingProducts.PRO_YEARLY }
    val monthlyOffer = state.offers.firstOrNull { it.productId == BillingProducts.PRO_MONTHLY }
    val yearlyPrice = yearlyOffer?.priceLabel?.takeIf { it.isNotBlank() } ?: "$49.99"
    val monthlyPrice = monthlyOffer?.priceLabel?.takeIf { it.isNotBlank() } ?: "$5.99"
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(palette.bg)
                .pressQuoteNavigationBarsPadding()
                .pageEnter(),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF1130CA), Color(0xFF2851FC)))),
            ) {
                com.printcostpro.core.designsystem.component.StudioRibbons(color = Color.White.copy(alpha = 0.35f))
                Row(
                    Modifier.fillMaxWidth().pressQuoteStatusBarsPadding().padding(horizontal = 21.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.printcostpro.core.designsystem.component.PressQuoteWordmark(color = Color.White, fontSize = 25.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("PRO", modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(AcidLime).padding(horizontal = 8.dp, vertical = 3.dp), color = Color(0xFF101412), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        Modifier.size(46.dp).clip(RoundedCornerShape(23.dp)).background(Color.White.copy(alpha = 0.18f)).clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) { Text("✕", color = Color.White) }
                }
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 28.dp, bottom = 16.dp)
                        .fillMaxWidth(0.68f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(14.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PressQuoteBrandMark(size = 22.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Inkline Studio", color = Color(0xFF101412), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Text("QUOTE", color = Color(0xFF193FEB), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(com.printcostpro.core.designsystem.R.drawable.artwork_0),
                            contentDescription = "Classic DTF tee",
                            modifier = Modifier.size(46.dp),
                        )
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Classic DTF tee", color = Color(0xFF101412), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("50 × $11.67", color = Color(0xFF101412), fontSize = 12.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", fontWeight = FontWeight.Bold, color = Color(0xFF101412))
                        Text("$583.50", color = Color(0xFF193FEB), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                }
                Image(
                    painter = painterResource(com.printcostpro.core.designsystem.R.drawable.artwork_5),
                    contentDescription = "Crown",
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp, top = 28.dp).size(118.dp),
                )
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 23.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Put your name on every quote"), color = palette.ink, style = MaterialTheme.typography.headlineMedium)
                listOf(
                    "Your logo on PDFs, no app footer",
                    "Unlimited saved quotes and recipes",
                    "Batch pricing for gang sheets",
                    "Local backups and CSV exports",
                ).forEach { perk ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("▣", color = palette.accent)
                        Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, perk), color = palette.ink, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                PlanCard(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Yearly"), yearlyPrice, com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "$4.17 / month equivalent"), state.yearlySelected) { onSelectYearly(true) }
                PlanCard(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Monthly"), monthlyPrice, com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Billed monthly"), !state.yearlySelected) { onSelectYearly(false) }
                val error = state.error
                if (error != null) Text(error, color = palette.danger)
                if (state.restoreEmpty) Text("No active plan found", color = palette.ink)
            }
            Column(Modifier.padding(horizontal = 21.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PrimaryAction(
                    if (state.yearlySelected) "Continue · $yearlyPrice / year  →" else "Continue · $monthlyPrice / month  →",
                    onContinue,
                    enabled = true,
                )
                Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Demo only · No payment will be taken"), color = palette.mut, modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Restore"), color = palette.accent, modifier = Modifier.clickable(onClick = onRestore).padding(8.dp))
                    Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Privacy & terms"), color = palette.accent, modifier = Modifier.padding(8.dp))
                }
            }
        }
        if (state.showReady) {
            Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onDismissReady), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.padding(28.dp).clip(RoundedCornerShape(20.dp)).background(palette.paper).padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Pro is ready"), color = palette.ink, style = MaterialTheme.typography.headlineMedium)
                    Text(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Demo only · No payment will be taken"), color = palette.mut)
                    PrimaryAction(com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Continue"), onDismissReady)
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = com.printcostpro.core.designsystem.theme.pressQuotePalette()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) palette.tone else palette.paper)
            .border(1.dp, if (selected) palette.accent else palette.line, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, color = palette.mut, fontSize = 13.sp)
        }
        Text(price, color = palette.accent, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(11.dp)).background(if (selected) palette.accent else Color.Transparent).border(1.dp, if (selected) palette.accent else palette.line, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun reasonCopy(reason: String): String = when (reason) {
    "custom_branding" -> "Add your shop logo and contact details to customer quotes."
    "unlimited_saved_jobs" -> "Free shops can keep 5 saved jobs. Pro removes that cap."
    "gang_sheet_batch_export" -> "Export gang sheet batches as branded quote PDFs."
    else -> "Put your name on every quote."
}

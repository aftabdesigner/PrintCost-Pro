package com.printcostpro.app.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.billing.BillingService
import com.printcostpro.core.billing.EntitlementRepository
import com.printcostpro.core.common.locale.LocaleCatalog
import com.printcostpro.core.common.model.ShopProfile
import com.printcostpro.core.common.model.UnitSystem
import com.printcostpro.core.database.backup.BackupRepository
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.ShopProfileRepository
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.pressQuotePalette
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
    val language: String = "en",
    val theme: String = "System",
    val isPro: Boolean = false,
    val message: String? = null,
    val showLegal: Boolean = false,
    val showGuide: Boolean = false,
    val showRegion: Boolean = false,
    val pendingRestore: String? = null,
    val restoreError: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: AppPreferences,
    private val shopProfileRepository: ShopProfileRepository,
    private val billingService: BillingService,
    private val backupRepository: BackupRepository,
    entitlements: EntitlementRepository,
) : ViewModel() {
    private val extras = MutableStateFlow(SettingsUiState())
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                preferences.currency,
                preferences.unitSystem,
                shopProfileRepository.observe(),
                combine(preferences.language, preferences.theme, entitlements.isPro, extras) { lang, theme, pro, extra ->
                    extra.copy(language = lang, theme = theme, isPro = pro)
                },
            ) { currency, units, shop, extra ->
                extra.copy(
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

    fun setTheme(theme: String) {
        viewModelScope.launch { preferences.setTheme(theme) }
    }

    fun saveShop(shop: ShopProfile) {
        viewModelScope.launch { shopProfileRepository.save(shop) }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            val restored = billingService.restorePurchases()
            extras.value = extras.value.copy(
                message = if (restored) "Pro purchase restored." else "No active plan found",
            )
        }
    }

    fun toggle(transform: (SettingsUiState) -> SettingsUiState) {
        extras.value = transform(extras.value)
    }

    suspend fun exportJson(): String = backupRepository.exportJson()

    suspend fun exportCsv(): String = backupRepository.exportCsv()

    fun confirmRestore(raw: String) {
        extras.value = extras.value.copy(pendingRestore = raw, restoreError = null)
    }

    fun restoreBackup() {
        val raw = extras.value.pendingRestore ?: return
        viewModelScope.launch {
            val result = backupRepository.restore(raw)
            extras.value = extras.value.copy(
                pendingRestore = null,
                restoreError = result.exceptionOrNull()?.message,
                message = if (result.isSuccess) "Backup restored" else null,
            )
        }
    }

    fun invalidBackup() {
        extras.value = extras.value.copy(restoreError = "That file is not a valid PressQuote backup. Your current data is unchanged.")
    }
}

@Composable
fun SettingsRoute(
    onOpenPaywall: (String) -> Unit,
    onOpenLanguage: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val text = if (uri.toString().contains("csv")) viewModel.exportCsv() else viewModel.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(text.toByteArray())
                }
            }
        }
    }
    val importJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text.isNullOrBlank()) viewModel.invalidBackup() else viewModel.confirmRestore(text)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.saveShop(state.shop.copy(logoUri = uri.toString()))
    }
    SettingsScreen(
        state = state,
        onCurrency = viewModel::setCurrency,
        onUnits = viewModel::setUnits,
        onTheme = viewModel::setTheme,
        onSaveShop = viewModel::saveShop,
        onRestorePurchases = viewModel::restorePurchases,
        onToggle = viewModel::toggle,
        onOpenPaywall = onOpenPaywall,
        onOpenLanguage = onOpenLanguage,
        onPickLogo = {
            if (!state.isPro) onOpenPaywall("custom_branding")
            else logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onExportJson = {
            if (!state.isPro) onOpenPaywall("backup")
            else exportJson.launch("PressQuote-backup.json")
        },
        onExportCsv = {
            if (!state.isPro) onOpenPaywall("backup")
            else exportJson.launch("PressQuote-backup.csv")
        },
        onImport = {
            if (!state.isPro) onOpenPaywall("backup")
            else importJson.launch(arrayOf("application/json", "text/*"))
        },
        onConfirmRestore = viewModel::restoreBackup,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onCurrency: (String, String) -> Unit,
    onUnits: (UnitSystem) -> Unit,
    onTheme: (String) -> Unit,
    onSaveShop: (ShopProfile) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggle: ((SettingsUiState) -> SettingsUiState) -> Unit,
    onOpenPaywall: (String) -> Unit,
    onOpenLanguage: () -> Unit,
    onPickLogo: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImport: () -> Unit,
    onConfirmRestore: () -> Unit,
) {
    val shop = state.shop
    val languageName = LocaleCatalog.locales.firstOrNull { it.code == state.language }?.nativeName ?: "English"
    val palette = pressQuotePalette()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .imePadding()
            .pageEnter()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Settings"), style = MaterialTheme.typography.headlineMedium)
        Text(if (state.isPro) "Pro active" else "PressQuote Free", style = MaterialTheme.typography.titleLarge)
        Text(if (state.isPro) "Unlimited saves" else "5 quotes and 5 recipes")
        PrimaryAction(if (state.isPro) "Manage plan" else "Upgrade to Pro", onClick = {
            onOpenPaywall(if (state.isPro) "manage" else "general")
        })
        OutlinedButton(onClick = onRestorePurchases) { Text("Restore") }
        Text("PREFERENCES", style = MaterialTheme.typography.labelLarge)
        Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Shop profile"), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onPickLogo) { Text(if (shop.logoUri == null) "Shop logo" else "Replace logo") }
        TextFieldLine(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Shop name"), shop.shopName, { onSaveShop(shop.copy(shopName = it)) })
        TextFieldLine(
            com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Phone"),
            shop.phone,
            { onSaveShop(shop.copy(phone = com.printcostpro.core.common.text.PhoneNumbers.sanitize(it))) },
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone,
        )
        TextFieldLine("Email", shop.email, { onSaveShop(shop.copy(email = it)) })
        TextFieldLine("Address", shop.address, { onSaveShop(shop.copy(address = it)) })
        TextFieldLine("Website or social handle", shop.website, { onSaveShop(shop.copy(website = it)) })
        NumericField("Tax %", shop.taxPercent.toString(), { value ->
            onSaveShop(shop.copy(taxPercent = value.toDoubleOrNull() ?: 0.0))
        })
        NumericField("Validity in days", shop.validityDays.toString(), { value ->
            onSaveShop(shop.copy(validityDays = value.toIntOrNull() ?: 14))
        })
        TextFieldLine("Quote prefix", shop.quotePrefix, { onSaveShop(shop.copy(quotePrefix = it.ifBlank { "Q" })) })
        TextFieldLine("Notes & payment terms", shop.notes, { onSaveShop(shop.copy(notes = it)) })
        OutlinedButton(onClick = { onToggle { it.copy(showRegion = !state.showRegion) } }) {
            Text("Currency & units  ·  ${state.currencyCode} · ${if (state.unitSystem == UnitSystem.INCHES) "in" else "cm"}")
        }
        if (state.showRegion) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.unitSystem == UnitSystem.INCHES, onClick = { onUnits(UnitSystem.INCHES) }, label = { Text("Inches (in)") })
                FilterChip(selected = state.unitSystem == UnitSystem.CENTIMETERS, onClick = { onUnits(UnitSystem.CENTIMETERS) }, label = { Text("Centimeters (cm)") })
            }
            TextFieldLine("Currency code", state.currencyCode, { onCurrency(it.uppercase(), state.currencySymbol) })
            TextFieldLine("Symbol", state.currencySymbol, { onCurrency(state.currencyCode, it) })
            Text("Prices are relabeled. Dimensions are converted.")
        }
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(palette.soft)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("System", "Light", "Dark").forEach { theme ->
                FilterChip(
                    selected = state.theme == theme,
                    onClick = { onTheme(theme) },
                    label = { Text(theme) },
                    modifier = Modifier.heightIn(min = 40.dp),
                )
            }
        }
        OutlinedButton(onClick = onOpenLanguage) { Text("Language  ·  $languageName") }
        Text("SHOP DATA", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = onExportJson) { Text("JSON backup") }
        OutlinedButton(onClick = onExportCsv) { Text("CSV export") }
        OutlinedButton(onClick = onImport) { Text("Restore backup") }
        Text("Contains client details. Keep the file private.")
        Text("HELP & INFORMATION", style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { onToggle { it.copy(showGuide = !state.showGuide) } }) { Text("Quick guide") }
        OutlinedButton(onClick = { onToggle { it.copy(showLegal = !state.showLegal) } }) { Text("Privacy & terms") }
        Text(LocaleCatalog.t(state.language, "About"), style = MaterialTheme.typography.titleMedium, color = palette.ink)
        Text(
            "PressQuote ${com.printcostpro.app.BuildConfig.VERSION_NAME}  ·  ${LocaleCatalog.t(state.language, "Build")} ${com.printcostpro.app.BuildConfig.GIT_SHA}",
            color = palette.mut,
        )
        if (state.showGuide) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("At $10 cost, a 50% margin gives $20. A 50% markup gives $15.")
                Text("Compare 0° and 90° layouts. Whole sheets are charged, including empty slots.")
            }
        }
        if (state.showLegal) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Your quotes and photos stay on this device.")
                Text("Prices are estimates based on your inputs. Review each quote before sharing it.")
                Text("No tracking or advertising is connected.")
            }
        }
        val pending = state.pendingRestore
        if (pending != null) {
            Text("Replace current data?")
            Text("Current shop data will be replaced.")
            OutlinedButton(onClick = onConfirmRestore) { Text("Restore backup") }
            OutlinedButton(onClick = { onToggle { it.copy(pendingRestore = null) } }) { Text("Cancel") }
        }
        val restoreError = state.restoreError
        if (restoreError != null) {
            Text(restoreError, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onImport) { Text("Choose another file") }
        }
        val message = state.message
        if (message != null) {
            Text(message)
            if (message == "No active plan found") {
                OutlinedButton(onClick = { onOpenPaywall("general") }) { Text("View plans") }
            }
        }
    }
}

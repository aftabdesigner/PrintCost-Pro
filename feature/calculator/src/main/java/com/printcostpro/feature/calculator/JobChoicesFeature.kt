package com.printcostpro.feature.calculator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.common.model.UnitSystem
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.RecipeRepository
import com.printcostpro.core.designsystem.R
import com.printcostpro.core.designsystem.component.PressQuoteBrandMark
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.theme.BarlowCondensed
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class JobChoicesUiState(
    val recipeCount: Int = 0,
    val resumeLabel: String? = null,
    val currencyCode: String = "USD",
    val unitLabel: String = "in",
    val hasDraft: Boolean = false,
    val pendingAction: String? = null,
)

@HiltViewModel
class JobChoicesViewModel @Inject constructor(
    recipes: RecipeRepository,
    private val preferences: AppPreferences,
) : ViewModel() {
    private val _uiState = MutableStateFlow(JobChoicesUiState())
    val uiState: StateFlow<JobChoicesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                recipes.observeRecipes(),
                preferences.workingJobJson,
                preferences.currency,
                preferences.unitSystem,
                preferences.draftJson,
            ) { saved, working, currency, units, draft ->
                val job = JobJson.decodeWorking(working)
                JobChoicesUiState(
                    recipeCount = saved.size,
                    resumeLabel = job?.let { "${it.name} · ${it.currencyCode}" },
                    currencyCode = currency.code,
                    unitLabel = if (units == UnitSystem.CENTIMETERS) "cm" else "in",
                    hasDraft = !draft.isNullOrBlank(),
                )
            }.collect { _uiState.value = it.copy(pendingAction = _uiState.value.pendingAction) }
        }
    }

    fun request(action: String, proceed: () -> Unit) {
        if (_uiState.value.hasDraft && action != "resume") {
            _uiState.value = _uiState.value.copy(pendingAction = action)
        } else {
            proceed()
        }
    }

    fun cancelReplace() {
        _uiState.value = _uiState.value.copy(pendingAction = null)
    }

    fun confirmReplace(proceed: (String) -> Unit) {
        val action = _uiState.value.pendingAction ?: return
        viewModelScope.launch {
            preferences.setDraftJson(null)
            _uiState.value = _uiState.value.copy(pendingAction = null, hasDraft = false)
            proceed(action)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobChoicesRoute(
    onCustomJob: () -> Unit,
    onTemplates: () -> Unit,
    onRecipes: () -> Unit,
    onResume: () -> Unit,
    onLanguage: () -> Unit,
    onTour: () -> Unit,
    onCurrency: () -> Unit,
    onPro: () -> Unit = {},
    onTemplate: (String) -> Unit = {},
    onDebugLauncher: () -> Unit = {},
    viewModel: JobChoicesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JobHomeScreen(
        state = state,
        onCustomJob = { viewModel.request("custom", onCustomJob) },
        onTemplates = { viewModel.request("templates", onTemplates) },
        onRecipes = { viewModel.request("recipes", onRecipes) },
        onResume = onResume,
        onLanguage = onLanguage,
        onTour = onTour,
        onCurrency = onCurrency,
        onPro = onPro,
        onTemplate = onTemplate,
        onDebugLauncher = onDebugLauncher,
        onCancelReplace = viewModel::cancelReplace,
        onConfirmReplace = {
            viewModel.confirmReplace { action ->
                when (action) {
                    "custom" -> onCustomJob()
                    "templates" -> onTemplates()
                    "recipes" -> onRecipes()
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobHomeScreen(
    state: JobChoicesUiState,
    onCustomJob: () -> Unit,
    onTemplates: () -> Unit,
    onRecipes: () -> Unit,
    onResume: () -> Unit,
    onLanguage: () -> Unit,
    onTour: () -> Unit,
    onCurrency: () -> Unit,
    onCancelReplace: () -> Unit,
    onConfirmReplace: () -> Unit,
    onPro: () -> Unit = {},
    onTemplate: (String) -> Unit = {},
    onDebugLauncher: () -> Unit = {},
) {
    val palette = pressQuotePalette()
    val templates = listOf(
        Triple("Classic DTF tee", "DTF / DTG", "DTF_DTG") to R.drawable.artwork_0,
        Triple("Logo polo", "Embroidery", "EMBROIDERY") to R.drawable.artwork_1,
        Triple("11 oz ceramic mug", "Sublimation", "SUBLIMATION") to R.drawable.artwork_2,
        Triple("Two-color hoodie", "Screen printing", "SCREEN_PRINT") to R.drawable.artwork_3,
        Triple("DTF transfer sheet", "Gang sheet", "GANG_SHEET") to R.drawable.artwork_4,
    )
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pageEnter()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 19.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PressQuoteBrandMark(size = 34.dp)
            Spacer(Modifier.size(8.dp))
            com.printcostpro.core.designsystem.component.PressQuoteWordmark(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(
                        enabled = com.printcostpro.feature.calculator.BuildConfig.DEBUG,
                        onClick = onDebugLauncher,
                    ),
                color = palette.ink,
                fontSize = 25.sp,
            )
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(25.dp))
                    .background(Color(0xFFDBFF46))
                    .clickable(onClick = onPro)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .heightIn(min = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("♛  Pro", color = Color(0xFF101412), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.size(8.dp))
            CircleIcon(Icons.Outlined.Language, "Language", onLanguage)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 210.dp)
                .clip(RoundedCornerShape(23.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF214BFF), Color(0xFF132DC6)))),
        ) {
            Image(
                painter = painterResource(R.drawable.artwork_0),
                contentDescription = "Printed tee",
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp)
                    .fillMaxWidth(0.46f)
                    .height(168.dp),
                contentScale = ContentScale.Fit,
            )
            Column(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.58f)
                    .padding(start = 20.dp, end = 8.dp, top = 22.dp, bottom = 20.dp),
            ) {
                val lang = com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current
                val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
                Text(
                    com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Price a print job."),
                    color = Color.White,
                    fontFamily = BarlowCondensed,
                    fontSize = 40.sp,
                    lineHeight = 42.sp,
                    maxLines = 3,
                )
                Text(
                    com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "Use your own costs and profit target."),
                    color = Color(0xFFEAF0FF),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 10.dp, bottom = 16.dp),
                    maxLines = 3,
                )
                Row(
                    Modifier
                        .clip(RoundedCornerShape(15.dp))
                        .background(Color(0xFFDBFF46))
                        .clickable(onClick = onCustomJob)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        com.printcostpro.core.common.locale.LocaleCatalog.t(lang, "New job"),
                        color = Color(0xFF101412),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(if (rtl) "←" else "→", color = Color(0xFF101412), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            HomeChip("${state.currencyCode} · ${state.unitLabel}", Modifier.weight(1f), onCurrency)
            HomeChip("${com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "My recipes")} (${state.recipeCount})", Modifier.weight(1f), onRecipes)
        }
        val resume = state.resumeLabel
        if (resume != null) {
            ChoiceCard(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Resume job"), resume, onResume)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Try a template"), style = MaterialTheme.typography.headlineMedium, color = palette.ink)
            Text("${com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "View all")}  ›", color = palette.accent, modifier = Modifier.clickable(onClick = onTemplates).padding(8.dp))
        }
        Text(com.printcostpro.core.common.locale.LocaleCatalog.t(com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current, "Sample rates · Review before quoting"), color = palette.mut, style = MaterialTheme.typography.bodyMedium)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(19.dp))
                .background(palette.paper)
                .border(1.dp, palette.line, RoundedCornerShape(19.dp))
                .padding(horizontal = 12.dp),
        ) {
            templates.forEachIndexed { index, (meta, art) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onTemplate(meta.third) }
                        .padding(vertical = 10.dp)
                        .heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(58.dp).clip(RoundedCornerShape(14.dp)).background(palette.soft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(painterResource(art), contentDescription = meta.first, modifier = Modifier.size(50.dp), contentScale = ContentScale.Fit)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(meta.first, style = MaterialTheme.typography.titleMedium, color = palette.ink)
                        Text(meta.second, color = palette.mut)
                    }
                    Text("›", color = palette.mut, style = MaterialTheme.typography.titleLarge)
                }
                if (index < templates.lastIndex) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.line))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (state.pendingAction != null) {
        ModalBottomSheet(
            onDismissRequest = onCancelReplace,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Start a different job?", style = MaterialTheme.typography.headlineMedium)
                Text("This replaces your unsaved quote draft. Saved quotes and recipes stay unchanged.")
                OutlinedButton(
                    onClick = onConfirmReplace,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Replace draft", color = palette.danger) }
                OutlinedButton(
                    onClick = onCancelReplace,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Cancel") }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HomeChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    val palette = pressQuotePalette()
    Box(
        modifier
            .clip(RoundedCornerShape(15.dp))
            .background(palette.paper)
            .border(1.dp, palette.line, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 53.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = palette.ink)
    }
}

@Composable
private fun ChoiceCard(title: String, subtitle: String, onClick: () -> Unit, trailing: String? = null) {
    val palette = pressQuotePalette()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(palette.paper)
            .border(1.dp, palette.line, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = palette.mut)
        }
        if (trailing != null) Text(trailing, color = palette.accent)
    }
}

@Composable
private fun CircleIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val palette = pressQuotePalette()
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.paper)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = palette.ink)
    }
}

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
    viewModel: JobChoicesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    JobChoicesScreen(
        state = state,
        onCustomJob = { viewModel.request("custom", onCustomJob) },
        onTemplates = { viewModel.request("templates", onTemplates) },
        onRecipes = { viewModel.request("recipes", onRecipes) },
        onResume = onResume,
        onLanguage = onLanguage,
        onTour = onTour,
        onCurrency = onCurrency,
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
fun JobChoicesScreen(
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
) {
    val palette = pressQuotePalette()
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pageEnter()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PressQuoteBrandMark(size = 35.dp)
            Spacer(Modifier.size(8.dp))
            Text(
                "PRESSQUOTE",
                modifier = Modifier.weight(1f),
                fontFamily = BarlowCondensed,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
            )
            CircleIcon(Icons.Outlined.Language, "Language", onLanguage)
            Spacer(Modifier.size(8.dp))
            CircleIcon(Icons.Outlined.HelpOutline, "Help", onTour)
        }
        Text("Price a new job", style = MaterialTheme.typography.headlineMedium)
        Text("Choose how you want to start.", color = palette.mut)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFDDFF54), Color(0xFFCBEF34))))
                .clickable(onClick = onCustomJob)
                .padding(16.dp)
                .heightIn(min = 112.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("CUSTOM JOB", style = MaterialTheme.typography.labelLarge, color = Color(0xFF323932))
                Text("Start from scratch", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF111413))
                Text("Use your own rates →", color = Color(0xFF111413))
            }
            Image(
                painter = painterResource(R.drawable.artwork_0),
                contentDescription = "Custom job",
                modifier = Modifier.size(88.dp),
                contentScale = ContentScale.Fit,
            )
        }
        ChoiceCard("Browse templates", "Review sample costs before use", onTemplates)
        ChoiceCard("My recipes", "${state.recipeCount} saved · Edit a copy", onRecipes)
        val resume = state.resumeLabel
        if (resume != null) {
            ChoiceCard("Resume job", resume, onResume)
        }
        Text("SHOP PREFERENCES", style = MaterialTheme.typography.labelLarge, color = palette.mut)
        ChoiceCard("Currency & units", "Change before entering costs", onCurrency, trailing = "${state.currencyCode} · ${state.unitLabel} >")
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

package com.printcostpro.feature.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.MaterialPreset
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.designsystem.component.EmptyState
import com.printcostpro.core.designsystem.component.NumericField
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.database.repo.PresetRepository
import com.printcostpro.core.database.repo.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class RecipesUiState(
    val recipes: List<CostRecipe> = emptyList(),
    val presets: List<MaterialPreset> = emptyList(),
    val presetName: String = "",
    val presetCost: String = "",
    val presetMode: PrintMode = PrintMode.DTF_DTG,
)

@HiltViewModel
class RecipesViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val presetRepository: PresetRepository,
) : ViewModel() {
    private val draft = MutableStateFlow(RecipesUiState())
    private val _uiState = MutableStateFlow(RecipesUiState())
    val uiState: StateFlow<RecipesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(recipeRepository.observeRecipes(), presetRepository.observePresets(), draft) { recipes, presets, draftState ->
                draftState.copy(recipes = recipes, presets = presets)
            }.collect { _uiState.value = it }
        }
    }

    fun updateDraft(transform: (RecipesUiState) -> RecipesUiState) {
        draft.value = transform(draft.value)
    }

    fun deleteRecipe(id: Long) {
        viewModelScope.launch { recipeRepository.delete(id) }
    }

    fun duplicateRecipe(recipe: CostRecipe) {
        viewModelScope.launch {
            recipeRepository.save(
                recipe.copy(
                    id = 0L,
                    name = "${recipe.name} copy",
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun savePreset() {
        val state = draft.value
        val cost = state.presetCost.toDoubleOrNull() ?: return
        if (state.presetName.isBlank()) return
        viewModelScope.launch {
            presetRepository.save(
                MaterialPreset(
                    name = state.presetName.trim(),
                    mode = state.presetMode,
                    category = "Custom",
                    unitCost = cost,
                    unitLabel = "each",
                ),
            )
            draft.value = draft.value.copy(presetName = "", presetCost = "")
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { presetRepository.delete(id) }
    }
}

@Composable
fun RecipesRoute(
    onApplyRecipe: (Long) -> Unit,
    viewModel: RecipesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RecipesScreen(
        state = state,
        onApplyRecipe = onApplyRecipe,
        onDuplicate = viewModel::duplicateRecipe,
        onDeleteRecipe = viewModel::deleteRecipe,
        onDraft = viewModel::updateDraft,
        onSavePreset = viewModel::savePreset,
        onDeletePreset = viewModel::deletePreset,
    )
}

@Composable
fun RecipesScreen(
    state: RecipesUiState,
    onApplyRecipe: (Long) -> Unit,
    onDuplicate: (CostRecipe) -> Unit,
    onDeleteRecipe: (Long) -> Unit,
    onDraft: ((RecipesUiState) -> RecipesUiState) -> Unit,
    onSavePreset: () -> Unit,
    onDeletePreset: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title", contentType = "header") {
            Text("Recipes & Presets", style = MaterialTheme.typography.headlineMedium)
        }
        item(key = "recipes_header", contentType = "header") {
            Text("Saved recipes", style = MaterialTheme.typography.titleLarge)
        }
        if (state.recipes.isEmpty()) {
            item(key = "recipes_empty", contentType = "empty") {
                EmptyState("No recipes yet", "Save a calculator recipe to reuse it on the next job.")
            }
        } else {
            items(state.recipes, key = { "recipe_${it.id}" }, contentType = { "recipe" }) { recipe ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                        Text(recipe.mode.name.replace('_', ' '))
                        OutlinedButton(onClick = { onApplyRecipe(recipe.id) }) { Text("Apply to calculator") }
                        OutlinedButton(onClick = { onDuplicate(recipe) }) { Text("Duplicate") }
                        OutlinedButton(onClick = { onDeleteRecipe(recipe.id) }) { Text("Delete") }
                    }
                }
            }
        }
        item(key = "preset_form", contentType = "form") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Material presets", style = MaterialTheme.typography.titleLarge)
                TextFieldLine("Preset name", state.presetName, { v -> onDraft { it.copy(presetName = v) } })
                NumericField("Unit cost", state.presetCost, { v -> onDraft { it.copy(presetCost = v) } })
                PrimaryAction("Save preset", onSavePreset)
            }
        }
        items(state.presets, key = { "preset_${it.id}" }, contentType = { "preset" }) { preset ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(preset.name, style = MaterialTheme.typography.titleMedium)
                    Text("${preset.mode.name.replace('_', ' ')} • ${preset.category} • ${preset.unitCost} / ${preset.unitLabel}")
                    OutlinedButton(onClick = { onDeletePreset(preset.id) }) { Text("Delete preset") }
                }
            }
        }
    }
}

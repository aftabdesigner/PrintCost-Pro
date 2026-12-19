package com.printcostpro.feature.recipes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.billing.EntitlementRepository
import com.printcostpro.core.common.model.CostRecipe
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.database.repo.RecipeRepository
import com.printcostpro.core.designsystem.R
import com.printcostpro.core.designsystem.component.EmptyState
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

data class StarterRecipe(
    val name: String,
    val mode: PrintMode,
    val artwork: Int,
)

@Immutable
data class RecipesUiState(
    val recipes: List<CostRecipe> = emptyList(),
    val query: String = "",
    val methodFilter: PrintMode? = null,
    val isPro: Boolean = false,
    val editing: CostRecipe? = null,
    val draftName: String = "",
    val draftMode: PrintMode = PrintMode.DTF_DTG,
    val draftMargin: String = "40",
    val actionsForId: Long? = null,
    val pendingDeleteId: Long? = null,
    val showMethodPicker: Boolean = false,
    val limitReached: Boolean = false,
)

@HiltViewModel
class RecipesViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val preferences: AppPreferences,
    entitlements: EntitlementRepository,
) : ViewModel() {
    private val draft = MutableStateFlow(RecipesUiState())
    private val _uiState = MutableStateFlow(RecipesUiState())
    val uiState: StateFlow<RecipesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(recipeRepository.observeRecipes(), entitlements.isPro, draft) { recipes, pro, draftState ->
                val filtered = recipes.filter { recipe ->
                    (draftState.methodFilter == null || recipe.mode == draftState.methodFilter) &&
                        (draftState.query.isBlank() || recipe.name.contains(draftState.query, true))
                }
                draftState.copy(
                    recipes = filtered,
                    isPro = pro,
                    limitReached = !pro && recipes.size >= 5,
                )
            }.collect { _uiState.value = it }
        }
    }

    fun updateDraft(transform: (RecipesUiState) -> RecipesUiState) {
        draft.value = transform(draft.value)
    }

    fun startNew() {
        if (uiState.value.limitReached) {
            draft.value = draft.value.copy(limitReached = true)
            return
        }
        draft.value = draft.value.copy(editing = CostRecipe(name = "", mode = PrintMode.DTF_DTG, payloadJson = "{}", updatedAtEpochMs = 0L), draftName = "", draftMode = PrintMode.DTF_DTG)
    }

    fun startEdit(recipe: CostRecipe) {
        draft.value = draft.value.copy(editing = recipe, draftName = recipe.name, draftMode = recipe.mode, actionsForId = null)
    }

    fun saveEditing() {
        val state = draft.value
        val name = state.draftName.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            val current = state.editing
            if (current != null && current.id == 0L && uiState.value.limitReached) return@launch
            val duplicate = recipeRepository.all().any { recipe ->
                recipe.mode == state.draftMode &&
                    recipe.id != (current?.id ?: 0L) &&
                    com.printcostpro.core.common.quote.NameUniqueness.isDuplicate(name, listOf(recipe.name))
            }
            if (duplicate) return@launch
            recipeRepository.save(
                CostRecipe(
                    id = current?.id ?: 0L,
                    name = name,
                    mode = state.draftMode,
                    payloadJson = current?.payloadJson ?: "{\"pricingPercent\":\"${state.draftMargin}\"}",
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
            draft.value = draft.value.copy(editing = null, draftName = "")
        }
    }

    fun deleteRecipe(id: Long) {
        viewModelScope.launch {
            recipeRepository.delete(id)
            draft.value = draft.value.copy(pendingDeleteId = null, actionsForId = null)
        }
    }

    fun applyStarter(mode: PrintMode, onApplied: () -> Unit) {
        viewModelScope.launch {
            preferences.setPreferredMode(mode.name)
            onApplied()
        }
    }

    fun duplicateRecipe(recipe: CostRecipe) {
        viewModelScope.launch {
            if (uiState.value.limitReached) return@launch
            recipeRepository.save(recipe.copy(id = 0L, name = "${recipe.name} copy", updatedAtEpochMs = System.currentTimeMillis()))
            draft.value = draft.value.copy(actionsForId = null)
        }
    }
}

private val starters = listOf(
    StarterRecipe("Classic DTF tee", PrintMode.DTF_DTG, R.drawable.artwork_0),
    StarterRecipe("Logo polo", PrintMode.EMBROIDERY, R.drawable.artwork_1),
    StarterRecipe("11 oz ceramic mug", PrintMode.SUBLIMATION, R.drawable.artwork_2),
    StarterRecipe("Two-color hoodie", PrintMode.SCREEN_PRINT, R.drawable.artwork_3),
    StarterRecipe("DTF transfer sheet", PrintMode.GANG_SHEET, R.drawable.artwork_4),
)

@Composable
fun RecipesRoute(
    onApplyRecipe: (Long) -> Unit,
    onApplyStarter: (String) -> Unit,
    onOpenPaywall: (String) -> Unit,
    viewModel: RecipesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RecipesScreen(
        state = state,
        onApplyRecipe = onApplyRecipe,
        onApplyStarter = { mode -> viewModel.applyStarter(mode) { onApplyStarter(mode.name) } },
        onDraft = viewModel::updateDraft,
        onNew = viewModel::startNew,
        onEdit = viewModel::startEdit,
        onSave = viewModel::saveEditing,
        onDelete = viewModel::deleteRecipe,
        onDuplicate = viewModel::duplicateRecipe,
        onOpenPaywall = onOpenPaywall,
    )
}

@Composable
fun RecipesScreen(
    state: RecipesUiState,
    onApplyRecipe: (Long) -> Unit,
    onApplyStarter: (PrintMode) -> Unit,
    onDraft: ((RecipesUiState) -> RecipesUiState) -> Unit,
    onNew: () -> Unit,
    onEdit: (CostRecipe) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
    onDuplicate: (CostRecipe) -> Unit,
    onOpenPaywall: (String) -> Unit,
) {
    val visibleStarters = starters.filter { starter ->
        (state.methodFilter == null || starter.mode == state.methodFilter) &&
            (state.query.isBlank() || starter.name.contains(state.query, true))
    }
    val palette = pressQuotePalette()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pageEnter()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title", contentType = "header") {
            Text("Recipes", style = MaterialTheme.typography.headlineMedium)
        }
        item(key = "search", contentType = "search") {
            TextFieldLine("Search recipes", state.query, { v -> onDraft { it.copy(query = v) } })
        }
        item(key = "filters", contentType = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all", contentType = "filter") {
                    FilterChip(selected = state.methodFilter == null, onClick = { onDraft { it.copy(methodFilter = null) } }, label = { Text("All methods") })
                }
                items(PrintMode.entries, key = { it.name }, contentType = { "filter" }) { mode ->
                    FilterChip(
                        selected = state.methodFilter == mode,
                        onClick = { onDraft { it.copy(methodFilter = mode) } },
                        label = { Text(mode.name.replace('_', ' ')) },
                    )
                }
            }
        }
        if (state.limitReached) {
            item(key = "limit", contentType = "limit") {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Free limit reached. Upgrade or delete an item.")
                        OutlinedButton(onClick = { onOpenPaywall("unlimited_recipes") }) { Text("Upgrade to Pro") }
                    }
                }
            }
        }
        item(key = "mine_header", contentType = "header") {
            Text("MY RECIPES", style = MaterialTheme.typography.labelLarge)
        }
        if (state.recipes.isEmpty()) {
            item(key = "mine_empty", contentType = "empty") {
                EmptyState("Save your usual costs as a recipe.", "Create a recipe to reuse it on the next job.")
                PrimaryAction("New recipe", onClick = {
                    if (state.limitReached) onOpenPaywall("unlimited_recipes") else onNew()
                })
            }
        } else {
            items(state.recipes, key = { "recipe_${it.id}" }, contentType = { "recipe" }) { recipe ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                        Text("${recipe.mode.name.replace('_', ' ')}  ·  40% margin")
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { onApplyRecipe(recipe.id) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Use recipe") }
                        OutlinedButton(
                            onClick = { onDraft { it.copy(actionsForId = recipe.id) } },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Recipe actions") }
                    }
                }
            }
        }
        item(key = "starter_header", contentType = "header") {
            Text("STARTER COLLECTION", style = MaterialTheme.typography.labelLarge)
        }
        if (visibleStarters.isEmpty()) {
            item(key = "no_match", contentType = "empty") {
                Text("No matching recipes")
                OutlinedButton(onClick = { onDraft { it.copy(query = "", methodFilter = null) } }) { Text("Clear filters") }
            }
        } else {
            items(visibleStarters, key = { it.name }, contentType = { "starter" }) { starter ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(painterResource(starter.artwork), contentDescription = starter.name, modifier = Modifier.size(72.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(starter.name, style = MaterialTheme.typography.titleMedium)
                            Text("${starter.mode.name.replace('_', ' ')}  ·  40% margin")
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { onApplyStarter(starter.mode) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Use recipe") }
                        }
                    }
                }
            }
        }
        val editing = state.editing
        if (editing != null) {
            item(key = "editor", contentType = "editor") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editing.id == 0L) "New recipe" else "Edit recipe", style = MaterialTheme.typography.titleLarge)
                    TextFieldLine("Recipe name", state.draftName, { v -> onDraft { it.copy(draftName = v) } })
                    OutlinedButton(onClick = { onDraft { it.copy(showMethodPicker = true) } }) {
                        Text("Print method  ·  ${state.draftMode.name.replace('_', ' ')}")
                    }
                    if (state.showMethodPicker) {
                        PrintMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.draftMode == mode,
                                onClick = { onDraft { it.copy(draftMode = mode, showMethodPicker = false) } },
                                label = { Text(mode.name.replace('_', ' ')) },
                            )
                        }
                    }
                    NumericField("Target margin", state.draftMargin, { v -> onDraft { it.copy(draftMargin = v) } }, suffix = "%")
                    PrimaryAction("Save recipe", onSave)
                    OutlinedButton(onClick = { onDraft { it.copy(editing = null) } }) { Text("Cancel") }
                }
            }
        }
        val actionsId = state.actionsForId
        if (actionsId != null) {
            val recipe = state.recipes.firstOrNull { it.id == actionsId }
            if (recipe != null) {
                item(key = "actions", contentType = "sheet") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recipe actions", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = { onApplyRecipe(recipe.id) }) { Text("Load") }
                        OutlinedButton(onClick = { onEdit(recipe) }) { Text("Edit recipe") }
                        OutlinedButton(onClick = {
                            if (state.limitReached) onOpenPaywall("unlimited_recipes") else onDuplicate(recipe)
                        }) { Text("Duplicate") }
                        OutlinedButton(onClick = { onDraft { it.copy(pendingDeleteId = recipe.id, actionsForId = null) } }) { Text("Delete") }
                    }
                }
            }
        }
        val deleteId = state.pendingDeleteId
        if (deleteId != null) {
            item(key = "delete", contentType = "dialog") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Delete recipe?")
                    Text("This cannot be undone.")
                    OutlinedButton(onClick = { onDelete(deleteId) }) { Text("Delete") }
                    OutlinedButton(onClick = { onDraft { it.copy(pendingDeleteId = null) } }) { Text("Cancel") }
                }
            }
        }
    }
}

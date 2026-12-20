package com.printcostpro.feature.recipes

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.printcostpro.core.common.locale.LocaleCatalog
import com.printcostpro.core.designsystem.component.PressQuoteChip
import com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage
import com.printcostpro.core.designsystem.theme.ProductGradients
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
    val lang = LocalPressQuoteLanguage.current
    val visibleStarters = starters.filter { starter ->
        (state.methodFilter == null || starter.mode == state.methodFilter) &&
            (state.query.isBlank() || starter.name.contains(state.query, true))
    }
    val visibleMine = state.recipes.filter { recipe ->
        (state.methodFilter == null || recipe.mode == state.methodFilter) &&
            (state.query.isBlank() || recipe.name.contains(state.query, true))
    }
    val palette = pressQuotePalette()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pageEnter()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title", contentType = "header") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(LocaleCatalog.t(lang, "Recipes"), style = MaterialTheme.typography.headlineMedium, color = palette.ink)
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(palette.paper)
                        .border(1.dp, palette.line, CircleShape)
                        .clickable {
                            if (state.limitReached) onOpenPaywall("unlimited_recipes") else onNew()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = palette.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item(key = "search", contentType = "search") {
            TextFieldLine(LocaleCatalog.t(lang, "Search recipes"), state.query, { v -> onDraft { it.copy(query = v) } })
        }
        item(key = "filters", contentType = "filters") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(palette.paper)
                    .border(1.dp, palette.line, RoundedCornerShape(15.dp))
                    .clickable { onDraft { it.copy(showMethodPicker = !state.showMethodPicker) } }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("▤", color = palette.accent, modifier = Modifier.padding(end = 10.dp))
                Text(
                    if (state.methodFilter == null) LocaleCatalog.t(lang, "All methods") else modeLabel(state.methodFilter),
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (state.isPro) "PRO" else "${state.recipes.size} / 5 ${LocaleCatalog.t(lang, "free")}",
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
                Text(if (rtl) "‹" else "›", color = palette.mut, modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (state.showMethodPicker) {
            item(key = "method_picker", contentType = "filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PressQuoteChip(LocaleCatalog.t(lang, "All methods"), state.methodFilter == null, { onDraft { it.copy(methodFilter = null, showMethodPicker = false) } })
                }
                PrintMode.entries.forEach { mode ->
                    PressQuoteChip(modeLabel(mode), state.methodFilter == mode, { onDraft { it.copy(methodFilter = mode, showMethodPicker = false) } }, Modifier.padding(top = 8.dp))
                }
            }
        }
        if (state.limitReached) {
            item(key = "limit", contentType = "limit") {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.warn).clickable { onOpenPaywall("unlimited_recipes") }.padding(14.dp),
                ) {
                    Text("Free limit reached. Upgrade or delete an item.", color = palette.amber)
                }
            }
        }
        item(key = "mine_header", contentType = "header") {
            Text(LocaleCatalog.t(lang, "MY RECIPES"), color = palette.mut, style = MaterialTheme.typography.labelLarge, letterSpacing = 0.6.sp)
        }
        if (visibleMine.isEmpty()) {
            item(key = "mine_empty", contentType = "empty") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(17.dp))
                        .background(palette.tone)
                        .clickable { if (state.limitReached) onOpenPaywall("unlimited_recipes") else onNew() }
                        .padding(horizontal = 16.dp, vertical = 20.dp)
                        .heightIn(min = 63.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(LocaleCatalog.t(lang, "Save your usual costs as a recipe."), color = palette.accent, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text("+", color = palette.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            items(visibleMine, key = { "recipe_${it.id}" }, contentType = { "recipe" }) { recipe ->
                RecipeStudioCard(
                    name = recipe.name,
                    mode = recipe.mode,
                    artwork = artworkFor(recipe.mode),
                    starter = false,
                    onUse = { onApplyRecipe(recipe.id) },
                    onMore = { onDraft { it.copy(actionsForId = recipe.id) } },
                )
            }
        }
        item(key = "starter_header", contentType = "header") {
            Text(LocaleCatalog.t(lang, "STARTER COLLECTION"), color = palette.mut, style = MaterialTheme.typography.labelLarge, letterSpacing = 0.6.sp)
        }
        if (visibleStarters.isEmpty()) {
            item(key = "no_match", contentType = "empty") {
                Text(LocaleCatalog.t(lang, "No matching recipes"), color = palette.mut)
                PressQuoteChip(LocaleCatalog.t(lang, "Clear filters"), false, { onDraft { it.copy(query = "", methodFilter = null) } })
            }
        } else {
            items(visibleStarters, key = { it.name }, contentType = { "starter" }) { starter ->
                RecipeStudioCard(
                    name = starter.name,
                    mode = starter.mode,
                    artwork = starter.artwork,
                    starter = true,
                    onUse = { onApplyStarter(starter.mode) },
                    onMore = {},
                )
            }
        }
        val editing = state.editing
        if (editing != null) {
            item(key = "editor", contentType = "editor") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(palette.paper).border(1.dp, palette.line, RoundedCornerShape(17.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(if (editing.id == 0L) LocaleCatalog.t(lang, "New recipe") else "Edit recipe", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                    TextFieldLine("Recipe name", state.draftName, { v -> onDraft { it.copy(draftName = v) } })
                    PressQuoteChip("Print method  ·  ${modeLabel(state.draftMode)}", true, { onDraft { it.copy(showMethodPicker = true) } })
                    if (state.showMethodPicker) {
                        PrintMode.entries.forEach { mode ->
                            PressQuoteChip(modeLabel(mode), state.draftMode == mode, { onDraft { it.copy(draftMode = mode, showMethodPicker = false) } })
                        }
                    }
                    NumericField("Target margin", state.draftMargin, { v -> onDraft { it.copy(draftMargin = v) } }, suffix = "%")
                    PrimaryAction(LocaleCatalog.t(lang, "Save recipe"), onSave)
                    PressQuoteChip("Cancel", false, { onDraft { it.copy(editing = null) } })
                }
            }
        }
        val actionsId = state.actionsForId
        if (actionsId != null) {
            val recipe = state.recipes.firstOrNull { it.id == actionsId }
            if (recipe != null) {
                item(key = "actions", contentType = "sheet") {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(palette.paper).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Recipe actions", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                        PressQuoteChip("Load", false, { onApplyRecipe(recipe.id) })
                        PressQuoteChip("Edit recipe", false, { onEdit(recipe) })
                        PressQuoteChip("Duplicate", false, {
                            if (state.limitReached) onOpenPaywall("unlimited_recipes") else onDuplicate(recipe)
                        })
                        PressQuoteChip("Delete", false, { onDraft { it.copy(pendingDeleteId = recipe.id, actionsForId = null) } })
                    }
                }
            }
        }
        val deleteId = state.pendingDeleteId
        if (deleteId != null) {
            item(key = "delete", contentType = "dialog") {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.paper).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Delete recipe?", color = palette.ink, style = MaterialTheme.typography.titleLarge)
                    Text("This cannot be undone.", color = palette.mut)
                    PressQuoteChip("Delete", true, { onDelete(deleteId) })
                    PressQuoteChip("Cancel", false, { onDraft { it.copy(pendingDeleteId = null) } })
                }
            }
        }
    }
}

@Composable
private fun RecipeStudioCard(
    name: String,
    mode: PrintMode,
    artwork: Int,
    starter: Boolean,
    onUse: () -> Unit,
    onMore: () -> Unit,
) {
    val palette = pressQuotePalette()
    val lang = LocalPressQuoteLanguage.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = ProductGradients[mode.ordinal.coerceIn(0, ProductGradients.lastIndex)]
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(17.dp))
            .background(palette.paper)
            .border(1.dp, palette.line, RoundedCornerShape(17.dp))
            .clickable(onClick = onUse)
            .padding(10.dp)
            .heightIn(min = 114.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(90.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(artwork), contentDescription = name, modifier = Modifier.size(82.dp), contentScale = ContentScale.Fit)
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = palette.ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${modeLabel(mode)}  ·  40% margin", color = palette.mut, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(LocaleCatalog.t(lang, "Use recipe"), color = palette.accent, fontWeight = FontWeight.Bold)
                Spacer(Modifier.size(8.dp))
                Text(if (rtl) "←" else "→", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        }
        if (!starter) {
            Text("···", color = palette.mut, modifier = Modifier.clickable(onClick = onMore).padding(12.dp), fontSize = 20.sp)
        }
    }
}

private fun modeLabel(mode: PrintMode?): String = when (mode) {
    PrintMode.DTF_DTG -> "DTF / DTG"
    PrintMode.EMBROIDERY -> "Embroidery"
    PrintMode.SUBLIMATION -> "Sublimation"
    PrintMode.SCREEN_PRINT -> "Screen Print"
    PrintMode.GANG_SHEET -> "Gang sheet"
    null -> "All methods"
}

private fun artworkFor(mode: PrintMode): Int = when (mode) {
    PrintMode.DTF_DTG -> R.drawable.artwork_0
    PrintMode.EMBROIDERY -> R.drawable.artwork_1
    PrintMode.SUBLIMATION -> R.drawable.artwork_2
    PrintMode.SCREEN_PRINT -> R.drawable.artwork_3
    PrintMode.GANG_SHEET -> R.drawable.artwork_4
}

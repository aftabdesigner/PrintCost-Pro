package com.printcostpro.app.splash

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.common.locale.LocaleCatalog
import com.printcostpro.core.common.model.PrintMode
import com.printcostpro.core.common.model.UnitSystem
import com.printcostpro.core.designsystem.component.TextFieldLine
import com.printcostpro.core.database.prefs.AppPreferences
import com.printcostpro.core.designsystem.R
import com.printcostpro.core.designsystem.component.PressQuoteBrandMark
import com.printcostpro.core.designsystem.component.PrimaryAction
import com.printcostpro.core.designsystem.motion.levitateArtwork
import com.printcostpro.core.designsystem.motion.motionDuration
import com.printcostpro.core.designsystem.motion.pageEnter
import com.printcostpro.core.designsystem.motion.pressQuoteNavigationBarsPadding
import com.printcostpro.core.designsystem.motion.pressQuoteStatusBarsPadding
import com.printcostpro.core.designsystem.motion.rememberReducedMotion
import com.printcostpro.core.designsystem.motion.splashReveal
import com.printcostpro.core.designsystem.theme.AcidLime
import com.printcostpro.core.designsystem.theme.BarlowCondensed
import com.printcostpro.core.designsystem.theme.MidnightBrush
import com.printcostpro.core.designsystem.theme.ProductGradients
import com.printcostpro.core.designsystem.theme.SplashCobalt
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

enum class FirstRunStep { SPLASH, LANGUAGE, INTRO, SETUP, DONE }

@Immutable
data class SplashUiState(
    val step: FirstRunStep = FirstRunStep.SPLASH,
    val introIndex: Int = 0,
    val method: PrintMode = PrintMode.DTF_DTG,
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val unitSystem: UnitSystem = UnitSystem.INCHES,
    val language: String = "en",
    val languageQuery: String = "",
    val showRegion: Boolean = false,
    val ready: Boolean = false,
)

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val analytics: FirebaseLogUtils,
    private val preferences: AppPreferences,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        analytics.logEvent(AnalyticsEvents.SPLASH_VIEW)
        viewModelScope.launch {
            val returning = withTimeoutOrNull(4_000L) { preferences.firstRunComplete.first() } ?: false
            delay(1100)
            analytics.logEvent(AnalyticsEvents.SPLASH_DONE)
            if (returning) {
                _uiState.value = SplashUiState(step = FirstRunStep.DONE, ready = true)
            } else {
                _uiState.value = _uiState.value.copy(step = FirstRunStep.LANGUAGE)
            }
        }
        viewModelScope.launch {
            delay(4_000L)
            if (_uiState.value.step == FirstRunStep.SPLASH) {
                analytics.logEvent(AnalyticsEvents.SPLASH_DONE)
                val returning = preferences.firstRunComplete.first()
                _uiState.value = if (returning) {
                    SplashUiState(step = FirstRunStep.DONE, ready = true)
                } else {
                    _uiState.value.copy(step = FirstRunStep.LANGUAGE)
                }
            }
        }
    }

    fun skip() = finish()

    fun setLanguage(code: String) {
        _uiState.value = _uiState.value.copy(language = code)
        viewModelScope.launch { preferences.setLanguage(code) }
    }

    fun setLanguageQuery(query: String) {
        _uiState.value = _uiState.value.copy(languageQuery = query)
    }

    fun continueFromLanguage() {
        _uiState.value = _uiState.value.copy(step = FirstRunStep.INTRO, languageQuery = "")
    }

    fun toggleRegion(show: Boolean) {
        _uiState.value = _uiState.value.copy(showRegion = show)
    }

    fun setCurrency(code: String, symbol: String) {
        _uiState.value = _uiState.value.copy(currencyCode = code, currencySymbol = symbol)
    }

    fun nextIntro() {
        val next = _uiState.value.introIndex + 1
        if (next >= 3) {
            _uiState.value = _uiState.value.copy(step = FirstRunStep.SETUP)
        } else {
            _uiState.value = _uiState.value.copy(introIndex = next)
        }
    }

    fun setMethod(mode: PrintMode) {
        _uiState.value = _uiState.value.copy(method = mode)
    }

    fun setUnits(system: UnitSystem) {
        _uiState.value = _uiState.value.copy(unitSystem = system)
    }

    fun finish() {
        viewModelScope.launch {
            preferences.setPreferredMode(_uiState.value.method.name)
            preferences.setUnitSystem(_uiState.value.unitSystem)
            preferences.setCurrency(_uiState.value.currencyCode, _uiState.value.currencySymbol)
            preferences.setLanguage(_uiState.value.language)
            preferences.setFirstRunComplete(true)
            _uiState.value = _uiState.value.copy(step = FirstRunStep.DONE, ready = true)
        }
    }
}

@Composable
fun SplashRoute(
    onFinished: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reduced = rememberReducedMotion()
    LaunchedEffect(state.ready) {
        if (state.ready) onFinished()
    }
    Crossfade(
        targetState = state.step,
        animationSpec = tween(motionDuration(reduced, 320)),
        label = "firstRun",
    ) { step ->
        when (step) {
            FirstRunStep.SPLASH, FirstRunStep.DONE -> SplashScreen()
            FirstRunStep.LANGUAGE -> LanguageScreen(
                state = state,
                onQuery = viewModel::setLanguageQuery,
                onSelect = viewModel::setLanguage,
                onContinue = viewModel::continueFromLanguage,
                onSkip = viewModel::skip,
            )
            FirstRunStep.INTRO -> OnboardingScreen(
                index = state.introIndex,
                onSkip = viewModel::skip,
                onContinue = viewModel::nextIntro,
            )
            FirstRunStep.SETUP -> ShopSetupScreen(
                state = state,
                onSkip = viewModel::skip,
                onMethod = viewModel::setMethod,
                onUnits = viewModel::setUnits,
                onCurrency = viewModel::setCurrency,
                onToggleRegion = viewModel::toggleRegion,
                onStart = viewModel::finish,
            )
        }
    }
}

@Composable
fun SplashScreen() {
    val reduced = rememberReducedMotion()
    val reveal = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            reveal.snapTo(1f)
        } else {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashCobalt),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFF1236DE)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .splashReveal(reveal.value),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PressQuoteBrandMark(size = 120.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "PRESSQUOTE",
                color = Color.White,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 58.sp,
                maxLines = 1,
            )
            Text(
                "Cost it. Quote it. Print it.",
                color = Color.White,
                fontSize = 18.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LanguageScreen(
    state: SplashUiState,
    onQuery: (String) -> Unit,
    onSelect: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val palette = pressQuotePalette()
    val items = LocaleCatalog.search(state.languageQuery)
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .pageEnter()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("PressQuote", style = MaterialTheme.typography.titleMedium, color = palette.ink)
            TextButton(onClick = onSkip) { Text(LocaleCatalog.t(state.language, "Skip"), color = palette.accent) }
        }
        Spacer(Modifier.height(12.dp))
        Text(LocaleCatalog.t(state.language, "Choose your language"), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text("21 languages · Partial translations", color = palette.mut)
        Spacer(Modifier.height(16.dp))
        TextFieldLine("Search languages", state.languageQuery, onQuery)
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text("No languages found. Try a different name.", color = palette.mut, modifier = Modifier.padding(top = 8.dp))
        }
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items.size, key = { items[it].code }) { index ->
                val locale = items[index]
                val selected = state.language == locale.code
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) palette.tone else palette.paper)
                        .padding(12.dp)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(locale.flag, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(locale.nativeName, style = MaterialTheme.typography.titleMedium)
                        Text(locale.englishName, color = palette.mut)
                    }
                    TextButton(onClick = { onSelect(locale.code) }) {
                        Text(if (selected) "Selected" else "Choose")
                    }
                }
            }
        }
        PrimaryAction(LocaleCatalog.t(state.language, "Continue"), onContinue)
    }
}

@Composable
private fun OnboardingScreen(
    index: Int,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
) {
    val palette = pressQuotePalette()
    val titles = listOf("Price with confidence", "Fit more on every sheet", "Send a polished quote")
    val bodies = listOf(
        "Include materials, labor and waste. See your profit before you give a price.",
        "Compare two layouts and see how many sheets your order actually needs.",
        "Share a client-ready PDF with your artwork. Your costs and profit stay private.",
    )
    val art = listOf(R.drawable.artwork_0, R.drawable.artwork_4, R.drawable.artwork_2)
    val badge = listOf("$11.67" to "per piece", "33" to "designs per sheet", "$583.50" to "order total")
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onSkip) { Text("Skip", color = palette.accent) }
        }
        AnimatedContent(
            targetState = index,
            transitionSpec = {
                (fadeIn(tween(280)) + slideInHorizontally { it / 8 }) togetherWith
                    (fadeOut(tween(180)) + slideOutHorizontally { -it / 10 })
            },
            label = "onboarding",
        ) { page ->
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(248.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(ProductGradients[page.coerceIn(0, 2)])),
                ) {
                    Image(
                        painter = painterResource(art[page]),
                        contentDescription = titles[page],
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 12.dp)
                            .size(188.dp)
                            .levitateArtwork(),
                        contentScale = ContentScale.Fit,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(13.dp))
                            .background(MidnightBrush)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(badge[page].first, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        Text(badge[page].second, color = AcidLime, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("0${page + 1} / 03", color = palette.mut, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Text(titles[page], style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Start)
                Spacer(Modifier.height(8.dp))
                Text(bodies[page], color = palette.mut, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Spacer(Modifier.height(16.dp))
        Spacer(Modifier.weight(1f))
        PrimaryAction(if (index == 2) "Set up my shop" else "Continue", onContinue)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ShopSetupScreen(
    state: SplashUiState,
    onSkip: () -> Unit,
    onMethod: (PrintMode) -> Unit,
    onUnits: (UnitSystem) -> Unit,
    onCurrency: (String, String) -> Unit,
    onToggleRegion: (Boolean) -> Unit,
    onStart: () -> Unit,
) {
    val palette = pressQuotePalette()
    val methods = listOf(
        PrintMode.DTF_DTG to "DTF / DTG",
        PrintMode.EMBROIDERY to "Embroidery",
        PrintMode.SUBLIMATION to "Sublimation",
        PrintMode.SCREEN_PRINT to "Screen Print",
        PrintMode.GANG_SHEET to "Gang Sheet",
    )
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .imePadding()
            .pageEnter()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onSkip) { Text("Skip", color = palette.accent) }
        }
        Text("Set up your shop", style = MaterialTheme.typography.headlineMedium)
        Text("Choose the defaults for your next quote.", color = palette.mut)
        Spacer(Modifier.height(4.dp))
        Text("MAIN PRINT METHOD", style = MaterialTheme.typography.labelLarge, color = palette.mut)
        methods.forEachIndexed { index, (mode, label) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (state.method == mode) palette.tone else palette.paper)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(
                        listOf(
                            R.drawable.artwork_0,
                            R.drawable.artwork_1,
                            R.drawable.artwork_2,
                            R.drawable.artwork_3,
                            R.drawable.artwork_4,
                        )[index],
                    ),
                    contentDescription = label,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                FilterChip(selected = state.method == mode, onClick = { onMethod(mode) }, label = { Text(if (state.method == mode) "Selected" else "Choose") })
            }
        }
        Text("Currency & units", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { onToggleRegion(true) }) {
            Text("Set local pricing and dimensions  ·  ${state.currencyCode} · ${if (state.unitSystem == UnitSystem.INCHES) "in" else "cm"}")
        }
        if (state.showRegion) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.unitSystem == UnitSystem.INCHES, onClick = { onUnits(UnitSystem.INCHES) }, label = { Text("Inches (in)") })
                FilterChip(selected = state.unitSystem == UnitSystem.CENTIMETERS, onClick = { onUnits(UnitSystem.CENTIMETERS) }, label = { Text("Centimeters (cm)") })
            }
            TextFieldLine("Currency code", state.currencyCode, { onCurrency(it.uppercase(), state.currencySymbol) })
            TextFieldLine("Symbol", state.currencySymbol, { onCurrency(state.currencyCode, it) })
            Text("Prices are relabeled. Dimensions are converted.", color = palette.mut)
            TextButton(onClick = { onToggleRegion(false) }) { Text("Apply settings") }
        }
        Spacer(Modifier.height(4.dp))
        Text("No account needed. Works offline.", color = palette.mut)
        Spacer(Modifier.height(4.dp))
        PrimaryAction("Start calculating →", onStart)
        Spacer(Modifier.height(8.dp))
    }
}

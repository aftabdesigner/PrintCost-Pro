package com.printcostpro.app.splash

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.common.firstrun.FirstRunDestination
import com.printcostpro.core.common.firstrun.FirstRunFlow
import com.printcostpro.core.common.firstrun.FirstRunSnapshot
import com.printcostpro.core.common.locale.LocaleCatalog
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
import javax.inject.Inject

enum class FirstRunStep { SPLASH, LANGUAGE, INTRO, DONE }

@Immutable
data class SplashUiState(
    val step: FirstRunStep = FirstRunStep.SPLASH,
    val introIndex: Int = 0,
    val language: String = "en",
    val languageQuery: String = "",
    val ready: Boolean = false,
    val firstLaunch: Boolean = true,
    val trialQty: Int = 50,
    val sheetRotated: Boolean = true,
    val replay: Boolean = false,
)

private var splashConsumed = false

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
            val savedLanguage = preferences.language.first()
            val returning = preferences.firstRunComplete.first()
            _uiState.value = _uiState.value.copy(language = savedLanguage, firstLaunch = !returning)
            val warmReturn = splashConsumed
            delay(
                com.printcostpro.core.common.firstrun.SplashTiming.durationMs(
                    firstLaunch = !returning,
                    replay = false,
                    reducedMotion = false,
                    warmResume = warmReturn,
                ),
            )
            splashConsumed = true
            analytics.logEvent(AnalyticsEvents.SPLASH_DONE)
            applySnapshot(FirstRunFlow.afterSplash(returning), savedLanguage)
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

    fun setTrialQty(quantity: Int) {
        _uiState.value = _uiState.value.copy(trialQty = quantity)
    }

    fun setSheetRotated(rotated: Boolean) {
        _uiState.value = _uiState.value.copy(sheetRotated = rotated)
    }

    fun continueFromLanguage() {
        viewModelScope.launch { preferences.setLanguage(_uiState.value.language) }
        applySnapshot(
            FirstRunFlow.continueFromLanguage(currentSnapshot()),
            _uiState.value.language,
            languageQuery = "",
        )
    }

    fun nextIntro() {
        val next = FirstRunFlow.continueOnboarding(currentSnapshot())
        if (next.firstRunComplete) {
            finish()
        } else {
            applySnapshot(next, _uiState.value.language)
        }
    }

    fun backIntro() {
        applySnapshot(FirstRunFlow.backOnboarding(currentSnapshot()), _uiState.value.language)
    }

    fun finish() {
        viewModelScope.launch {
            preferences.setLanguage(_uiState.value.language)
            preferences.setFirstRunComplete(true)
            applySnapshot(FirstRunFlow.complete(), _uiState.value.language)
        }
    }

    private fun currentSnapshot(): FirstRunSnapshot = FirstRunSnapshot(
        destination = when (_uiState.value.step) {
            FirstRunStep.SPLASH -> FirstRunDestination.SPLASH
            FirstRunStep.LANGUAGE -> FirstRunDestination.LANGUAGE
            FirstRunStep.INTRO -> FirstRunDestination.ONBOARDING
            FirstRunStep.DONE -> FirstRunDestination.JOB_CHOICES
        },
        onboardingIndex = _uiState.value.introIndex,
        firstRunComplete = _uiState.value.ready,
    )

    private fun applySnapshot(
        snapshot: FirstRunSnapshot,
        language: String,
        languageQuery: String = _uiState.value.languageQuery,
    ) {
        _uiState.value = _uiState.value.copy(
            step = when (snapshot.destination) {
                FirstRunDestination.SPLASH -> FirstRunStep.SPLASH
                FirstRunDestination.LANGUAGE -> FirstRunStep.LANGUAGE
                FirstRunDestination.ONBOARDING -> FirstRunStep.INTRO
                FirstRunDestination.JOB_CHOICES -> FirstRunStep.DONE
            },
            introIndex = snapshot.onboardingIndex,
            language = language,
            languageQuery = languageQuery,
            ready = snapshot.destination == FirstRunDestination.JOB_CHOICES,
        )
    }
}

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val preferences: AppPreferences,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SplashUiState(step = FirstRunStep.LANGUAGE))
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.language.collect { code ->
                _uiState.value = _uiState.value.copy(language = code)
            }
        }
    }

    fun setLanguage(code: String) {
        _uiState.value = _uiState.value.copy(language = code)
        viewModelScope.launch { preferences.setLanguage(code) }
    }

    fun setLanguageQuery(query: String) {
        _uiState.value = _uiState.value.copy(languageQuery = query)
    }
}

@HiltViewModel
class TourViewModel @Inject constructor(
    preferences: AppPreferences,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SplashUiState(step = FirstRunStep.INTRO))
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.language.collect { code ->
                _uiState.value = _uiState.value.copy(language = code)
            }
        }
    }

    fun setTrialQty(quantity: Int) {
        _uiState.value = _uiState.value.copy(trialQty = quantity)
    }

    fun setSheetRotated(rotated: Boolean) {
        _uiState.value = _uiState.value.copy(sheetRotated = rotated)
    }

    fun nextIntro() {
        val next = (_uiState.value.introIndex + 1).coerceAtMost(FirstRunFlow.ONBOARDING_PAGE_COUNT - 1)
        _uiState.value = _uiState.value.copy(introIndex = next)
    }

    fun backIntro(): Boolean {
        val index = _uiState.value.introIndex
        return if (index > 0) {
            _uiState.value = _uiState.value.copy(introIndex = index - 1)
            true
        } else {
            false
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
            FirstRunStep.SPLASH, FirstRunStep.DONE -> StudioSplashScreen()
            FirstRunStep.LANGUAGE -> StudioLanguageScreen(
                state = state,
                firstRun = true,
                onQuery = viewModel::setLanguageQuery,
                onSelect = viewModel::setLanguage,
                onContinue = viewModel::continueFromLanguage,
            )
            FirstRunStep.INTRO -> StudioOnboardingScreen(
                index = state.introIndex,
                language = state.language,
                trialQty = state.trialQty,
                sheetRotated = state.sheetRotated,
                onSkip = viewModel::skip,
                onContinue = viewModel::nextIntro,
                onBack = viewModel::backIntro,
                onTrialQty = viewModel::setTrialQty,
                onSheetRotated = viewModel::setSheetRotated,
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
    firstRun: Boolean = false,
) {
    val palette = pressQuotePalette()
    val items = LocaleCatalog.search(state.languageQuery)
    val continueLabel = if (firstRun) {
        LocaleCatalog.t(state.language, "Continue")
    } else {
        LocaleCatalog.t(state.language, "Back to jobs")
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .imePadding()
            .pageEnter()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        PressQuoteHeader()
        Spacer(Modifier.height(18.dp))
        Text(
            LocaleCatalog.t(state.language, "Choose your language"),
            style = MaterialTheme.typography.headlineMedium,
            color = palette.ink,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            LocaleCatalog.t(state.language, "Some screens are available in English only."),
            color = palette.mut,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        LanguageSearchField(
            query = state.languageQuery,
            placeholder = LocaleCatalog.t(state.language, "Search languages"),
            onQuery = onQuery,
        )
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text(
                "No languages found. Try a different name.",
                color = palette.mut,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.code }) { locale ->
                val selected = state.language == locale.code
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) palette.tone else palette.paper)
                        .border(1.dp, if (selected) palette.accent else palette.line, RoundedCornerShape(13.dp))
                        .clickable { onSelect(locale.code) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(locale.flag, fontSize = 28.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(locale.nativeName, style = MaterialTheme.typography.titleMedium, color = palette.ink)
                        Text(locale.englishName, color = palette.mut, style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = locale.englishName,
                        tint = palette.mut,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryAction(
            label = continueLabel,
            onClick = onContinue,
            leadingIcon = if (firstRun) null else Icons.AutoMirrored.Filled.ArrowBack,
            trailingIcon = if (firstRun) Icons.AutoMirrored.Filled.ArrowForward else null,
        )
    }
}

@Composable
fun OnboardingScreen(
    index: Int,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
    language: String = "en",
    onBack: () -> Unit = onSkip,
) {
    val palette = pressQuotePalette()
    val reduced = rememberReducedMotion()
    val titles = listOf(
        LocaleCatalog.t(language, "Price with confidence"),
        LocaleCatalog.t(language, "Fit more on every sheet"),
        LocaleCatalog.t(language, "Send a polished quote"),
    )
    val bodies = listOf(
        LocaleCatalog.t(language, "Include materials, labor and waste. See your profit before you give a price."),
        LocaleCatalog.t(language, "Compare two layouts and see how many sheets your order actually needs."),
        LocaleCatalog.t(language, "Share a client-ready PDF with your artwork. Your costs and profit stay private."),
    )
    val badges = listOf(
        "$11.67" to LocaleCatalog.t(language, "per piece"),
        "33" to LocaleCatalog.t(language, "designs per sheet"),
        "$583.50" to LocaleCatalog.t(language, "Order total"),
    )
    val gradients = listOf(ProductGradients[0], ProductGradients[3], ProductGradients[2])
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .background(palette.bg)
            .pressQuoteStatusBarsPadding()
            .pressQuoteNavigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        PressQuoteHeader(
            trailing = {
                TextButton(onClick = onSkip) {
                    Text(LocaleCatalog.t(language, "Skip"), color = palette.accent)
                }
            },
        )
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = index.coerceIn(0, 2),
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val enter = motionDuration(reduced, 280)
                val exit = motionDuration(reduced, 180)
                (fadeIn(tween(enter)) + slideInHorizontally(tween(enter)) { it / 8 }) togetherWith
                    (fadeOut(tween(exit)) + slideOutHorizontally(tween(exit)) { -it / 10 })
            },
            label = "onboarding",
        ) { page ->
            Column(Modifier.fillMaxSize()) {
                OnboardingArtworkCard(
                    page = page,
                    title = titles[page],
                    badgeValue = badges[page].first,
                    badgeLabel = badges[page].second,
                    gradient = gradients[page],
                )
                Spacer(Modifier.height(18.dp))
                OnboardingDots(index = page)
                Spacer(Modifier.height(22.dp))
                Text(
                    titles[page],
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    bodies[page],
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    color = palette.mut,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        PrimaryAction(
            label = if (index >= 2) {
                LocaleCatalog.t(language, "Choose a job")
            } else {
                LocaleCatalog.t(language, "Continue")
            },
            onClick = onContinue,
            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
        )
    }
}

@Composable
private fun PressQuoteHeader(
    trailing: @Composable (() -> Unit)? = null,
) {
    val palette = pressQuotePalette()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PressQuoteBrandMark(size = 35.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            "PRESSQUOTE",
            modifier = Modifier.weight(1f),
            fontFamily = BarlowCondensed,
            fontWeight = FontWeight.Bold,
            fontSize = 29.sp,
            color = palette.ink,
            maxLines = 1,
        )
        if (trailing != null) trailing()
    }
}

@Composable
private fun LanguageSearchField(
    query: String,
    placeholder: String,
    onQuery: (String) -> Unit,
) {
    val palette = pressQuotePalette()
    BasicTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        textStyle = TextStyle(
            color = palette.ink,
            fontSize = 16.sp,
        ),
        cursorBrush = SolidColor(palette.accent),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(palette.paper)
            .border(1.dp, palette.line, RoundedCornerShape(9.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(placeholder, color = palette.mut, style = MaterialTheme.typography.bodyLarge)
                }
                inner()
            }
        },
    )
}

@Composable
private fun OnboardingArtworkCard(
    page: Int,
    title: String,
    badgeValue: String,
    badgeLabel: String,
    gradient: List<Color>,
) {
    val palette = pressQuotePalette()
    Box(
        Modifier
            .fillMaxWidth()
            .height(328.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradient)),
    ) {
        OnboardingOrbitLines()
        Text(
            "0${page + 1} / 03",
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            color = Color(0xFF111413),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            "+",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            color = Color(0xFF111413),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "+",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 72.dp),
            color = Color(0xFF111413),
            style = MaterialTheme.typography.titleMedium,
        )
        when (page) {
            2 -> QuoteArtwork(title = title)
            else -> Image(
                painter = painterResource(if (page == 0) R.drawable.artwork_0 else R.drawable.artwork_4),
                contentDescription = title,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 36.dp)
                    .size(if (page == 1) 196.dp else 204.dp)
                    .levitateArtwork(),
                contentScale = ContentScale.Fit,
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MidnightBrush)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(badgeValue, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(badgeLabel, color = AcidLime, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun QuoteArtwork(title: String) {
    val palette = pressQuotePalette()
    Box(
        Modifier
            .fillMaxSize()
            .padding(top = 28.dp, bottom = 88.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .offset(x = (-18).dp, y = (-8).dp)
                .width(196.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.paper)
                .padding(16.dp),
        ) {
            Text("QUOTE", color = palette.accent, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            repeat(4) { line ->
                Box(
                    Modifier
                        .fillMaxWidth(if (line == 3) 0.62f else 0.92f - line * 0.08f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.faint),
                )
                Spacer(Modifier.height(8.dp))
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("$583.50", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }
        Image(
            painter = painterResource(R.drawable.artwork_2),
            contentDescription = title,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp, top = 36.dp)
                .size(132.dp)
                .levitateArtwork(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun OnboardingOrbitLines() {
    Canvas(Modifier.fillMaxSize()) {
        val stroke = Stroke(width = 2.dp.toPx())
        val color = Color.White.copy(alpha = 0.55f)
        val center = Offset(size.width * 0.52f, size.height * 0.46f)
        drawCircle(color = color, radius = size.minDimension * 0.28f, center = center, style = stroke)
        drawCircle(color = color, radius = size.minDimension * 0.36f, center = center, style = stroke)
        drawCircle(color = color, radius = size.minDimension * 0.44f, center = center, style = stroke)
    }
}

@Composable
private fun OnboardingDots(index: Int) {
    val palette = pressQuotePalette()
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { page ->
            val active = page == index
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .width(if (active) 22.dp else 8.dp)
                    .clip(if (active) RoundedCornerShape(8.dp) else CircleShape)
                    .background(if (active) palette.accent else palette.line),
            )
        }
    }
}

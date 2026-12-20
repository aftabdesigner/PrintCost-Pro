package com.printcostpro.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage
import com.printcostpro.core.designsystem.theme.PrintCostTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
class ParityScreenshotCapture {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test fun homeLight() = capture("06-home-light", dark = false) { home() }
    @Test fun homeDark() = capture("06-home-dark", dark = true) { home() }
    @Test fun homeRtl() = capture("06-home-ur", dark = false, language = "ur", rtl = true) { home() }
    @Test fun paywallLight() = capture("75-paywall-light", dark = false) { paywall() }
    @Test fun recipesLight() = capture("51-recipes-light", dark = false) { recipes() }
    @Test fun quotesLight() = capture("42-quotes-light", dark = false) { quotes() }
    @Test fun quotesPopulated() = capture("42-quotes-populated", dark = false) { quotesPopulatedScreen() }
    @Test fun previewLight() = capture("35-preview-light", dark = false) { preview() }
    @Test fun rtlCta() = capture("rtl-cta-ur", dark = false, language = "ur", rtl = true) {
        com.printcostpro.core.designsystem.component.PrimaryAction("جاری رکھیں  →", onClick = {})
    }
    @Test fun splash() = capture("01-splash", dark = false) {
        com.printcostpro.app.splash.StudioSplashScreen()
    }

    @Composable
    private fun home() {
        com.printcostpro.feature.calculator.JobHomeScreen(
            state = com.printcostpro.feature.calculator.JobChoicesUiState(recipeCount = 2, currencyCode = "USD", unitLabel = "in"),
            onCustomJob = {}, onTemplates = {}, onRecipes = {}, onResume = {}, onLanguage = {}, onTour = {}, onCurrency = {},
            onCancelReplace = {}, onConfirmReplace = {},
        )
    }

    @Composable
    private fun paywall() {
        com.printcostpro.feature.paywall.PaywallScreen(
            state = com.printcostpro.feature.paywall.PaywallUiState(yearlySelected = true),
            onSelectYearly = {}, onContinue = {}, onRestore = {}, onClose = {},
        )
    }

    @Composable
    private fun recipes() {
        com.printcostpro.feature.recipes.RecipesScreen(
            state = com.printcostpro.feature.recipes.RecipesUiState(),
            onApplyRecipe = {}, onApplyStarter = {}, onDraft = {}, onNew = {}, onEdit = {}, onSave = {}, onDelete = {}, onDuplicate = {}, onOpenPaywall = {},
        )
    }

    @Composable
    private fun quotes() {
        com.printcostpro.feature.quotes.QuotesScreen(
            state = com.printcostpro.feature.quotes.QuotesUiState(),
            onQuery = {}, onFilter = {}, onClear = {}, onOpenQuote = {}, onActions = {}, onAskDelete = {}, onDelete = {}, onDuplicate = {}, onStage = { _, _ -> }, onDiscardDraft = {}, onOpenPaywall = {},
        )
    }

    @Composable
    private fun quotesPopulatedScreen() {
        com.printcostpro.feature.quotes.QuotesScreen(
            state = com.printcostpro.feature.quotes.QuotesUiState(
                quotes = listOf(
                    com.printcostpro.core.common.model.QuoteJob(
                        id = 42,
                        quoteNumber = "Q-2026-0042",
                        customerName = "Northside Athletics",
                        customerContact = "",
                        mode = com.printcostpro.core.common.model.PrintMode.DTF_DTG,
                        quantity = 50,
                        unitCost = 7.0,
                        totalCost = 350.0,
                        suggestedPrice = 612.68,
                        taxPercent = 5.0,
                        notes = "",
                        breakdownJson = "{}",
                        createdAtEpochMs = 1_766_102_400_000,
                    ),
                    com.printcostpro.core.common.model.QuoteJob(
                        id = 41,
                        quoteNumber = "Q-2026-0041",
                        customerName = "Willow Café",
                        customerContact = "",
                        mode = com.printcostpro.core.common.model.PrintMode.EMBROIDERY,
                        quantity = 50,
                        unitCost = 12.0,
                        totalCost = 1094.18,
                        suggestedPrice = 1767.68,
                        taxPercent = 5.0,
                        notes = "",
                        breakdownJson = "{}",
                        createdAtEpochMs = 1_766_016_000_000,
                    ),
                ),
            ),
            onQuery = {}, onFilter = {}, onClear = {}, onOpenQuote = {}, onActions = {}, onAskDelete = {}, onDelete = {}, onDuplicate = {}, onStage = { _, _ -> }, onDiscardDraft = {}, onOpenPaywall = {},
        )
    }

    @Composable
    private fun preview() {
        com.printcostpro.feature.quotes.QuoteEditorScreen(
            state = com.printcostpro.feature.quotes.QuoteEditorUiState(
                quoteNumber = "Q-2026-0042",
                customerName = "Northside Athletics",
                title = "Classic DTF tee",
                quantity = 50,
                suggestedPrice = 583.50,
                taxPercent = "5",
                showPreview = true,
            ),
            contentPadding = PaddingValues(),
            onUpdate = {}, onPreview = {}, onExport = {}, onExportWithoutSaving = {}, onOpenPaywall = {},
        )
    }

    private fun capture(
        name: String,
        dark: Boolean,
        language: String = "en",
        rtl: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        val dir = File(System.getProperty("pq.screenshot.dir") ?: "/opt/cursor/artifacts/visual-verification/before")
        dir.mkdirs()
        composeRule.setContent {
            CompositionLocalProvider(
                LocalPressQuoteLanguage provides language,
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                PrintCostTheme(darkTheme = dark) {
                    Box(Modifier.requiredSize(360.dp, 800.dp).fillMaxSize()) { content() }
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(400)
        val root = composeRule.activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, 360, 800)
        val bitmap = Bitmap.createBitmap(360, 800, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}

package com.printcostpro.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.printcostpro.app.settings.SettingsRoute
import com.printcostpro.app.splash.SplashRoute as SplashScreenRoute
import com.printcostpro.core.designsystem.motion.motionDuration
import com.printcostpro.core.designsystem.motion.rememberReducedMotion
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import com.printcostpro.feature.calculator.CalculatorRoute as CalculatorScreen
import com.printcostpro.feature.paywall.PaywallRoute as PaywallScreen
import com.printcostpro.feature.quotes.QuoteEditorRoute as QuoteEditorScreen
import com.printcostpro.feature.quotes.QuotesRoute as QuotesScreen
import com.printcostpro.feature.recipes.RecipesRoute as RecipesScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val palette = pressQuotePalette()
    val reduced = rememberReducedMotion()
    val showBar = destination?.hierarchy?.any {
        it.hasRoute<JobChoicesRoute>() ||
            it.hasRoute<CalculatorRoute>() ||
            it.hasRoute<CalculatorRecipeRoute>() ||
            it.hasRoute<CalculatorStarterRoute>() ||
            it.hasRoute<QuotesRoute>() ||
            it.hasRoute<RecipesRoute>() ||
            it.hasRoute<SettingsRoute>()
    } == true

    Scaffold(
        containerColor = palette.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = palette.paper) {
                    PressQuoteNavItem(
                        selected = destination?.hasRoute<JobChoicesRoute>() == true ||
                            destination?.hasRoute<CalculatorRoute>() == true ||
                            destination?.hasRoute<CalculatorRecipeRoute>() == true ||
                            destination?.hasRoute<CalculatorStarterRoute>() == true,
                        onClick = { navController.navigate(JobChoicesRoute) { launchSingleTop = true } },
                        icon = Icons.Outlined.Calculate,
                        label = com.printcostpro.core.common.locale.LocaleCatalog.t(
                            com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current,
                            "Home",
                        ),
                    )
                    PressQuoteNavItem(
                        selected = destination?.hasRoute<QuotesRoute>() == true,
                        onClick = { navController.navigate(QuotesRoute) { launchSingleTop = true } },
                        icon = Icons.Outlined.History,
                        label = com.printcostpro.core.common.locale.LocaleCatalog.t(
                            com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current,
                            "Quotes",
                        ),
                    )
                    PressQuoteNavItem(
                        selected = destination?.hasRoute<RecipesRoute>() == true,
                        onClick = { navController.navigate(RecipesRoute) { launchSingleTop = true } },
                        icon = Icons.Outlined.Inventory2,
                        label = com.printcostpro.core.common.locale.LocaleCatalog.t(
                            com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current,
                            "Recipes",
                        ),
                    )
                    PressQuoteNavItem(
                        selected = destination?.hasRoute<SettingsRoute>() == true,
                        onClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                        icon = Icons.Outlined.Settings,
                        label = com.printcostpro.core.common.locale.LocaleCatalog.t(
                            com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage.current,
                            "Settings",
                        ),
                    )
                }
            }
        },
    ) { padding ->
        val enterMs = motionDuration(reduced, 400)
        val exitMs = motionDuration(reduced, 280)
        NavHost(
            navController = navController,
            startDestination = SplashRoute,
            modifier = Modifier.padding(padding),
            enterTransition = {
                fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs)) { 24 }
            },
            exitTransition = {
                fadeOut(tween(exitMs))
            },
            popEnterTransition = {
                fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs)) { 16 }
            },
            popExitTransition = {
                fadeOut(tween(exitMs)) + slideOutVertically(tween(exitMs)) { 16 }
            },
        ) {
            composable<SplashRoute> {
                SplashScreenRoute(
                    onFinished = {
                        navController.navigate(JobChoicesRoute) {
                            popUpTo(SplashRoute) { inclusive = true }
                        }
                    },
                )
            }
            composable<JobChoicesRoute> {
                com.printcostpro.feature.calculator.JobChoicesRoute(
                    onCustomJob = { navController.navigate(PrintMethodsRoute) },
                    onTemplates = { navController.navigate(TemplatesRoute) },
                    onRecipes = { navController.navigate(RecipesRoute) { launchSingleTop = true } },
                    onResume = { navController.navigate(CalculatorRoute) },
                    onLanguage = { navController.navigate(LanguageRoute) },
                    onTour = { navController.navigate(TourRoute) },
                    onCurrency = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                    onPro = { navController.navigate(PaywallRoute("general")) },
                    onTemplate = { mode -> navController.navigate(TemplateReviewRoute(mode)) },
                    onDebugLauncher = { navController.navigate(DebugLauncherRoute) },
                )
            }
            composable<PrintMethodsRoute> {
                com.printcostpro.feature.calculator.PrintMethodRoute(
                    onBack = { navController.popBackStack() },
                    onPick = { navController.navigate(CustomJobRoute) },
                    onCurrency = { navController.navigate(SettingsRoute) },
                )
            }
            composable<CustomJobRoute> {
                com.printcostpro.feature.calculator.CustomJobRoute(
                    onBack = { navController.popBackStack() },
                    onHelp = { navController.navigate(TourRoute) },
                    onChangeMethod = { navController.navigate(PrintMethodsRoute) },
                    onCalculated = { navController.navigate(CalculatorRoute) },
                )
            }
            composable<TemplatesRoute> {
                com.printcostpro.feature.calculator.TemplatesRoute(
                    onBack = { navController.popBackStack() },
                    onReview = { mode -> navController.navigate(TemplateReviewRoute(mode.name)) },
                )
            }
            composable<TemplateReviewRoute> { entry ->
                val route = entry.toRoute<TemplateReviewRoute>()
                val mode = com.printcostpro.core.common.model.PrintMode.entries.firstOrNull { it.name == route.mode }
                    ?: com.printcostpro.core.common.model.PrintMode.DTF_DTG
                com.printcostpro.feature.calculator.TemplateReviewRoute(
                    mode = mode,
                    onBack = { navController.popBackStack() },
                    onUse = { navController.navigate(CalculatorRoute) },
                )
            }
            composable<TourRoute> {
                val viewModel: com.printcostpro.app.splash.TourViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                com.printcostpro.app.splash.StudioOnboardingScreen(
                    index = state.introIndex,
                    language = state.language,
                    trialQty = state.trialQty,
                    sheetRotated = state.sheetRotated,
                    onSkip = { navController.popBackStack() },
                    onContinue = {
                        if (state.introIndex >= 2) navController.popBackStack() else viewModel.nextIntro()
                    },
                    onBack = {
                        if (!viewModel.backIntro()) navController.popBackStack()
                    },
                    onTrialQty = viewModel::setTrialQty,
                    onSheetRotated = viewModel::setSheetRotated,
                )
            }
            composable<CalculatorRoute> {
                CalculatorScreen(
                    onCreateQuote = { draft ->
                        navController.navigate(
                            QuoteEditorRoute(
                                mode = draft.mode,
                                quantity = draft.quantity,
                                unitCost = draft.unitCost.toString(),
                                totalCost = draft.totalCost.toString(),
                                suggestedPrice = draft.suggestedPrice.toString(),
                                breakdownJson = draft.breakdownJson,
                            ),
                        )
                    },
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                    onNewJob = { navController.navigate(JobChoicesRoute) { launchSingleTop = true } },
                )
            }
            composable<CalculatorRecipeRoute> { entry ->
                val route = entry.toRoute<CalculatorRecipeRoute>()
                CalculatorScreen(
                    onCreateQuote = { draft ->
                        navController.navigate(
                            QuoteEditorRoute(
                                mode = draft.mode,
                                quantity = draft.quantity,
                                unitCost = draft.unitCost.toString(),
                                totalCost = draft.totalCost.toString(),
                                suggestedPrice = draft.suggestedPrice.toString(),
                                breakdownJson = draft.breakdownJson,
                            ),
                        )
                    },
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                    onNewJob = { navController.navigate(JobChoicesRoute) { launchSingleTop = true } },
                )
                route.recipeId
            }
            composable<CalculatorStarterRoute> { entry ->
                val route = entry.toRoute<CalculatorStarterRoute>()
                CalculatorScreen(
                    onCreateQuote = { draft ->
                        navController.navigate(
                            QuoteEditorRoute(
                                mode = draft.mode,
                                quantity = draft.quantity,
                                unitCost = draft.unitCost.toString(),
                                totalCost = draft.totalCost.toString(),
                                suggestedPrice = draft.suggestedPrice.toString(),
                                breakdownJson = draft.breakdownJson,
                            ),
                        )
                    },
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                )
                route.mode
            }
            composable<QuotesRoute> {
                QuotesScreen(
                    onOpenQuote = { id -> navController.navigate(QuoteEditorRoute(quoteId = id)) },
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                    onNewQuote = { navController.navigate(JobChoicesRoute) { launchSingleTop = true } },
                )
            }
            composable<QuoteEditorRoute> {
                QuoteEditorScreen(
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<RecipesRoute> {
                RecipesScreen(
                    onApplyRecipe = { id -> navController.navigate(CalculatorRecipeRoute(id)) },
                    onApplyStarter = { mode -> navController.navigate(TemplateReviewRoute(mode)) },
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                )
            }
            composable<SettingsRoute> {
                SettingsRoute(
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                    onOpenLanguage = { navController.navigate(LanguageRoute) },
                )
            }
            composable<LanguageRoute> {
                val viewModel: com.printcostpro.app.splash.LanguageViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                com.printcostpro.app.splash.StudioLanguageScreen(
                    state = state,
                    firstRun = false,
                    onQuery = viewModel::setLanguageQuery,
                    onSelect = viewModel::setLanguage,
                    onContinue = { navController.popBackStack() },
                )
            }
            composable<PaywallRoute> { entry ->
                val route = entry.toRoute<PaywallRoute>()
                PaywallScreen(reason = route.reason, onClose = { navController.popBackStack() })
            }
            composable<DebugLauncherRoute> {
                if (com.printcostpro.app.BuildConfig.DEBUG) {
                    com.printcostpro.app.debug.DebugStateLauncherRoute(
                        onOpen = { id, dark ->
                            navController.navigate(DebugStateRoute(id, dark))
                        },
                        onClose = { navController.popBackStack() },
                    )
                }
            }
            composable<DebugStateRoute> { entry ->
                val route = entry.toRoute<DebugStateRoute>()
                com.printcostpro.app.debug.DebugStateHost(
                    stateId = route.id,
                    dark = route.dark,
                    onClose = { navController.popBackStack() },
                    onOpenPaywall = { navController.navigate(PaywallRoute(it)) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.PressQuoteNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
) {
    val palette = pressQuotePalette()
    val reduced = rememberReducedMotion()
    val tint by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.mut,
        animationSpec = tween(motionDuration(reduced, 220)),
        label = "navTint",
    )
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.scale(if (selected) 1.08f else 1f),
                tint = tint,
            )
        },
        label = { Text(label, color = tint) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = palette.accent,
            selectedTextColor = palette.accent,
            indicatorColor = palette.tone,
            unselectedIconColor = palette.mut,
            unselectedTextColor = palette.mut,
        ),
    )
}

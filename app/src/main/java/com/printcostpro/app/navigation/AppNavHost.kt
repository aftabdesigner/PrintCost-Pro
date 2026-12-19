package com.printcostpro.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.printcostpro.app.settings.SettingsRoute
import com.printcostpro.app.splash.SplashRoute as SplashScreenRoute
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
    val showBar = destination?.hierarchy?.any {
        it.hasRoute<CalculatorRoute>() ||
            it.hasRoute<QuotesRoute>() ||
            it.hasRoute<RecipesRoute>() ||
            it.hasRoute<SettingsRoute>()
    } == true

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = destination?.hasRoute<CalculatorRoute>() == true,
                        onClick = { navController.navigate(CalculatorRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Outlined.Calculate, contentDescription = "Calculator") },
                        label = { Text("Calculator") },
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<QuotesRoute>() == true,
                        onClick = { navController.navigate(QuotesRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Outlined.History, contentDescription = "Quotes") },
                        label = { Text("Quotes") },
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<RecipesRoute>() == true,
                        onClick = { navController.navigate(RecipesRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Outlined.Inventory2, contentDescription = "Recipes") },
                        label = { Text("Recipes") },
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<SettingsRoute>() == true,
                        onClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = SplashRoute,
            modifier = Modifier.padding(padding),
        ) {
            composable<SplashRoute> {
                SplashScreenRoute(
                    onFinished = {
                        navController.navigate(CalculatorRoute) {
                            popUpTo(SplashRoute) { inclusive = true }
                        }
                    },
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
                )
                // recipeId is read from SavedStateHandle by the calculator ViewModel.
                route.recipeId
            }
            composable<QuotesRoute> {
                QuotesScreen(
                    onOpenQuote = { id -> navController.navigate(QuoteEditorRoute(quoteId = id)) },
                    onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) },
                )
            }
            composable<QuoteEditorRoute> {
                QuoteEditorScreen(onOpenPaywall = { reason -> navController.navigate(PaywallRoute(reason)) })
            }
            composable<RecipesRoute> {
                RecipesScreen(
                    onApplyRecipe = { id -> navController.navigate(CalculatorRecipeRoute(id)) },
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
                val viewModel: com.printcostpro.app.splash.SplashViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                com.printcostpro.app.splash.LanguageScreen(
                    state = state.copy(language = state.language),
                    onQuery = viewModel::setLanguageQuery,
                    onSelect = viewModel::setLanguage,
                    onContinue = { navController.popBackStack() },
                    onSkip = { navController.popBackStack() },
                )
            }
            composable<PaywallRoute> { entry ->
                val route = entry.toRoute<PaywallRoute>()
                PaywallScreen(reason = route.reason, onClose = { navController.popBackStack() })
            }
        }
    }
}

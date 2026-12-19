package com.printcostpro.app.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object JobChoicesRoute

@Serializable
data object PrintMethodsRoute

@Serializable
data object CustomJobRoute

@Serializable
data object TemplatesRoute

@Serializable
data class TemplateReviewRoute(val mode: String)

@Serializable
data object TourRoute

@Serializable
data object CalculatorRoute

@Serializable
data class CalculatorRecipeRoute(val recipeId: Long)

@Serializable
data class CalculatorStarterRoute(val mode: String)

@Serializable
data object QuotesRoute

@Serializable
data class QuoteEditorRoute(
    val quoteId: Long = -1L,
    val mode: String = "DTF_DTG",
    val quantity: Int = 1,
    val unitCost: String = "0",
    val totalCost: String = "0",
    val suggestedPrice: String = "0",
    val breakdownJson: String = "{}",
)

@Serializable
data object RecipesRoute

@Serializable
data object SettingsRoute

@Serializable
data object LanguageRoute

@Serializable
data class PaywallRoute(val reason: String = "general")

@Serializable
data object DebugLauncherRoute

@Serializable
data class DebugStateRoute(val id: Int, val dark: Boolean = false)

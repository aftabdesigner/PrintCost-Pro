package com.printcostpro.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.printcostpro.app.navigation.AppNavHost
import com.printcostpro.core.common.locale.AppLocaleSupport
import com.printcostpro.core.designsystem.locale.LocalPressQuoteLanguage
import com.printcostpro.core.designsystem.motion.motionDuration
import com.printcostpro.core.designsystem.motion.rememberReducedMotion
import com.printcostpro.core.designsystem.theme.PrintCostTheme
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

val LocalTouchEventGuard = staticCompositionLocalOf { TouchEventGuard() }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val touchEventGuard = TouchEventGuard()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setOnExitAnimationListener { provider -> provider.remove() }
        enableEdgeToEdge()
        window.setBackgroundDrawableResource(com.printcostpro.app.R.color.pressquote_blue)
        (application as? PrintCostApp)?.startDeferredWork()
        setContent {
            CompositionLocalProvider(LocalTouchEventGuard provides touchEventGuard) {
                val themeViewModel: ThemeViewModel = hiltViewModel()
                val theme by themeViewModel.theme.collectAsStateWithLifecycle()
                val language by themeViewModel.language.collectAsStateWithLifecycle()
                val dark = when (theme) {
                    "Dark" -> true
                    "Light" -> false
                    else -> isSystemInDarkTheme()
                }
                val reduced = rememberReducedMotion()
                val view = LocalView.current
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !dark
                    controller.isAppearanceLightNavigationBars = !dark
                }
                val locale = Locale.forLanguageTag(AppLocaleSupport.languageTag(language))
                val configuration = Configuration(LocalConfiguration.current).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
                val layoutDirection = if (AppLocaleSupport.isRtl(language)) {
                    LayoutDirection.Rtl
                } else {
                    LayoutDirection.Ltr
                }
                LaunchedEffect(language) {
                    applyActivityLocale(locale)
                }
                CompositionLocalProvider(
                    LocalConfiguration provides configuration,
                    LocalLayoutDirection provides layoutDirection,
                    LocalPressQuoteLanguage provides AppLocaleSupport.normalize(language),
                ) {
                    Crossfade(
                        targetState = dark,
                        animationSpec = tween(motionDuration(reduced, 280)),
                        label = "theme",
                    ) { useDark ->
                        PrintCostTheme(darkTheme = useDark) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = pressQuotePalette().bg,
                            ) {
                                AppNavHost()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyActivityLocale(locale: Locale) {
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}

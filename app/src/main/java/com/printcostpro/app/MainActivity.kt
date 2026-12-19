package com.printcostpro.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.printcostpro.app.navigation.AppNavHost
import com.printcostpro.core.designsystem.motion.motionDuration
import com.printcostpro.core.designsystem.motion.rememberReducedMotion
import com.printcostpro.core.designsystem.theme.PrintCostTheme
import com.printcostpro.core.designsystem.theme.pressQuotePalette
import dagger.hilt.android.AndroidEntryPoint

val LocalTouchEventGuard = staticCompositionLocalOf { TouchEventGuard() }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val touchEventGuard = TouchEventGuard()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        (application as? PrintCostApp)?.startDeferredWork()
        setContent {
            CompositionLocalProvider(LocalTouchEventGuard provides touchEventGuard) {
                val themeViewModel: ThemeViewModel = hiltViewModel()
                val theme by themeViewModel.theme.collectAsStateWithLifecycle()
                val dark = when (theme) {
                    "Dark" -> true
                    "Light" -> false
                    else -> isSystemInDarkTheme()
                }
                val reduced = rememberReducedMotion()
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

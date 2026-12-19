package com.printcostpro.app.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.analytics.AnalyticsEvents
import com.printcostpro.core.analytics.FirebaseLogUtils
import com.printcostpro.core.database.prefs.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@Immutable
data class SplashUiState(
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
            withTimeoutOrNull(4_000L) {
                preferences.currency.collect { /* warm datastore */ return@collect }
            }
            delay(250)
            analytics.logEvent(AnalyticsEvents.SPLASH_DONE)
            _uiState.value = SplashUiState(ready = true)
        }
        viewModelScope.launch {
            delay(4_000L)
            if (!_uiState.value.ready) {
                analytics.logEvent(AnalyticsEvents.SPLASH_DONE)
                _uiState.value = SplashUiState(ready = true)
            }
        }
    }
}

@Composable
fun SplashRoute(
    onFinished: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.ready) {
        if (state.ready) onFinished()
    }
    SplashScreen()
}

@Composable
fun SplashScreen() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("PrintCost Pro", style = MaterialTheme.typography.displaySmall)
        Text("Shop-floor pricing in seconds", style = MaterialTheme.typography.bodyLarge)
    }
}

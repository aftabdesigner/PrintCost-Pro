package com.printcostpro.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.printcostpro.core.database.prefs.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    preferences: AppPreferences,
) : ViewModel() {
    val theme: StateFlow<String> = preferences.theme.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        "System",
    )

    val language: StateFlow<String> = preferences.language.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        preferences.languageNow(),
    )
}

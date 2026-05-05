package com.grindcred.steps.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.data.repository.StepsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Onboarding flow.
 * Manages which screen is currently displayed and persistence of progress.
 */
class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StepsRepository(application)

    data class OnboardingState(
        val currentScreenIndex: Int = 0,
        val isCompleted: Boolean = false,
        val isLegalAccepted: Boolean = false,
        val isLoaded: Boolean = false,
        val hasSeenAppControlHint: Boolean = false,
        val hasSeenWatchdogHint: Boolean = false,
        val hasSeenSetupSuccessScreen: Boolean = false,
        val hasCompletedGoogleFitGuide: Boolean = false,
        val hasSeenSettingsHint: Boolean = false,
    )

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.cacheManager.stateFlow.collect { cached ->
                _state.update { it.copy(
                    currentScreenIndex = cached.onboardingScreenIndex,
                    isCompleted = cached.onboardingCompleted,
                    isLegalAccepted = cached.isLegalAccepted,
                    hasSeenAppControlHint = cached.hasSeenAppControlHint,
                    hasSeenWatchdogHint = cached.hasSeenWatchdogHint,
                    hasSeenSetupSuccessScreen = cached.hasSeenSetupSuccessScreen,
                    hasCompletedGoogleFitGuide = cached.hasCompletedGoogleFitGuide,
                    hasSeenSettingsHint = cached.hasSeenSettingsHint,
                    isLoaded = true
                ) }
            }
        }
    }

    fun nextScreen() {
        val nextIndex = _state.value.currentScreenIndex + 1
        if (nextIndex <= 2) {
            viewModelScope.launch {
                repository.cacheManager.updateOnboardingScreen(nextIndex)
            }
        } else {
            completeOnboarding()
        }
    }

    fun previousScreen() {
        val prevIndex = _state.value.currentScreenIndex - 1
        if (prevIndex >= 0) {
            viewModelScope.launch {
                repository.cacheManager.updateOnboardingScreen(prevIndex)
            }
        }
    }

    private fun completeOnboarding() {
        viewModelScope.launch {
            repository.cacheManager.completeOnboarding()
        }
    }

    fun acceptLegal() {
        viewModelScope.launch {
            repository.cacheManager.acceptLegal()
        }
    }

    fun dismissAppControlHint() {
        viewModelScope.launch {
            repository.cacheManager.markAppControlHintShown()
            // The AppControl hint flow now includes the Welcome Bonus,
            // so we also mark the welcome note as shown.
            repository.cacheManager.markWelcomeNoteShown()
        }
    }

    fun dismissWatchdogHint() {
        viewModelScope.launch {
            repository.cacheManager.markWatchdogHintShown()
        }
    }

    fun markSetupSuccessScreenSeen() {
        viewModelScope.launch {
            repository.cacheManager.markSetupSuccessScreenShown()
        }
    }

    fun markGoogleFitGuideCompleted() {
        viewModelScope.launch {
            repository.cacheManager.markGoogleFitGuideCompleted()
        }
    }

    fun dismissSettingsHint() {
        viewModelScope.launch {
            repository.cacheManager.markSettingsHintShown()
        }
    }
}

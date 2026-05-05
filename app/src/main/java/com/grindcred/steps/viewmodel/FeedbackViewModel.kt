package com.grindcred.steps.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grindcred.steps.BuildConfig
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.data.repository.FeedbackRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class FeedbackUiState(
    val showPopup: Boolean = false,
    val showBottomSheet: Boolean = false,
    val isSubmitting: Boolean = false,
    val submissionSuccess: Boolean = false,
    val submissionError: String? = null,
    val selectedExperiences: Set<String> = emptySet(),
    val message: String = "",
    val rating: Int = 0
)

class FeedbackViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FeedbackRepository()
    private val cacheManager = LocalCacheManager(application)

    private val _uiState = MutableStateFlow(FeedbackUiState())
    val uiState: StateFlow<FeedbackUiState> = _uiState.asStateFlow()

    private val DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE

    init {
        checkFeedbackPrompt()
    }

    private fun checkFeedbackPrompt() {
        viewModelScope.launch {
            val state = cacheManager.stateFlow.first()
            if (state.hasSubmittedFeedbackV1) return@launch

            val now = System.currentTimeMillis()
            val today = LocalDate.now().format(DATE_FORMAT)

            if (state.lastFeedbackPromptTime == 0L) {
                // First launch/install - set initial time but don't show
                cacheManager.updateLastFeedbackPromptTime(now)
                cacheManager.updateLastFeedbackCheckDate(today)
                return@launch
            }

            if (today != state.lastFeedbackCheckDate) {
                val diffMillis = now - state.lastFeedbackPromptTime
                val diffDays = TimeUnit.MILLISECONDS.toDays(diffMillis)

                if (diffDays >= 3) {
                    _uiState.update { it.copy(showPopup = true) }
                }
                cacheManager.updateLastFeedbackCheckDate(today)
            }
        }
    }

    fun onSendFeedbackClick() {
        _uiState.update { it.copy(showPopup = false, showBottomSheet = true) }
    }

    fun onMaybeLaterClick() {
        viewModelScope.launch {
            _uiState.update { it.copy(showPopup = false) }
            cacheManager.updateLastFeedbackPromptTime(System.currentTimeMillis())
        }
    }

    fun onDismissBottomSheet() {
        _uiState.update { it.copy(showBottomSheet = false, submissionSuccess = false, submissionError = null) }
    }

    fun toggleExperience(experience: String) {
        _uiState.update { state ->
            val newSet = if (state.selectedExperiences.contains(experience)) {
                state.selectedExperiences - experience
            } else {
                state.selectedExperiences + experience
            }
            state.copy(selectedExperiences = newSet)
        }
    }

    fun onMessageChange(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    fun onRatingChange(rating: Int) {
        _uiState.update { it.copy(rating = rating) }
    }

    fun submitFeedback() {
        val state = _uiState.value
        if (state.selectedExperiences.isEmpty() && state.rating == 0) {
            _uiState.update { it.copy(submissionError = "Please select at least one option or provide a rating.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submissionError = null) }

            val result = repository.submitFeedback(
                experience = state.selectedExperiences.toList(),
                message = state.message,
                rating = state.rating,
                appVersion = BuildConfig.VERSION_NAME,
                device = Build.MODEL
            )

            result.fold(
                onSuccess = {
                    _uiState.update { 
                        it.copy(
                            isSubmitting = false, 
                            submissionSuccess = true,
                            selectedExperiences = emptySet(),
                            message = "",
                            rating = 0
                        ) 
                    }
                    cacheManager.markFeedbackSubmittedV1()
                    cacheManager.updateLastFeedbackPromptTime(System.currentTimeMillis())
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isSubmitting = false, submissionError = error.message ?: "Unknown error") }
                }
            )
        }
    }
}

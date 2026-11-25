package com.oryn.app.core.util

/**
 * Standard reactive UI state contract exposed by Oryn ViewModels.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(
        val message: String,
        val isRecoverable: Boolean = true
    ) : UiState<Nothing>
}

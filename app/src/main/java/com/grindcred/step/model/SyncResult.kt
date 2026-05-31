package com.grindcred.step.model

/**
 * Sealed class for the result of a sync operation.
 */
sealed class SyncResult {
    data object Success : SyncResult()
    data class Error(val message: String) : SyncResult()
}

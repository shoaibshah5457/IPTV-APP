package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.support.SupportCategory
import com.example.data.support.SupportRepository
import com.example.data.support.SupportTicket
import com.example.data.support.TicketStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SupportListUiState {
    data object Loading : SupportListUiState
    data class Success(val tickets: List<SupportTicket>) : SupportListUiState
    data class Error(val message: String) : SupportListUiState
}

class SupportViewModel(
    private val repository: SupportRepository,
    private val currentUserId: String,
    val isDeveloperAdmin: Boolean
) : ViewModel() {

    val myTicketsState: StateFlow<SupportListUiState> = repository.observeMyTickets(currentUserId)
        .map<List<SupportTicket>, SupportListUiState> { SupportListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(SupportListUiState.Error(rootError.message ?: "Unable to load your submitted tickets."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SupportListUiState.Loading
        )

    val adminTicketsState: StateFlow<SupportListUiState> = if (isDeveloperAdmin) {
        repository.observeAllTicketsForAdmin()
            .map<List<SupportTicket>, SupportListUiState> { SupportListUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(SupportListUiState.Error(rootError.message ?: "Unable to load developer support inbox."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = SupportListUiState.Loading
            )
    } else {
        flowOf<SupportListUiState>(SupportListUiState.Success(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = SupportListUiState.Success(emptyList())
            )
    }

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun submitTicket(
        category: SupportCategory,
        message: String,
        sharePlaylistDiagnostics: Boolean,
        playlistType: String?,
        diagnosticLink: String?,
        deviceSummary: String?,
        appVersion: String,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            _statusBanner.value = null
            val result = repository.submitTicket(
                category = category,
                message = message,
                sharePlaylistDiagnostics = sharePlaylistDiagnostics,
                playlistType = playlistType,
                diagnosticLink = diagnosticLink,
                deviceSummary = deviceSummary,
                appVersion = appVersion
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _statusBanner.value = "Thank you! Your message was sent to Shoaib Shah."
                    onSuccess()
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to submit report. Please try again."
                }
            )
        }
    }

    fun updateTicketAsAdmin(ticketId: String, status: TicketStatus, adminNote: String) {
        viewModelScope.launch {
            val result = repository.updateTicketAsAdmin(ticketId, status, adminNote)
            result.fold(
                onSuccess = { _statusBanner.value = "Ticket updated (${status.label})." },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update ticket."
                }
            )
        }
    }

    fun deleteTicket(ticketId: String) {
        viewModelScope.launch {
            val result = repository.deleteTicket(ticketId)
            result.fold(
                onSuccess = { _statusBanner.value = "Ticket removed." },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to remove ticket."
                }
            )
        }
    }
}

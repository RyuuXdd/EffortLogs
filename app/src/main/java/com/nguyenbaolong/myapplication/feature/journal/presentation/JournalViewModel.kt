package com.nguyenbaolong.myapplication.feature.journal.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityLogEntity
import com.nguyenbaolong.myapplication.feature.journal.data.local.InputType
import com.nguyenbaolong.myapplication.feature.journal.data.repository.JournalRepository
import com.nguyenbaolong.myapplication.feature.journal.domain.NlpParser
import com.nguyenbaolong.myapplication.feature.journal.domain.NlpResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface JournalUiState {
    data object Loading : JournalUiState
    data class Success(val logs: List<ActivityLogEntity>) : JournalUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(
    private val repository: JournalRepository,
    private val nlpParser: NlpParser = NlpParser()
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<Pair<NlpResult, InputType>?>(null)
    val pendingConfirmation: StateFlow<Pair<NlpResult, InputType>?> = _pendingConfirmation.asStateFlow()

    val uiState: StateFlow<JournalUiState> = _selectedDate
        .flatMapLatest { date -> repository.getLogsForDate(date) }
        .map<List<ActivityLogEntity>, JournalUiState> { JournalUiState.Success(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalUiState.Loading)

    /** Set of all calendar dates that contain at least one Effort Journal log (for 7-day strip dots). */
    val allLogDates: StateFlow<Set<LocalDate>> = repository.getAllLogs()
        .map { logs -> logs.map { it.activityDate }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /**
     * Effort Echo (Flashback): surfaces a historical log from 7 days ago or 30 days ago
     * relative to today so users see tangible growth over time.
     */
    val effortEchoLog: StateFlow<Pair<Int, ActivityLogEntity>?> = repository.getAllLogs()
        .map { logs ->
            val today = LocalDate.now()
            val sevenDaysAgo = today.minusDays(7)
            val thirtyDaysAgo = today.minusDays(30)
            val weekEcho = logs.firstOrNull { it.activityDate == sevenDaysAgo }
            if (weekEcho != null) {
                7 to weekEcho
            } else {
                logs.firstOrNull { it.activityDate == thirtyDaysAgo }?.let { 30 to it }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun processTextInput(text: String, targetDate: LocalDate = _selectedDate.value) {
        if (text.isBlank()) return
        val result = nlpParser.parse(input = text, baseDate = targetDate)
        _pendingConfirmation.value = Pair(result, InputType.TEXT)
    }

    fun processVoiceInput(transcript: String, targetDate: LocalDate = _selectedDate.value) {
        if (transcript.isBlank()) return
        val result = nlpParser.parse(input = transcript, baseDate = targetDate)
        _pendingConfirmation.value = Pair(result, InputType.VOICE)
    }

    fun clearPendingConfirmation() {
        _pendingConfirmation.value = null
    }

    fun saveConfirmedLog(
        log: ActivityLogEntity,
        onSaved: ((Long) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val insertedId = repository.addLog(log)
            clearPendingConfirmation()
            onSaved?.invoke(insertedId)
        }
    }

    fun updateLog(log: ActivityLogEntity) {
        viewModelScope.launch {
            repository.updateLog(log)
        }
    }

    fun deleteLog(log: ActivityLogEntity) {
        viewModelScope.launch {
            repository.deleteLog(log)
        }
    }
}

package com.example.securediary.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.local.entity.Mood
import com.example.securediary.data.repository.EntryRepository
import com.example.securediary.data.security.ClipboardHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

sealed interface SaveStatus {
    data object Idle : SaveStatus
    data object Saving : SaveStatus
    data class Saved(val timeString: String) : SaveStatus
}

data class EntryUiState(
    val date: LocalDate = LocalDate.now(),
    val entryId: Long = 0L,
    val title: String = "",
    val content: String = "",
    val mood: Mood? = null,
    val saveStatus: SaveStatus = SaveStatus.Idle,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false,
    val isInitialLoadDone: Boolean = false
)

@HiltViewModel
class EntryViewModel @Inject constructor(
    private val entryRepository: EntryRepository,
    val clipboardHelper: ClipboardHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(EntryUiState())
    val uiState: StateFlow<EntryUiState> = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun loadEntry(date: LocalDate) {
        viewModelScope.launch {
            val existing = entryRepository.getEntryByDateDirect(date)
            _uiState.update {
                if (existing != null) {
                    it.copy(
                        date = date,
                        entryId = existing.id,
                        title = existing.title,
                        content = existing.content,
                        mood = existing.mood,
                        saveStatus = SaveStatus.Saved(
                            LocalTime.now().format(timeFormatter)
                        ),
                        isInitialLoadDone = true
                    )
                } else {
                    it.copy(
                        date = date,
                        entryId = 0L,
                        title = "",
                        content = "",
                        mood = null,
                        saveStatus = SaveStatus.Idle,
                        isInitialLoadDone = true
                    )
                }
            }
        }
    }

    fun onTitleChanged(newTitle: String) {
        _uiState.update { it.copy(title = newTitle) }
        scheduleAutoSave()
    }

    fun onContentChanged(newContent: String) {
        _uiState.update { it.copy(content = newContent) }
        scheduleAutoSave()
    }

    fun onMoodSelected(newMood: Mood?) {
        _uiState.update { it.copy(mood = newMood) }
        scheduleAutoSave()
    }

    private fun scheduleAutoSave() {
        if (!_uiState.value.isInitialLoadDone) return

        autoSaveJob?.cancel()
        _uiState.update { it.copy(saveStatus = SaveStatus.Saving) }

        autoSaveJob = viewModelScope.launch {
            delay(1200) // 1.2 second typing debounce
            persistCurrentEntry()
        }
    }

    fun saveNow() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            persistCurrentEntry()
        }
    }

    private suspend fun persistCurrentEntry() {
        val state = _uiState.value
        val hasContent = state.title.isNotBlank() || state.content.isNotBlank() || state.mood != null

        if (!hasContent) {
            // If completely empty and previously had a database row, remove it
            if (state.entryId > 0L) {
                entryRepository.deleteEntryByDate(state.date)
                _uiState.update {
                    it.copy(
                        entryId = 0L,
                        saveStatus = SaveStatus.Idle
                    )
                }
            } else {
                _uiState.update { it.copy(saveStatus = SaveStatus.Idle) }
            }
            return
        }

        val entry = EntryEntity(
            id = state.entryId,
            date = state.date,
            title = state.title.trim(),
            content = state.content,
            mood = state.mood
        )

        val savedId = entryRepository.saveEntry(entry)
        val timeNow = LocalTime.now().format(timeFormatter)

        _uiState.update {
            it.copy(
                entryId = savedId,
                saveStatus = SaveStatus.Saved(timeNow)
            )
        }
    }

    fun showDeleteDialog(show: Boolean) {
        _uiState.update { it.copy(showDeleteDialog = show) }
    }

    fun onDeleteConfirmed() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            val state = _uiState.value
            entryRepository.deleteEntryByDate(state.date)
            _uiState.update {
                it.copy(
                    showDeleteDialog = false,
                    isDeleted = true
                )
            }
        }
    }

    fun copyToClipboard() {
        val state = _uiState.value
        val fullText = buildString {
            if (state.title.isNotBlank()) {
                appendLine(state.title)
                appendLine()
            }
            append(state.content)
        }
        if (fullText.isNotBlank()) {
            clipboardHelper.copySensitiveText("DiaryEntry", fullText)
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoSaveJob?.cancel()
    }
}

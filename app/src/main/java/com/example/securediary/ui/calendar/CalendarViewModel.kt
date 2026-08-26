package com.example.securediary.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.repository.EntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarUiState(
    val visibleYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val entriesMap: Map<LocalDate, EntryEntity> = emptyMap(),
    val selectedEntry: EntryEntity? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val entryRepository: EntryRepository
) : ViewModel() {

    private val _visibleYearMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<CalendarUiState> = combine(
        _visibleYearMonth,
        _selectedDate
    ) { ym, selected -> Pair(ym, selected) }
        .flatMapLatest { (yearMonth, selected) ->
            entryRepository.getEntriesForMonth(yearMonth.year, yearMonth.monthValue).map { entries ->
                val map = entries.associateBy { it.date }
                CalendarUiState(
                    visibleYearMonth = yearMonth,
                    selectedDate = selected,
                    entriesMap = map,
                    selectedEntry = map[selected]
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = CalendarUiState()
        )

    fun onPreviousMonth() {
        _visibleYearMonth.update { it.minusMonths(1) }
    }

    fun onNextMonth() {
        _visibleYearMonth.update { it.plusMonths(1) }
    }

    fun onJumpToToday() {
        val today = LocalDate.now()
        _visibleYearMonth.value = YearMonth.from(today)
        _selectedDate.value = today
    }

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
        if (date.year != _visibleYearMonth.value.year || date.monthValue != _visibleYearMonth.value.monthValue) {
            _visibleYearMonth.value = YearMonth.from(date)
        }
    }
}

package com.bmy.schedule.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bmy.schedule.data.DriveAuthManager
import com.bmy.schedule.data.DriveSyncDataSource
import com.bmy.schedule.data.DriveSyncResult
import com.bmy.schedule.data.LanSyncManager
import com.bmy.schedule.data.ScheduleRepository
import com.bmy.schedule.data.ScheduleTextImporter
import com.bmy.schedule.data.SyncCodec
import com.bmy.schedule.model.CalendarIndicatorMode
import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ScheduleItem
import com.bmy.schedule.model.StickyNote
import com.bmy.schedule.model.ThemePreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class CountdownInfo(
    val badgeText: String,
    val eventTitle: String
)

data class ScheduleUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDay: Int = LocalDate.now().dayOfMonth,
    val selectedCategoryFilter: ScheduleCategory? = null,
    val categories: List<ScheduleCategory> = ScheduleCategory.defaults(),
    val indicatorMode: CalendarIndicatorMode = CalendarIndicatorMode.STICKER_EMOJI,
    val themePreset: ThemePreset = ThemePreset.PEACH,
    val calendarBgPath: String? = null,
    val calendarBgAlpha: Float = 0.22f,
    val monthSchedules: List<ScheduleItem> = emptyList(),
    val daySchedules: List<ScheduleItem> = emptyList(),
    val monthStickyNotes: List<StickyNote> = emptyList(),
    val specialEventCount: Int = 0,
    val countdown: CountdownInfo? = null,
    val isAddSheetOpen: Boolean = false,
    val editingItem: ScheduleItem? = null,
    val isThemeSheetOpen: Boolean = false,
    val isImportSheetOpen: Boolean = false,
    val isCategorySheetOpen: Boolean = false,
    val isSyncing: Boolean = false,
    val driveAccountEmail: String? = null,
    val driveSyncStatus: String? = null,
    val pendingDriveConsentIntent: Intent? = null
)

private data class ViewControls(
    val currentMonth: YearMonth = YearMonth.now(),
    val selectedDay: Int = LocalDate.now().dayOfMonth,
    val selectedCategoryFilter: ScheduleCategory? = null,
    val indicatorMode: CalendarIndicatorMode = CalendarIndicatorMode.STICKER_EMOJI,
    val isAddSheetOpen: Boolean = false,
    val editingItem: ScheduleItem? = null,
    val isThemeSheetOpen: Boolean = false,
    val isImportSheetOpen: Boolean = false,
    val isCategorySheetOpen: Boolean = false,
    val isSyncing: Boolean = false,
    val driveAccountEmail: String? = null,
    val driveSyncStatus: String? = null,
    val pendingDriveConsentIntent: Intent? = null
)

class ScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScheduleRepository(application)
    private val lanSyncManager = LanSyncManager(repository)
    private val driveAuthManager = DriveAuthManager(application)
    private val driveSyncDataSource = DriveSyncDataSource(driveAuthManager)
    private val controls = MutableStateFlow(
        ViewControls(driveAccountEmail = driveAuthManager.getSignedInAccount()?.email)
    )

    init {
        lanSyncManager.startServer()
        viewModelScope.launch {
            runCatching { lanSyncManager.syncWithPeers() }
            if (driveAuthManager.getSignedInAccount() != null) {
                syncWithGoogleDrive(silent = true)
            }
        }
    }

    val uiState: StateFlow<ScheduleUiState> = combine(
        repository.state,
        controls
    ) { store, ctrl ->
        val activeFilter = ctrl.selectedCategoryFilter?.let { filter ->
            store.categories.firstOrNull { it.id == filter.id }
        }
        val monthItems = store.schedules.filter { item ->
            item.year == ctrl.currentMonth.year &&
                item.month == ctrl.currentMonth.monthValue &&
                (activeFilter == null || item.category.id == activeFilter.id)
        }.sortedWith(compareBy({ it.day }, { it.time }))

        val dayItems = monthItems.filter { it.day == ctrl.selectedDay }
        val specialCount = monthItems.count { it.category.isSpecial }
        val stickyNotes = store.stickyNotes.filter { note ->
            note.year == ctrl.currentMonth.year &&
                note.month == ctrl.currentMonth.monthValue &&
                (activeFilter == null || note.category.id == activeFilter.id)
        }

        val today = LocalDate.now()
        val upcoming = store.schedules
            .asSequence()
            .filter { !it.done }
            .mapNotNull { item ->
                runCatching {
                    val date = LocalDate.of(item.year, item.month, item.day)
                    if (!date.isBefore(today)) date to item else null
                }.getOrNull()
            }
            .sortedBy { it.first }
            .firstOrNull()

        val countdown = upcoming?.let { (date, item) ->
            val diff = ChronoUnit.DAYS.between(today, date)
            val prefix = if (diff == 0L) "Hôm nay" else "D-$diff"
            CountdownInfo(
                badgeText = prefix,
                eventTitle = item.title
            )
        }

        ScheduleUiState(
            currentMonth = ctrl.currentMonth,
            selectedDay = ctrl.selectedDay.coerceIn(1, ctrl.currentMonth.lengthOfMonth()),
            selectedCategoryFilter = activeFilter,
            categories = store.categories,
            indicatorMode = ctrl.indicatorMode,
            themePreset = store.themePreset,
            calendarBgPath = store.calendarBgPath,
            calendarBgAlpha = store.calendarBgAlpha,
            monthSchedules = monthItems,
            daySchedules = dayItems,
            monthStickyNotes = stickyNotes,
            specialEventCount = specialCount,
            countdown = countdown,
            isAddSheetOpen = ctrl.isAddSheetOpen,
            editingItem = ctrl.editingItem,
            isThemeSheetOpen = ctrl.isThemeSheetOpen,
            isImportSheetOpen = ctrl.isImportSheetOpen,
            isCategorySheetOpen = ctrl.isCategorySheetOpen,
            isSyncing = ctrl.isSyncing,
            driveAccountEmail = ctrl.driveAccountEmail,
            driveSyncStatus = ctrl.driveSyncStatus,
            pendingDriveConsentIntent = ctrl.pendingDriveConsentIntent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScheduleUiState()
    )

    fun selectDay(day: Int) {
        controls.update { it.copy(selectedDay = day) }
    }

    fun changeMonth(deltaMonths: Long) {
        controls.update { current ->
            val nextMonth = current.currentMonth.plusMonths(deltaMonths)
            val clampedDay = current.selectedDay.coerceIn(1, nextMonth.lengthOfMonth())
            current.copy(currentMonth = nextMonth, selectedDay = clampedDay)
        }
    }

    fun selectCategoryFilter(category: ScheduleCategory?) {
        controls.update { it.copy(selectedCategoryFilter = category) }
    }

    fun toggleIndicatorMode() {
        controls.update {
            val next = if (it.indicatorMode == CalendarIndicatorMode.STICKER_EMOJI) {
                CalendarIndicatorMode.COLOR_DOTS
            } else {
                CalendarIndicatorMode.STICKER_EMOJI
            }
            it.copy(indicatorMode = next)
        }
    }

    fun setThemePreset(preset: ThemePreset) {
        repository.setThemePreset(preset)
        controls.update { it.copy(isThemeSheetOpen = false) }
    }

    fun setCalendarBackground(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    repository.setCalendarBackground(input.readBytes())
                }
            }
        }
    }

    fun setCalendarBgAlpha(alpha: Float) {
        repository.setCalendarBgAlpha(alpha)
    }

    fun clearCalendarBackground() {
        repository.clearCalendarBackground()
    }

    fun openAddSheet(editing: ScheduleItem? = null) {
        controls.update { it.copy(isAddSheetOpen = true, editingItem = editing) }
    }

    fun closeAddSheet() {
        controls.update { it.copy(isAddSheetOpen = false, editingItem = null) }
    }

    fun openThemeSheet() {
        controls.update { it.copy(isThemeSheetOpen = true) }
    }

    fun closeThemeSheet() {
        controls.update { it.copy(isThemeSheetOpen = false) }
    }

    fun openImportSheet() {
        controls.update { it.copy(isImportSheetOpen = true) }
    }

    fun closeImportSheet() {
        controls.update { it.copy(isImportSheetOpen = false) }
    }

    fun openCategorySheet() {
        controls.update { it.copy(isCategorySheetOpen = true) }
    }

    fun closeCategorySheet() {
        controls.update { it.copy(isCategorySheetOpen = false) }
    }

    fun addCategory(label: String, emoji: String, colorStyleId: String, isSpecial: Boolean) {
        repository.addCategory(label, emoji, colorStyleId, isSpecial)
        triggerBackgroundDriveSync()
    }

    fun updateCategory(updated: ScheduleCategory) {
        repository.updateCategory(updated)
        triggerBackgroundDriveSync()
    }

    fun deleteCategory(categoryId: String) {
        repository.deleteCategory(categoryId)
        controls.update {
            if (it.selectedCategoryFilter?.id == categoryId) it.copy(selectedCategoryFilter = null) else it
        }
        triggerBackgroundDriveSync()
    }

    fun getDriveSignInIntent(): Intent = driveAuthManager.client.signInIntent

    fun onDriveSignInCompleted(email: String?, errorCode: Int? = null) {
        val resolved = email ?: driveAuthManager.getSignedInAccount()?.email
        if (resolved != null) {
            controls.update { it.copy(driveAccountEmail = resolved, driveSyncStatus = "Đang đồng bộ...") }
            viewModelScope.launch { syncWithGoogleDrive(silent = false) }
        } else {
            val msg = when (errorCode) {
                10 -> "Lỗi cấu hình OAuth (code 10): SHA-1 của máy/app chưa được đăng ký trên Google Cloud Console."
                7 -> "Lỗi kết nối mạng. Vui lòng kiểm tra Internet."
                12501 -> "Đã huỷ đăng nhập Google Drive."
                else -> if (errorCode != null) {
                    "Đăng nhập Google Drive thất bại (mã $errorCode)."
                } else {
                    "Đăng nhập Google Drive chưa hoàn tất."
                }
            }
            controls.update { it.copy(driveSyncStatus = msg) }
        }
    }

    fun consumePendingConsentIntent() {
        controls.update { it.copy(pendingDriveConsentIntent = null) }
    }

    fun onDriveConsentGranted() {
        viewModelScope.launch { syncWithGoogleDrive(silent = false) }
    }

    fun signOutGoogleDrive() {
        driveAuthManager.client.signOut().addOnCompleteListener {
            controls.update {
                it.copy(driveAccountEmail = null, driveSyncStatus = "Đã đăng xuất Google Drive.")
            }
        }
    }

    fun triggerManualDriveSync() {
        viewModelScope.launch { syncWithGoogleDrive(silent = false) }
    }

    private suspend fun syncWithGoogleDrive(silent: Boolean) {
        val result = driveSyncDataSource.sync(repository)
        when (result) {
            DriveSyncResult.NotSignedIn -> {
                if (!silent) controls.update { it.copy(driveSyncStatus = "Chưa đăng nhập Google Drive.") }
            }
            is DriveSyncResult.NeedsConsent -> {
                if (!silent) {
                    controls.update { it.copy(pendingDriveConsentIntent = result.intent) }
                }
            }
            is DriveSyncResult.Success -> {
                if (!silent) {
                    controls.update {
                        it.copy(
                            driveSyncStatus = "Đã đồng bộ Drive (+${result.addedSchedules} lịch, +${result.addedNotes} ghi chú)."
                        )
                    }
                }
            }
            is DriveSyncResult.Failure -> {
                if (!silent) controls.update { it.copy(driveSyncStatus = result.message) }
            }
        }
    }

    private fun triggerBackgroundDriveSync() {
        if (driveAuthManager.getSignedInAccount() == null) return
        viewModelScope.launch { syncWithGoogleDrive(silent = true) }
    }

    fun silentSync(clipboardText: String? = null) {
        if (controls.value.isSyncing) return
        viewModelScope.launch {
            controls.update { it.copy(isSyncing = true) }
            runCatching {
                repository.reloadFromDisk()
                lanSyncManager.syncWithPeers()
                if (driveAuthManager.getSignedInAccount() != null) {
                    syncWithGoogleDrive(silent = true)
                }
                if (!clipboardText.isNullOrBlank()) {
                    SyncCodec.decodeSyncPayload(clipboardText)?.let { incoming ->
                        repository.applySyncState(incoming, replaceExisting = false)
                    }
                }
            }
            delay(350)
            controls.update { it.copy(isSyncing = false) }
        }
    }

    fun importMonthlyText(rawText: String, targetMonth: YearMonth) {
        val parsed = ScheduleTextImporter.parse(rawText, targetMonth, uiState.value.categories)
        if (parsed.schedules.isEmpty() && parsed.stickyNotes.isEmpty()) return

        repository.importBatch(parsed.schedules, parsed.stickyNotes)
        val firstImportedDay = parsed.schedules.firstOrNull {
            it.month == targetMonth.monthValue && it.year == targetMonth.year
        }?.day
        controls.update {
            it.copy(
                currentMonth = targetMonth,
                selectedDay = firstImportedDay ?: it.selectedDay.coerceIn(1, targetMonth.lengthOfMonth()),
                isImportSheetOpen = false
            )
        }
        triggerBackgroundDriveSync()
    }

    fun saveScheduleOrNote(
        title: String,
        selectedDate: LocalDate,
        isUndated: Boolean,
        category: ScheduleCategory,
        note: String
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return

        val current = uiState.value
        val editing = current.editingItem

        if (editing != null) {
            repository.updateSchedule(
                editing.copy(
                    day = selectedDate.dayOfMonth,
                    month = selectedDate.monthValue,
                    year = selectedDate.year,
                    category = category,
                    title = trimmedTitle,
                    time = "",
                    note = note.trim()
                )
            )
            controls.update {
                it.copy(
                    currentMonth = YearMonth.of(selectedDate.year, selectedDate.monthValue),
                    selectedDay = selectedDate.dayOfMonth,
                    isAddSheetOpen = false,
                    editingItem = null
                )
            }
            return
        }

        if (isUndated) {
            repository.addStickyNote(
                month = current.currentMonth.monthValue,
                year = current.currentMonth.year,
                category = category,
                title = trimmedTitle
            )
            controls.update { it.copy(isAddSheetOpen = false) }
        } else {
            repository.addSchedule(
                day = selectedDate.dayOfMonth,
                month = selectedDate.monthValue,
                year = selectedDate.year,
                category = category,
                title = trimmedTitle,
                note = note
            )
            controls.update {
                it.copy(
                    currentMonth = YearMonth.of(selectedDate.year, selectedDate.monthValue),
                    selectedDay = selectedDate.dayOfMonth,
                    isAddSheetOpen = false
                )
            }
        }
        triggerBackgroundDriveSync()
    }

    fun toggleDone(id: Long) {
        repository.toggleDone(id)
        triggerBackgroundDriveSync()
    }

    fun deleteSchedule(id: Long) {
        repository.deleteSchedule(id)
        triggerBackgroundDriveSync()
    }

    fun pinStickyNote(noteId: Long) {
        val current = uiState.value
        repository.pinStickyNote(
            noteId = noteId,
            targetDay = current.selectedDay,
            targetMonth = current.currentMonth.monthValue,
            targetYear = current.currentMonth.year
        )
        triggerBackgroundDriveSync()
    }

    fun deleteStickyNote(noteId: Long) {
        repository.deleteStickyNote(noteId)
        triggerBackgroundDriveSync()
    }
}

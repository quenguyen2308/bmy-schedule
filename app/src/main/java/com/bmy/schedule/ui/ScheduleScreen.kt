package com.bmy.schedule.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bmy.schedule.ui.components.AddEditScheduleBottomSheet
import com.bmy.schedule.ui.components.BachLocHeaderBar
import com.bmy.schedule.ui.components.DayAgendaSection
import com.bmy.schedule.ui.components.ImportScheduleBottomSheet
import com.bmy.schedule.ui.components.ManageCategoriesBottomSheet
import com.bmy.schedule.ui.components.MonthlyCalendarCard
import com.bmy.schedule.ui.components.MonthlyCountdownBanner
import com.bmy.schedule.ui.components.StickyNotesCarousel
import com.bmy.schedule.ui.components.ThemePresetBottomSheet
import com.bmy.schedule.ui.theme.AppBackground
import com.bmy.schedule.ui.theme.BmyScheduleTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleApp(viewModel: ScheduleViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val clipboard = LocalClipboardManager.current
    val pullState = rememberPullToRefreshState()
    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setCalendarBackground(uri)
        }
    }

    BmyScheduleTheme(preset = uiState.themePreset) {
        Scaffold(
            containerColor = AppBackground
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBackground)
                    .padding(innerPadding)
            ) {
                PullToRefreshBox(
                    isRefreshing = uiState.isSyncing,
                    onRefresh = {
                        val clip = runCatching { clipboard.getText()?.text }.getOrNull()
                        viewModel.silentSync(clip)
                    },
                    state = pullState,
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullState,
                            isRefreshing = uiState.isSyncing,
                            containerColor = Color.White,
                            color = uiState.themePreset.activeDayColor,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "header") {
                            BachLocHeaderBar(
                                selectedCategory = uiState.selectedCategoryFilter,
                                categories = uiState.categories,
                                themePreset = uiState.themePreset,
                                onSelectCategory = viewModel::selectCategoryFilter,
                                onOpenThemeSheet = viewModel::openThemeSheet,
                                onOpenImportSheet = viewModel::openImportSheet,
                                onOpenCategorySheet = viewModel::openCategorySheet
                            )
                        }

                    item(key = "banner") {
                        MonthlyCountdownBanner(
                            currentMonth = uiState.currentMonth,
                            totalCount = uiState.monthSchedules.size,
                            specialCount = uiState.specialEventCount,
                            countdown = uiState.countdown,
                            themePreset = uiState.themePreset,
                            onPrevMonth = { viewModel.changeMonth(-1) },
                            onNextMonth = { viewModel.changeMonth(1) }
                        )
                    }

                    item(key = "calendar") {
                        MonthlyCalendarCard(
                            currentMonth = uiState.currentMonth,
                            selectedDay = uiState.selectedDay,
                            monthSchedules = uiState.monthSchedules,
                            indicatorMode = uiState.indicatorMode,
                            themePreset = uiState.themePreset,
                            calendarBgPath = uiState.calendarBgPath,
                            calendarBgAlpha = uiState.calendarBgAlpha,
                            onSelectDay = viewModel::selectDay,
                            onToggleIndicatorMode = viewModel::toggleIndicatorMode,
                            onOpenBackgroundPicker = { bgPickerLauncher.launch("image/*") },
                            onResetBackground = viewModel::clearCalendarBackground
                        )
                    }

                    item(key = "sticky_notes") {
                        StickyNotesCarousel(
                            notes = uiState.monthStickyNotes,
                            selectedDay = uiState.selectedDay,
                            currentMonth = uiState.currentMonth.monthValue,
                            onPinNote = viewModel::pinStickyNote,
                            onDeleteNote = viewModel::deleteStickyNote
                        )
                    }

                    item(key = "agenda") {
                        DayAgendaSection(
                            selectedDay = uiState.selectedDay,
                            currentMonth = uiState.currentMonth.monthValue,
                            daySchedules = uiState.daySchedules,
                            themePreset = uiState.themePreset,
                            onToggleDone = viewModel::toggleDone,
                            onEditItem = { item -> viewModel.openAddSheet(editing = item) },
                            onDeleteItem = viewModel::deleteSchedule
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                }

                // Expressive Gradient FAB
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 20.dp, bottom = 20.dp)
                        .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = uiState.themePreset.activeDayShadow)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(uiState.themePreset.fabGradient))
                        .clickable { viewModel.openAddSheet() }
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "+",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = "Thêm lịch",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }

            if (uiState.isAddSheetOpen) {
                AddEditScheduleBottomSheet(
                    currentMonth = uiState.currentMonth,
                    selectedDay = uiState.selectedDay,
                    categories = uiState.categories,
                    editingItem = uiState.editingItem,
                    themePreset = uiState.themePreset,
                    onOpenCategoryManager = viewModel::openCategorySheet,
                    onDismiss = viewModel::closeAddSheet,
                    onSave = viewModel::saveScheduleOrNote
                )
            }

            if (uiState.isThemeSheetOpen) {
                ThemePresetBottomSheet(
                    currentPreset = uiState.themePreset,
                    calendarBgPath = uiState.calendarBgPath,
                    calendarBgAlpha = uiState.calendarBgAlpha,
                    driveAccountEmail = uiState.driveAccountEmail,
                    driveSyncStatus = uiState.driveSyncStatus,
                    getDriveSignInIntent = viewModel::getDriveSignInIntent,
                    onDriveSignInCompleted = viewModel::onDriveSignInCompleted,
                    onTriggerDriveSync = viewModel::triggerManualDriveSync,
                    onSignOutDrive = viewModel::signOutGoogleDrive,
                    onSelectPreset = viewModel::setThemePreset,
                    onPickCalendarBg = viewModel::setCalendarBackground,
                    onChangeCalendarBgAlpha = viewModel::setCalendarBgAlpha,
                    onClearCalendarBg = viewModel::clearCalendarBackground,
                    onDismiss = viewModel::closeThemeSheet
                )
            }

            if (uiState.isImportSheetOpen) {
                ImportScheduleBottomSheet(
                    currentMonth = uiState.currentMonth,
                    categories = uiState.categories,
                    themePreset = uiState.themePreset,
                    onDismiss = viewModel::closeImportSheet,
                    onImport = viewModel::importMonthlyText
                )
            }

            if (uiState.isCategorySheetOpen) {
                ManageCategoriesBottomSheet(
                    categories = uiState.categories,
                    themePreset = uiState.themePreset,
                    onAddCategory = viewModel::addCategory,
                    onUpdateCategory = viewModel::updateCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onDismiss = viewModel::closeCategorySheet
                )
            }
        }
    }
}

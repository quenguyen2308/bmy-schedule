package com.bmy.schedule.ui

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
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
import com.google.android.gms.auth.api.identity.Identity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleApp(viewModel: ScheduleViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val pullState = rememberPullToRefreshState()
    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setCalendarBackground(uri)
        }
    }
    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                val account = authResult.toGoogleSignInAccount()
                viewModel.onDriveAuthorizationResult(
                    accessToken = token,
                    email = account?.email,
                    errorMessage = null
                )
            } catch (e: Exception) {
                viewModel.onDriveAuthorizationResult(
                    accessToken = null,
                    email = null,
                    errorMessage = "Không thể xác thực Google Drive (${e.localizedMessage})."
                )
            }
        } else {
            viewModel.onDriveAuthorizationResult(
                accessToken = null,
                email = null,
                errorMessage = "Không thể cấp quyền Drive (kiểm tra đã thêm com.bmy.schedule + SHA-1 lên Google Cloud Console chưa)."
            )
        }
    }

    LaunchedEffect(uiState.pendingDriveResolution) {
        val pending = uiState.pendingDriveResolution ?: return@LaunchedEffect
        viewModel.consumePendingResolution()
        runCatching {
            driveAuthLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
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
                    modifier = Modifier.fillMaxSize()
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
                            calendarBgScaleMode = uiState.calendarBgScaleMode,
                            onSelectDay = viewModel::selectDay,
                            onPrevMonth = { viewModel.changeMonth(-1) },
                            onNextMonth = { viewModel.changeMonth(1) },
                            onToggleIndicatorMode = viewModel::toggleIndicatorMode,
                            onOpenBackgroundPicker = { bgPickerLauncher.launch("image/*") }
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
                        .padding(end = 18.dp, bottom = 10.dp)
                        .size(56.dp)
                        .shadow(12.dp, RoundedCornerShape(18.dp), ambientColor = uiState.themePreset.activeDayShadow)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(uiState.themePreset.fabGradient))
                        .clickable { viewModel.openAddSheet() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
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
                    calendarBgScaleMode = uiState.calendarBgScaleMode,
                    driveAccountEmail = uiState.driveAccountEmail,
                    driveSyncStatus = uiState.driveSyncStatus,
                    onRequestDriveSignIn = viewModel::requestDriveAuthorizeAndSync,
                    onTriggerDriveSync = viewModel::triggerManualDriveSync,
                    onSignOutDrive = viewModel::signOutGoogleDrive,
                    onSelectPreset = viewModel::setThemePreset,
                    onPickCalendarBg = { bgPickerLauncher.launch("image/*") },
                    onChangeCalendarBgAlpha = viewModel::setCalendarBgAlpha,
                    onChangeCalendarBgScaleMode = viewModel::setCalendarBgScaleMode,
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

package com.bmy.schedule.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.signin.GoogleSignIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bmy.schedule.data.ScheduleTextImporter
import com.bmy.schedule.model.CalendarBgScaleMode
import com.bmy.schedule.model.CategoryColorStyle
import com.bmy.schedule.model.ScheduleCategory
import com.bmy.schedule.model.ScheduleItem
import com.bmy.schedule.model.ThemePreset
import com.bmy.schedule.ui.theme.Slate100
import com.bmy.schedule.ui.theme.Slate200
import com.bmy.schedule.ui.theme.Slate400
import com.bmy.schedule.ui.theme.Slate50
import com.bmy.schedule.ui.theme.Slate500
import com.bmy.schedule.ui.theme.Slate600
import com.bmy.schedule.ui.theme.Slate700
import com.bmy.schedule.ui.theme.Slate800
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScheduleBottomSheet(
    currentMonth: YearMonth,
    selectedDay: Int,
    categories: List<ScheduleCategory>,
    editingItem: ScheduleItem?,
    themePreset: ThemePreset,
    onOpenCategoryManager: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        selectedDate: LocalDate,
        isUndated: Boolean,
        category: ScheduleCategory,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialDate = remember(editingItem, currentMonth, selectedDay) {
        if (editingItem != null) {
            LocalDate.of(editingItem.year, editingItem.month, editingItem.day)
        } else {
            LocalDate.of(
                currentMonth.year,
                currentMonth.monthValue,
                selectedDay.coerceIn(1, currentMonth.lengthOfMonth())
            )
        }
    }

    var title by remember(editingItem) { mutableStateOf(editingItem?.title.orEmpty()) }
    var pickedDate by remember(initialDate) { mutableStateOf(initialDate) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isUndated by remember(editingItem) { mutableStateOf(false) }
    var selectedCategory by remember(editingItem, categories) {
        mutableStateOf(
            editingItem?.let { item -> categories.firstOrNull { it.id == item.category.id } ?: item.category }
                ?: categories.firstOrNull()
                ?: ScheduleCategory.BROADCAST
        )
    }
    var noteText by remember(editingItem) { mutableStateOf(editingItem?.note.orEmpty()) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = themePreset.activeDayColor,
        unfocusedBorderColor = Slate200,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingItem == null) {
                    "✨ Thêm lịch trình BMY 🍍"
                } else {
                    "✏️ Chỉnh sửa lịch trình"
                },
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate800
            )

            Column {
                Text(
                    text = "Tên sự kiện / Lịch trình",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate500
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("VD: Phát sóng tập đặc biệt, Livestream...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isUndated) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Ngày diễn ra",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate500
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate200),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Chọn ngày từ lịch",
                                    tint = themePreset.activeDayColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = pickedDate.format(dateFormatter),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate800
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = themePreset.softPillBg,
                                border = BorderStroke(1.dp, themePreset.softPillBorder)
                            ) {
                                Text(
                                    text = "Chọn lịch",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themePreset.softPillText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (editingItem == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isUndated = !isUndated }
                ) {
                    Checkbox(
                        checked = isUndated,
                        onCheckedChange = { isUndated = it },
                        colors = CheckboxDefaults.colors(checkedColor = themePreset.activeDayColor)
                    )
                    Text(
                        text = "Chưa chốt ngày cụ thể (Lưu vào Sticky Note tháng)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate600
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phân loại hoạt động",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate500
                    )
                    Text(
                        text = "⚙️ Quản lý danh mục",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = themePreset.softPillText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenCategoryManager)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                val rows = categories.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { cat ->
                                val active = cat.id == selectedCategory.id
                                Surface(
                                    onClick = { selectedCategory = cat },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) themePreset.softPillBg else Color.White,
                                    border = BorderStroke(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) themePreset.activeDayColor else Slate200
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(text = cat.emoji, fontSize = 16.sp)
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = cat.shortLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) themePreset.softPillText else Slate600,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (!isUndated) {
                Column {
                    Text(
                        text = "Ghi chú cá nhân / Link nguồn",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate500
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text("Link Weibo/YouTube, lưu ý săn vé...", fontSize = 13.sp) },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val canSave = title.isNotBlank()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (canSave) {
                            Brush.horizontalGradient(themePreset.fabGradient)
                        } else {
                            Brush.horizontalGradient(listOf(Slate200, Slate200))
                        }
                    )
                    .clickable(enabled = canSave) {
                        onSave(title, pickedDate, isUndated, selectedCategory, noteText)
                    }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (editingItem == null) "Lưu vào lịch tháng" else "Cập nhật lịch trình",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (canSave) Color.White else Slate500
                )
            }
        }
    }

    if (showDatePicker) {
        ExpressiveCalendarDialog(
            initialDate = pickedDate,
            themePreset = themePreset,
            onSelectDate = { newDate ->
                pickedDate = newDate
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun ExpressiveCalendarDialog(
    initialDate: LocalDate,
    themePreset: ThemePreset,
    onSelectDate: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var displayMonth by remember(initialDate) {
        mutableStateOf(YearMonth.of(initialDate.year, initialDate.monthValue))
    }
    val today = remember { LocalDate.now() }
    val daysInMonth = displayMonth.lengthOfMonth()
    val firstDayOffset = displayMonth.atDay(1).dayOfWeek.value - 1
    val rows = 6

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Slate100),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Gradient Month Header matching main banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(themePreset.bannerGradient))
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { displayMonth = displayMonth.minusMonths(1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Tháng trước",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Tháng ${displayMonth.monthValue}, ${displayMonth.year}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Chạm để chọn ngày",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Surface(
                            onClick = { displayMonth = displayMonth.plusMonths(1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Tháng sau",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val dayHeaders = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
                Row(modifier = Modifier.fillMaxWidth()) {
                    dayHeaders.forEachIndexed { idx, label ->
                        val textColor = when (idx) {
                            5 -> Color(0xFFFB7185)
                            6 -> Color(0xFFF43F5E)
                            else -> Slate400
                        }
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 7) {
                                val day = row * 7 + col - firstDayOffset + 1
                                if (day in 1..daysInMonth) {
                                    val cellDate = displayMonth.atDay(day)
                                    val isSelected = cellDate == initialDate
                                    val isToday = cellDate == today

                                    Surface(
                                        onClick = { onSelectDate(cellDate) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            isSelected -> themePreset.activeDayColor
                                            isToday -> themePreset.softPillBg
                                            else -> Slate50
                                        },
                                        border = when {
                                            !isSelected && isToday -> BorderStroke(1.dp, themePreset.softPillBorder)
                                            else -> null
                                        },
                                        shadowElevation = if (isSelected) 4.dp else 0.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = day.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = when {
                                                    isSelected -> Color.White
                                                    isToday -> themePreset.softPillText
                                                    else -> Slate800
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        color = Slate100
                    ) {
                        Text(
                            text = "Đóng",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate600,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePresetBottomSheet(
    currentPreset: ThemePreset,
    calendarBgPath: String?,
    calendarBgAlpha: Float,
    calendarBgScaleMode: CalendarBgScaleMode,
    driveAccountEmail: String?,
    driveSyncStatus: String?,
    onRequestDriveSignIn: () -> Unit,
    onTriggerDriveSync: () -> Unit,
    onSignOutDrive: () -> Unit,
    onSelectPreset: (ThemePreset) -> Unit,
    onPickCalendarBg: () -> Unit,
    onChangeCalendarBgAlpha: (Float) -> Unit,
    onChangeCalendarBgScaleMode: (CalendarBgScaleMode) -> Unit,
    onClearCalendarBg: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "🎨 Chọn bảng màu Material 3 Expressive",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate800
            )

            ThemePreset.entries.forEach { preset ->
                val isSelected = preset == currentPreset
                Surface(
                    onClick = { onSelectPreset(preset) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) preset.softPillBg else Slate100.copy(alpha = 0.6f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) preset.activeDayColor else Slate200
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(preset.bannerGradient))
                            )
                            Text(
                                text = "${preset.emoji} ${preset.displayName}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Slate800
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Đang chọn",
                                tint = preset.activeDayColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = Slate100)
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "🖼️ Ảnh nền Calendar (Watermark)",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate800
            )
            Text(
                text = "Hỗ trợ ảnh PNG đã xoá nền hoặc ảnh JPG. Có thể tuỳ chỉnh cách căn ảnh và độ đậm bên dưới.",
                fontSize = 11.sp,
                color = Slate500,
                lineHeight = 16.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onPickCalendarBg,
                    shape = RoundedCornerShape(14.dp),
                    color = currentPreset.softPillBg,
                    border = BorderStroke(1.dp, currentPreset.softPillBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = currentPreset.softPillText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (calendarBgPath == null) "Chọn ảnh nền" else "Đổi ảnh nền",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = currentPreset.softPillText
                        )
                    }
                }

                if (calendarBgPath != null) {
                    Surface(
                        onClick = onClearCalendarBg,
                        shape = RoundedCornerShape(14.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Reset nền",
                                tint = Slate600,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reset nền",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate600
                            )
                        }
                    }
                }
            }

            if (calendarBgPath != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Kiểu căn ảnh nền",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate500
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalendarBgScaleMode.entries.forEach { mode ->
                            val isSelected = mode == calendarBgScaleMode
                            Surface(
                                onClick = { onChangeCalendarBgScaleMode(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) currentPreset.softPillBg else Slate50,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) currentPreset.activeDayColor else Slate200
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) currentPreset.softPillText else Slate600,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Độ đậm watermark",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate500
                        )
                        Text(
                            text = "${(calendarBgAlpha * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = currentPreset.softPillText
                        )
                    }
                    Slider(
                        value = calendarBgAlpha,
                        onValueChange = onChangeCalendarBgAlpha,
                        valueRange = 0.08f..0.50f,
                        colors = SliderDefaults.colors(
                            thumbColor = currentPreset.activeDayColor,
                            activeTrackColor = currentPreset.activeDayColor,
                            inactiveTrackColor = currentPreset.softPillBorder
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = Slate100)
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "☁️ Đồng bộ Google Drive (Tuỳ chọn)",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Slate800
            )
            Text(
                text = if (driveAccountEmail == null) {
                    "Đăng nhập Google Drive để tự động đồng bộ lịch trình giữa nhiều thiết bị (không bắt buộc)."
                } else {
                    "Đang kết nối: $driveAccountEmail"
                },
                fontSize = 11.sp,
                color = Slate500,
                lineHeight = 16.sp
            )

            if (driveAccountEmail == null) {
                Surface(
                    onClick = onRequestDriveSignIn,
                    shape = RoundedCornerShape(14.dp),
                    color = currentPreset.softPillBg,
                    border = BorderStroke(1.dp, currentPreset.softPillBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🔐 Đăng nhập Google Drive",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = currentPreset.softPillText
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onTriggerDriveSync,
                        shape = RoundedCornerShape(14.dp),
                        color = currentPreset.softPillBg,
                        border = BorderStroke(1.dp, currentPreset.softPillBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🔄 Đồng bộ ngay",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = currentPreset.softPillText
                            )
                        }
                    }

                    Surface(
                        onClick = onSignOutDrive,
                        shape = RoundedCornerShape(14.dp),
                        color = Slate100,
                        border = BorderStroke(1.dp, Slate200)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Đăng xuất",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate600
                            )
                        }
                    }
                }
            }

            if (!driveSyncStatus.isNullOrBlank()) {
                Text(
                    text = driveSyncStatus,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = currentPreset.softPillText
                )
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScheduleBottomSheet(
    currentMonth: YearMonth,
    categories: List<ScheduleCategory>,
    themePreset: ThemePreset,
    onDismiss: () -> Unit,
    onImport: (String, YearMonth) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var rawText by remember { mutableStateOf("") }
    var targetMonth by remember(currentMonth) { mutableStateOf(currentMonth) }
    val preview = remember(rawText, targetMonth, categories) {
        ScheduleTextImporter.parse(rawText, targetMonth, categories)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📥 Import lịch trình",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate800
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (rawText.isNotEmpty()) {
                        Surface(
                            onClick = { rawText = "" },
                            shape = RoundedCornerShape(50),
                            color = Slate100,
                            border = BorderStroke(1.dp, Slate200)
                        ) {
                            Text(
                                text = "✕ Xoá",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate600,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val clipText = runCatching { clipboard.getText()?.text }.getOrNull()
                            if (!clipText.isNullOrBlank()) {
                                rawText = clipText
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = themePreset.softPillBg,
                        border = BorderStroke(1.dp, themePreset.softPillBorder)
                    ) {
                        Text(
                            text = "📋 Dán",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = themePreset.softPillText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Month selector for import
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = themePreset.softPillBg,
                border = BorderStroke(1.dp, themePreset.softPillBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { targetMonth = targetMonth.minusMonths(1) },
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Tháng trước",
                                tint = themePreset.softPillText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "Tháng ${targetMonth.monthValue}, ${targetMonth.year}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = themePreset.softPillText
                    )

                    Surface(
                        onClick = { targetMonth = targetMonth.plusMonths(1) },
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Tháng sau",
                                tint = themePreset.softPillText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Chỉ cần nhập ngày (không cần tháng): \"05 - Tên sự kiện | Ghi chú\", \"14: ...\", \"Ngày 19 ...\", hoặc dòng không có ngày để lưu Sticky Note.",
                fontSize = 11.sp,
                color = Slate500,
                lineHeight = 16.sp
            )

            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                placeholder = {
                    Text(
                        text = ScheduleTextImporter.sampleTemplate,
                        fontSize = 12.sp,
                        color = Slate400
                    )
                },
                trailingIcon = if (rawText.isNotEmpty()) {
                    {
                        IconButton(onClick = { rawText = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Xoá toàn bộ",
                                tint = Slate500,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                minLines = 6,
                maxLines = 10,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = themePreset.activeDayColor,
                    unfocusedBorderColor = Slate200,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val totalParsed = preview.schedules.size + preview.stickyNotes.size
            if (rawText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Nhận diện được ${preview.schedules.size} lịch theo ngày • ${preview.stickyNotes.size} ghi chú chưa chốt ngày",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = themePreset.softPillText
                        )
                        preview.schedules.take(3).forEach { item ->
                            Text(
                                text = "• ${item.day.toString().padStart(2, '0')}/${item.month.toString().padStart(2, '0')} ${item.category.emoji} ${item.title}",
                                fontSize = 11.sp,
                                color = Slate600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (preview.schedules.size > 3) {
                            Text(
                                text = "... và ${preview.schedules.size - 3} lịch khác",
                                fontSize = 11.sp,
                                color = Slate400
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (totalParsed > 0) {
                            Brush.horizontalGradient(themePreset.fabGradient)
                        } else {
                            Brush.horizontalGradient(listOf(Slate200, Slate200))
                        }
                    )
                    .clickable(enabled = totalParsed > 0) {
                        onImport(rawText, targetMonth)
                    }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (totalParsed > 0) {
                        "Import $totalParsed mục vào Tháng ${targetMonth.monthValue}/${targetMonth.year}"
                    } else {
                        "Dán text lịch trình để import"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (totalParsed > 0) Color.White else Slate500
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageCategoriesBottomSheet(
    categories: List<ScheduleCategory>,
    themePreset: ThemePreset,
    onAddCategory: (label: String, emoji: String, colorStyleId: String, isSpecial: Boolean) -> Unit,
    onUpdateCategory: (ScheduleCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingCategory by remember { mutableStateOf<ScheduleCategory?>(null) }
    var isFormVisible by remember { mutableStateOf(false) }

    var labelInput by remember { mutableStateOf("") }
    var emojiInput by remember { mutableStateOf("⭐") }
    var selectedColorId by remember { mutableStateOf(CategoryColorStyle.PINK.id) }
    var isSpecialInput by remember { mutableStateOf(false) }

    val quickEmojis = remember {
        listOf("🎤", "📺", "🎬", "📸", "🎂", "💌", "⭐", "🎀", "✈️", "🏆", "🎵", "🛍️", "🍍", "📌")
    }

    fun startAdd() {
        editingCategory = null
        labelInput = ""
        emojiInput = "⭐"
        selectedColorId = CategoryColorStyle.PINK.id
        isSpecialInput = false
        isFormVisible = true
    }

    fun startEdit(cat: ScheduleCategory) {
        editingCategory = cat
        labelInput = cat.label
        emojiInput = cat.emoji
        selectedColorId = cat.colorStyleId
        isSpecialInput = cat.isSpecial
        isFormVisible = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⚙️ Quản lý danh mục",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Slate800
                )

                if (!isFormVisible) {
                    Surface(
                        onClick = { startAdd() },
                        shape = RoundedCornerShape(50),
                        color = themePreset.softPillBg,
                        border = BorderStroke(1.dp, themePreset.softPillBorder)
                    ) {
                        Text(
                            text = "+ Thêm mới",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = themePreset.softPillText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (isFormVisible) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Slate50,
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (editingCategory == null) "✨ Thêm danh mục mới" else "✏️ Sửa danh mục",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Slate800
                        )

                        OutlinedTextField(
                            value = labelInput,
                            onValueChange = { labelInput = it },
                            placeholder = { Text("VD: Quảng cáo, Họp fan...", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = themePreset.activeDayColor,
                                unfocusedBorderColor = Slate200,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Chọn hoặc dán icon (từ bàn phím / clipboard)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate500
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val clipboard = LocalClipboardManager.current
                            OutlinedTextField(
                                value = emojiInput,
                                onValueChange = { emojiInput = it },
                                placeholder = { Text("Dán icon...", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = themePreset.activeDayColor,
                                    unfocusedBorderColor = Slate200,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = {
                                    val clip = runCatching { clipboard.getText()?.text }.getOrNull()
                                    if (!clip.isNullOrBlank()) {
                                        emojiInput = clip.trim().take(8)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = themePreset.softPillBg,
                                border = BorderStroke(1.dp, themePreset.softPillBorder)
                            ) {
                                Text(
                                    text = "📋 Dán",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = themePreset.softPillText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickEmojis) { em ->
                                val active = emojiInput == em
                                Surface(
                                    onClick = { emojiInput = em },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) themePreset.softPillBg else Color.White,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) themePreset.activeDayColor else Slate200
                                    ),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = em, fontSize = 17.sp)
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Chọn màu sắc",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate500
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CategoryColorStyle.entries) { style ->
                                val active = selectedColorId == style.id
                                Surface(
                                    onClick = { selectedColorId = style.id },
                                    shape = CircleShape,
                                    color = style.barColor,
                                    border = if (active) BorderStroke(3.dp, Slate800) else null,
                                    modifier = Modifier.size(30.dp)
                                ) {}
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { isSpecialInput = !isSpecialInput }
                        ) {
                            Checkbox(
                                checked = isSpecialInput,
                                onCheckedChange = { isSpecialInput = it },
                                colors = CheckboxDefaults.colors(checkedColor = themePreset.activeDayColor)
                            )
                            Text(
                                text = "Sự kiện đặc biệt (hiện 👑 trên lịch)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate600
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { isFormVisible = false },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Slate200),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Huỷ",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Slate600
                                    )
                                }
                            }

                            val canSaveCat = labelInput.isNotBlank()
                            Box(
                                modifier = Modifier
                                    .weight(1.4f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (canSaveCat) {
                                            Brush.horizontalGradient(themePreset.fabGradient)
                                        } else {
                                            Brush.horizontalGradient(listOf(Slate200, Slate200))
                                        }
                                    )
                                    .clickable(enabled = canSaveCat) {
                                        val target = editingCategory
                                        if (target == null) {
                                            onAddCategory(labelInput, emojiInput, selectedColorId, isSpecialInput)
                                        } else {
                                            onUpdateCategory(
                                                target.copy(
                                                    label = labelInput,
                                                    emoji = emojiInput,
                                                    colorStyleId = selectedColorId,
                                                    isSpecial = isSpecialInput
                                                )
                                            )
                                        }
                                        isFormVisible = false
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (editingCategory == null) "Thêm danh mục" else "Lưu thay đổi",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (canSaveCat) Color.White else Slate500
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Slate100),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(26.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(cat.barColor)
                                )
                                Text(text = cat.emoji, fontSize = 18.sp)
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = cat.label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Slate800,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (cat.isSpecial) {
                                            Text(text = "👑", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { startEdit(cat) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Sửa danh mục",
                                        tint = Slate600,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                if (categories.size > 1) {
                                    IconButton(
                                        onClick = { onDeleteCategory(cat.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Xoá danh mục",
                                            tint = Slate400,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
